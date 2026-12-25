package com.mtv.tv.ui;

import static org.junit.Assert.*;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.mtv.tv.R;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LauncherArtworkTest {
    @Test public void launcherArtworkLoadsAndRendersOnTv() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        assertTrue(context.getPackageManager().getApplicationIcon(context.getPackageName())
                instanceof AdaptiveIconDrawable);
        assertNotNull(context.getPackageManager().getApplicationBanner(context.getPackageName()));
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                LinearLayout root = Ui.column(activity);
                root.setGravity(Gravity.CENTER);
                root.setBackgroundColor(0xff10131e);
                TextView title = Ui.text(activity, "MTV  /  Launcher artwork", 28, Ui.WHITE, true);
                title.setGravity(Gravity.CENTER);
                root.addView(title);
                LinearLayout artwork = new LinearLayout(activity);
                artwork.setGravity(Gravity.CENTER);
                artwork.setPadding(0, Ui.dp(activity, 36), 0, Ui.dp(activity, 24));
                ImageView icon = new ImageView(activity);
                icon.setImageResource(R.drawable.tv_icon);
                LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                        Ui.dp(activity, 160), Ui.dp(activity, 160));
                iconParams.setMarginEnd(Ui.dp(activity, 48));
                artwork.addView(icon, iconParams);
                ImageView banner = new ImageView(activity);
                banner.setImageResource(R.drawable.tv_banner);
                artwork.addView(banner, new LinearLayout.LayoutParams(
                        Ui.dp(activity, 320), Ui.dp(activity, 180)));
                root.addView(artwork);
                TextView caption = Ui.text(activity, "Adaptive app icon                 Android TV banner",
                        16, Ui.MUTED, false);
                caption.setGravity(Gravity.CENTER);
                root.addView(caption);
                activity.setContentView(root);
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            SystemClock.sleep(400);
            Bitmap screenshot = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
            assertNotNull(screenshot);
            try (FileOutputStream output = new FileOutputStream(new File(context.getFilesDir(),
                    "launcher-artwork.png"))) {
                assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, output));
            } finally {
                screenshot.recycle();
            }
        }
    }
}
