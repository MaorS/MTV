package com.mtv.tv.ui;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.mtv.tv.R;
import com.mtv.tv.data.CountryStore;
import com.mtv.tv.data.GuidePoller;
import com.mtv.tv.data.IptvCatalogRepository;
import com.mtv.tv.domain.CatalogSections;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.NewsCuration;
import com.mtv.tv.domain.Program;
import com.mtv.tv.player.PlayerActivity;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

public final class MainActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private CountryStore store;
    private LinearLayout root;
    private Future<?> request;
    private int generation;
    private String screen = "";
    private BrowseScreen browse;
    private boolean started;
    private AppUpdates updates;
    private final Consumer<Map<String, Program>> guideListener = programs -> {
        if (browse != null) browse.setPrograms(programs);
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        store = new CountryStore(this);
        updates = new AppUpdates(this);
        if (store.get().isEmpty()) showCountries(); else loadCatalog();
    }

    private void base(String eyebrow, String heading, String subtitle) {
        root = Ui.column(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff202638, 0xff101521, 0xff090b11}));
        root.setPadding(Ui.dp(this, 56), Ui.dp(this, 32), Ui.dp(this, 56), Ui.dp(this, 28));
        TextView overline = Ui.text(this, eyebrow.toUpperCase(), 12, 0xff9ec9ff, true);
        TextView title = Ui.text(this, heading, 34, Ui.WHITE, true);
        TextView description = Ui.text(this, subtitle, 15, Ui.MUTED, false);
        root.addView(overline);
        root.addView(title);
        root.addView(description);
        setContentView(root);
    }

    private void showCountries() {
        GuidePoller.instance().remove(guideListener);
        browse = null;
        cancelRequest();
        screen = "countries";
        base("MTV  /  YOUR REGION", "Choose your country",
                "Your choice is saved on this device. You can change it in Settings.");
        RecyclerView list = new RecyclerView(this);
        list.setLayoutManager(new GridLayoutManager(this, 3));
        list.setAdapter(new CountryAdapter(code -> { store.set(code); loadCatalog(); }));
        list.setClipToPadding(false);
        list.setPadding(0, Ui.dp(this, 24), 0, 0);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        list.requestFocus();
    }

    private void showSettings() {
        GuidePoller.instance().remove(guideListener);
        browse = null;
        cancelRequest();
        screen = "settings";
        base("MTV  /  SETTINGS", "Settings",
                "Favorite country  ·  " + CountryAdapter.name(store.get()));
        TextView change = Ui.button(this, "Change country", this::showCountries);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Ui.dp(this, 240), ViewGroupHeight.WRAP);
        params.topMargin = Ui.dp(this, 30);
        root.addView(change, params);
        TextView check = Ui.button(this, getString(R.string.update_check), () -> updates.check(true));
        LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(
                Ui.dp(this, 240), ViewGroupHeight.WRAP);
        checkParams.topMargin = Ui.dp(this, 12);
        root.addView(check, checkParams);
        TextView credits = Ui.text(this, "Program guide: Broadcast Atlas. Sources include TVmaze "
                + "(CC BY-SA 4.0) and others.\nbroadcastatlas.com/about#sources"
                + "  ·  tvmaze.com/api#licensing", 13, Ui.MUTED, false);
        credits.setPadding(0, Ui.dp(this, 24), 0, 0);
        root.addView(credits);
        change.requestFocus();
    }

    private void loadCatalog() {
        GuidePoller.instance().remove(guideListener);
        browse = null;
        cancelRequest();
        screen = "browse";
        String country = store.get();
        if (country.isEmpty()) { showCountries(); return; }
        base("MTV  /  LIVE", "Discover live TV",
                CountryAdapter.name(country) + "  ·  Loading channels...");
        final int requestGeneration = generation;
        request = executor.submit(() -> {
            try {
                List<Channel> channels = new IptvCatalogRepository().load(country);
                Map<String, List<Channel>> sections = CatalogSections.collapseSingleChannelRows(
                        CatalogSections.deduplicate(NewsCuration.apply(country, channels,
                                CatalogSections.group(channels))));
                runOnUiThread(() -> {
                    if (generation == requestGeneration && !isFinishing()) showCatalog(country, sections);
                });
            } catch (IOException | IllegalStateException error) {
                runOnUiThread(() -> {
                    if (generation == requestGeneration && !isFinishing()) showError();
                });
            }
        });
    }

    private void showCatalog(String country, Map<String, List<Channel>> sections) {
        browse = new BrowseScreen(this, country, sections, this::showSettings, channel -> {
            Intent intent = new Intent(this, PlayerActivity.class);
            intent.putExtra("channel", channel);
            startActivity(intent);
        });
        browse.show();
        if (started) GuidePoller.instance().observe(guideListener);
    }

    private void showError() {
        base("MTV  /  LIVE", "Couldn't load channels",
                "Check your connection or try again. The directory may be unavailable.");
        TextView retry = Ui.button(this, "Try again", this::loadCatalog);
        TextView settings = Ui.button(this, "Settings", this::showSettings);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setPadding(0, Ui.dp(this, 24), 0, 0);
        buttons.addView(retry);
        buttons.addView(settings);
        root.addView(buttons);
        retry.requestFocus();
    }

    private void cancelRequest() {
        generation++;
        if (request != null) { request.cancel(true); request = null; }
    }

    @Override public void onBackPressed() {
        if (browse != null && browse.cancelMove()) return;
        if ("settings".equals(screen)) loadCatalog();
        else if ("countries".equals(screen) && !store.get().isEmpty()) showSettings();
        else super.onBackPressed();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (browse != null && browse.handleKeyEvent(event)) return true;
        return super.dispatchKeyEvent(event);
    }

    @Override protected void onDestroy() {
        cancelRequest();
        executor.shutdownNow();
        updates.destroy();
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        updates.resume();
    }

    @Override protected void onPause() {
        updates.pause();
        super.onPause();
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        if (browse != null) GuidePoller.instance().observe(guideListener);
    }

    @Override protected void onStop() {
        started = false;
        GuidePoller.instance().remove(guideListener);
        super.onStop();
    }

    private static final class ViewGroupHeight {
        static final int WRAP = -2;
    }
}
