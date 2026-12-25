package com.mtv.tv.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;
import com.mtv.tv.R;
import com.mtv.tv.data.UpdateRepository;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class AppUpdates {
    private static final String TAG = "AppUpdates";
    private final MainActivity activity;
    private final UpdateRepository repository = new UpdateRepository();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean checked;
    private boolean checking;
    private boolean manualCheck;
    private boolean resumed;
    private boolean offer;
    private boolean awaitingPermission;
    private File apk;
    private String releaseTag;
    private AlertDialog dialog;

    AppUpdates(MainActivity activity) {
        this.activity = activity;
    }

    void resume() {
        resumed = true;
        if (awaitingPermission) {
            awaitingPermission = false;
            if (activity.getPackageManager().canRequestPackageInstalls()) install();
        }
        if (!checked) check(false);
        showOffer();
    }

    void pause() {
        resumed = false;
    }

    void destroy() {
        executor.shutdownNow();
        if (dialog != null) dialog.dismiss();
    }

    void check(boolean manual) {
        if (manual) {
            manualCheck = true;
            notify(R.string.update_checking);
        }
        if (checking) return;
        checked = true;
        checking = true;
        executor.execute(() -> {
            try {
                PackageManager packages = activity.getPackageManager();
                String packageName = activity.getPackageName();
                long installedVersion = PackageInfoCompat.getLongVersionCode(
                        packages.getPackageInfo(packageName, 0));
                UpdateRepository.Release release = repository.latest(installedVersion);
                File downloaded = release == null ? null : repository.download(release, activity.getCacheDir());
                if (downloaded != null) {
                    PackageInfo archive = packages.getPackageArchiveInfo(downloaded.getPath(), 0);
                    if (archive == null || !packageName.equals(archive.packageName)
                            || release.versionCode != PackageInfoCompat.getLongVersionCode(archive)) {
                        throw new IOException("Downloaded APK does not match its release");
                    }
                }
                activity.runOnUiThread(() -> complete(downloaded, release, false));
            } catch (IOException | PackageManager.NameNotFoundException error) {
                Log.w(TAG, "Could not check for or download an update", error);
                activity.runOnUiThread(() -> complete(null, null, true));
            }
        });
    }

    private void complete(File downloaded, UpdateRepository.Release release, boolean failed) {
        if (activity.isDestroyed() || activity.isFinishing()) return;
        checking = false;
        if (downloaded != null) {
            apk = downloaded;
            releaseTag = release.tag;
            offer = true;
            showOffer();
        } else if (manualCheck) {
            notify(failed ? R.string.update_failed : R.string.update_current);
        }
        manualCheck = false;
    }

    private void showOffer() {
        if (!resumed || activity.isFinishing() || !offer || dialog != null) return;
        offer = false;
        dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.update_ready)
                .setMessage(activity.getString(R.string.update_ready_message, releaseTag))
                .setNegativeButton(R.string.update_later, null)
                .setPositiveButton(R.string.update_install, (prompt, button) -> install())
                .create();
        dialog.setOnDismissListener(prompt -> dialog = null);
        dialog.show();
    }

    private void install() {
        try {
            if (apk == null || !apk.isFile()) {
                notify(R.string.update_failed);
            } else if (!activity.getPackageManager().canRequestPackageInstalls()) {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName())));
                awaitingPermission = true;
            } else {
                Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".updates", apk);
                activity.startActivity(new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            }
        } catch (ActivityNotFoundException | SecurityException error) {
            Log.w(TAG, "No available installer or permission settings", error);
            notify(R.string.update_install_unavailable);
        }
    }

    private void notify(int message) {
        if (resumed) Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }
}
