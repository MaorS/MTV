package com.mtv.tv.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class UpdateRepository {
    private static final URI LATEST = URI.create("https://api.github.com/repos/MaorS/MTV/releases/latest");
    private static final String DOWNLOAD_PATH = "/MaorS/MTV/releases/download/";
    private static final Pattern APK_NAME = Pattern.compile("MTV-([1-9][0-9]{0,8})\\.apk");
    private static final long MAX_APK_BYTES = 128L * 1024 * 1024;

    public static final class Release {
        public final int versionCode;
        public final String tag;
        final URI url;
        final long size;
        final String digest;

        Release(int versionCode, String tag, URI url, long size, String digest) {
            this.versionCode = versionCode;
            this.tag = tag;
            this.url = url;
            this.size = size;
            this.digest = digest;
        }
    }

    public Release latest(long installedVersion) throws IOException {
        HttpURLConnection connection = open(LATEST);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        try {
            int status = connection.getResponseCode();
            if (status == 404) return null;
            if (status != 200) throw new IOException("GitHub release lookup returned HTTP " + status);
            try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(),
                    StandardCharsets.UTF_8)) {
                return selectRelease(JsonParser.parseReader(reader).getAsJsonObject(), installedVersion);
            } catch (JsonParseException | IllegalStateException | IllegalArgumentException error) {
                throw new IOException("Invalid GitHub release metadata", error);
            }
        } finally {
            connection.disconnect();
        }
    }

    static Release selectRelease(JsonObject release, long installedVersion) throws IOException {
        if (required(release, "draft").getAsJsonPrimitive().getAsBoolean()
                || required(release, "prerelease").getAsJsonPrimitive().getAsBoolean()) return null;
        String tag = required(release, "tag_name").getAsJsonPrimitive().getAsString();
        Release selected = null;
        for (JsonElement element : required(release, "assets").getAsJsonArray()) {
            JsonObject asset = element.getAsJsonObject();
            String name = required(asset, "name").getAsJsonPrimitive().getAsString();
            Matcher match = APK_NAME.matcher(name);
            if (!match.matches()) continue;
            int code = Integer.parseInt(match.group(1));
            if (code <= installedVersion || (selected != null && code <= selected.versionCode)) continue;
            long size = required(asset, "size").getAsJsonPrimitive().getAsLong();
            String digest = required(asset, "digest").getAsJsonPrimitive().getAsString();
            if (!tag.matches("v[0-9]+(\\.[0-9]+)*") || size <= 0 || size > MAX_APK_BYTES
                    || !digest.matches("sha256:[0-9a-f]{64}")) {
                throw new IOException("Invalid APK metadata for " + tag);
            }
            URI url = URI.create("https://github.com" + DOWNLOAD_PATH + tag + "/" + name);
            selected = new Release(code, tag, url, size, digest.substring(7));
        }
        return selected;
    }

    private static JsonElement required(JsonObject object, String key) throws IOException {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) throw new IOException("Missing release field: " + key);
        return value;
    }

    public File download(Release release, File cache) throws IOException {
        File directory = new File(cache, "updates");
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory()) {
            throw new IOException("Cannot create update cache");
        }
        File apk = new File(directory, "update.apk");
        if (apk.length() == release.size) {
            try (InputStream input = Files.newInputStream(apk.toPath())) {
                if (matches(input, null, release)) return apk;
            }
        }
        File temporary = File.createTempFile("update-", ".part", cache);
        try {
            HttpURLConnection connection = openDownload(release.url);
            try (InputStream input = connection.getInputStream();
                    FileOutputStream output = new FileOutputStream(temporary)) {
                if (!matches(input, output, release)) throw new IOException("APK digest or size mismatch");
            } finally {
                connection.disconnect();
            }
            Files.move(temporary.toPath(), apk.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return apk;
        } finally {
            Files.deleteIfExists(temporary.toPath());
        }
    }

    static boolean matches(InputStream input, FileOutputStream output, Release release) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
        DigestInputStream stream = new DigestInputStream(input, digest);
        byte[] buffer = new byte[32 * 1024];
        long size = 0;
        for (int count; (count = stream.read(buffer)) != -1; ) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Update download cancelled");
            if ((size += count) > release.size) return false;
            if (output != null) output.write(buffer, 0, count);
        }
        return size == release.size
                && new BigInteger(1, digest.digest()).equals(new BigInteger(release.digest, 16));
    }

    private static HttpURLConnection open(URI uri) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(15_000);
        return connection;
    }

    private static HttpURLConnection openDownload(URI url) throws IOException {
        for (int redirects = 0; redirects <= 5; redirects++) {
            String host = url.getHost();
            if (!"https".equals(url.getScheme()) || url.getUserInfo() != null
                    || (url.getPort() != -1 && url.getPort() != 443)
                    || !("github.com".equals(host) || "release-assets.githubusercontent.com".equals(host)
                    || "objects.githubusercontent.com".equals(host))) {
                throw new IOException("Unexpected APK download host");
            }
            HttpURLConnection connection = open(url);
            boolean keep = false;
            try {
                int status = connection.getResponseCode();
                if (status == 200) {
                    keep = true;
                    return connection;
                }
                String location = connection.getHeaderField("Location");
                if ((status != 301 && status != 302 && status != 303 && status != 307 && status != 308)
                        || location == null) throw new IOException("APK download returned HTTP " + status);
                try {
                    url = url.resolve(location);
                } catch (IllegalArgumentException error) {
                    throw new IOException("Invalid APK redirect", error);
                }
            } finally {
                if (!keep) connection.disconnect();
            }
        }
        throw new IOException("Too many APK redirects");
    }
}
