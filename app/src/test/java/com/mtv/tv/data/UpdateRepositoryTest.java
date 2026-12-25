package com.mtv.tv.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class UpdateRepositoryTest {
    private static final String ABC_SHA256 =
            "sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    @Test public void choosesNewerApkByVersionCodeAndIgnoresUnrelatedAssets() throws IOException {
        JsonObject release = release(asset("MTV-2.apk"), asset("MTV-10-debug.apk"), asset("MTV-4.apk"));
        UpdateRepository.Release selected = UpdateRepository.selectRelease(release, 2);
        assertEquals(4, selected.versionCode);
        assertEquals("https://github.com/MaorS/MTV/releases/download/v1.2/MTV-4.apk",
                selected.url.toString());
        assertNull(UpdateRepository.selectRelease(release, 4));
        assertNull(UpdateRepository.selectRelease(release, 5));
        release.addProperty("prerelease", true);
        assertNull(UpdateRepository.selectRelease(release, 1));
    }

    @Test public void rejectsMissingDigestAndUnexpectedReleaseTag() {
        JsonObject missingDigest = asset("MTV-3.apk");
        missingDigest.remove("digest");
        assertThrows(IOException.class, () -> UpdateRepository.selectRelease(release(missingDigest), 2));
        JsonObject invalidTag = release(asset("MTV-3.apk"));
        invalidTag.addProperty("tag_name", "v1.2/other");
        assertThrows(IOException.class, () -> UpdateRepository.selectRelease(invalidTag, 2));
    }

    @Test public void rejectsCorruptShortAndOversizedDownloads() throws IOException {
        UpdateRepository.Release selected = UpdateRepository.selectRelease(release(asset("MTV-3.apk")), 2);
        assertTrue(matches("abc", selected));
        assertFalse(matches("abd", selected));
        assertFalse(matches("ab", selected));
        assertFalse(matches("abcd", selected));
    }

    private static boolean matches(String body, UpdateRepository.Release release) throws IOException {
        return UpdateRepository.matches(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)),
                null, release);
    }

    private static JsonObject release(JsonObject... assets) {
        JsonObject release = new JsonObject();
        release.addProperty("tag_name", "v1.2");
        release.addProperty("draft", false);
        release.addProperty("prerelease", false);
        JsonArray list = new JsonArray();
        for (JsonObject asset : assets) list.add(asset);
        release.add("assets", list);
        return release;
    }

    private static JsonObject asset(String name) {
        JsonObject asset = new JsonObject();
        asset.addProperty("name", name);
        asset.addProperty("size", 3);
        asset.addProperty("digest", ABC_SHA256);
        return asset;
    }
}
