package com.mtv.tv.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.mtv.tv.data.PersonalizationStore;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.ChannelMove;
import com.mtv.tv.domain.ChannelPlacement;
import com.mtv.tv.domain.NewsCuration;
import com.mtv.tv.domain.PersonalizedSections;
import com.mtv.tv.domain.Program;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class BrowseScreen {
    private final AppCompatActivity activity;
    private final String country;
    private final Map<String, List<Channel>> catalog;
    private final PersonalizationStore store;
    private final Runnable settings;
    private final Consumer<Channel> play;
    private Map<String, List<Channel>> rows;
    private RecyclerView list;
    private SectionAdapter adapter;
    private ChannelFocus focus;
    private TextView hint;
    private ChannelMove move;

    public BrowseScreen(AppCompatActivity activity, String country,
                        Map<String, List<Channel>> catalog, Runnable settings,
                        Consumer<Channel> play) {
        this.activity = activity;
        this.country = country;
        this.catalog = catalog;
        this.settings = settings;
        this.play = play;
        this.store = new PersonalizationStore(activity);
    }

    public void show() {
        LinearLayout root = Ui.column(activity);
        root.setPadding(Ui.dp(activity, 52), Ui.dp(activity, 28),
                Ui.dp(activity, 52), Ui.dp(activity, 24));
        root.setClipChildren(true);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff202638, 0xff101521, 0xff090b11}));
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = Ui.text(activity, "MTV", 15, Ui.WHITE, true);
        brand.setLetterSpacing(.2f);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        SettingsButton settingsButton = new SettingsButton(activity, settings);
        top.addView(settingsButton);
        root.addView(top);
        TextView title = Ui.text(activity, "Discover", 36, Color.WHITE, true);
        title.setPadding(0, Ui.dp(activity, 12), 0, 0);
        root.addView(title);
        root.addView(Ui.text(activity, CountryAdapter.name(country) + "  ·  Live channels",
                16, 0xffc2cbd8, false));
        hint = Ui.text(activity, "Hold Select on a channel to favorite or move",
                13, Ui.MUTED, false);
        hint.setPadding(0, Ui.dp(activity, 6), 0, Ui.dp(activity, 10));
        root.addView(hint);
        list = new RecyclerView(activity);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setClipToPadding(false);
        list.setClipChildren(true);
        rows = buildRows();
        List<String> missing = "IL".equals(country)
                ? NewsCuration.missing(catalog.get("news")) : new ArrayList<>();
        String newsNotice = missing.isEmpty() ? ""
                : "Unavailable in this catalog: " + String.join(", ", missing);
        adapter = new SectionAdapter(rows, store.favorites(country), newsNotice, play, this::showOptions);
        list.setAdapter(adapter);
        focus = new ChannelFocus(list, adapter);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        if (catalog.isEmpty()) {
            root.addView(Ui.text(activity, "No supported HTTPS HLS streams found for this country.",
                    16, Ui.MUTED, false));
        }
        activity.setContentView(root);
        if (catalog.isEmpty()) settingsButton.requestFocus(); else list.requestFocus();
    }

    private Map<String, List<Channel>> buildRows() {
        return PersonalizedSections.build(ChannelPlacement.apply(catalog, store.placements(country)),
                store.favorites(country),
                row -> store.order(country, row));
    }

    public void setPrograms(Map<String, Program> programs) {
        adapter.setPrograms(list, programs);
    }

    private void showOptions(String row, Channel channel) {
        Set<String> favorites = store.favorites(country);
        List<Channel> channels = rows.get(row);
        int index = ChannelMove.indexOf(channels, channel.id);
        if (index < 0) return;
        List<ChannelMenu.Action> actions = new ArrayList<>();
        boolean favorite = favorites.contains(channel.id);
        actions.add(new ChannelMenu.Action(favorite ? "Remove from Favorites" : "Add to Favorites",
                favorite ? "\u2605" : "\u2606", () -> {
                    store.toggleFavorite(country, channel.id);
                    refreshAfterAction(row, channel.id);
                }));
        actions.add(new ChannelMenu.Action("Move", "\u2195", () -> beginMove(row, channel)));
        ChannelMenu.show(activity, channel.name, actions);
    }

    void beginMove(String row, Channel channel) {
        move = new ChannelMove(rows, row, channel);
        renderMove();
    }

    public boolean handleKeyEvent(KeyEvent event) {
        if (move == null) return false;
        int key = event.getKeyCode();
        boolean direction = key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT
                || key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN;
        boolean select = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        boolean back = key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_ESCAPE;
        if (!direction && !select && !back) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN && direction) {
            boolean changed;
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) changed = move.horizontal(-1);
            else if (key == KeyEvent.KEYCODE_DPAD_RIGHT) changed = move.horizontal(1);
            else if (key == KeyEvent.KEYCODE_DPAD_UP) changed = move.vertical(-1);
            else changed = move.vertical(1);
            if (changed) renderMove();
        } else if (event.getAction() == KeyEvent.ACTION_UP && (select || back)) {
            finishMove(select);
        }
        return true;
    }

    public boolean cancelMove() {
        if (move == null) return false;
        finishMove(false);
        return true;
    }

    private void renderMove() {
        rows = move.preview();
        Set<String> favorites = new HashSet<>(store.favorites(country));
        if (PersonalizedSections.FAVORITES.equals(move.row())) favorites.add(move.channelId());
        else if (PersonalizedSections.FAVORITES.equals(move.origin())) favorites.remove(move.channelId());
        hint.setText("Move with arrows  ·  Select to place  ·  Back to cancel");
        focus.hold();
        adapter.update(rows, favorites, move.row(), move.channelId());
        focus.restore(rows, move.row(), move.channelId());
    }

    private void finishMove(boolean save) {
        ChannelMove finished = move;
        if (save) save = store.saveMove(country, catalog, finished);
        move = null;
        hint.setText("Hold Select on a channel to favorite or move");
        rows = buildRows();
        focus.hold();
        adapter.update(rows, store.favorites(country));
        focus.restore(rows, save ? finished.row() : finished.origin(), finished.channelId());
    }

    private void refreshAfterAction(String row, String id) {
        rows = buildRows();
        focus.hold();
        adapter.update(rows, store.favorites(country));
        focus.restore(rows, row, id);
    }
}
