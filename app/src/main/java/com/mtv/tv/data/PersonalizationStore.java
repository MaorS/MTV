package com.mtv.tv.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.ChannelMove;
import com.mtv.tv.domain.ChannelPlacement;
import com.mtv.tv.domain.PersonalizedSections;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PersonalizationStore {
    private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();
    private static final Type PLACEMENTS =
            new TypeToken<Map<String, Map<String, Boolean>>>() {}.getType();
    private final Context context;
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();

    public PersonalizationStore(Context context) {
        this.context = context.getApplicationContext();
        preferences = this.context.getSharedPreferences("personalization", Context.MODE_PRIVATE);
    }

    public Set<String> favorites(String country) {
        return new HashSet<>(preferences.getStringSet("favorites." + country, new HashSet<>()));
    }

    public void toggleFavorite(String country, String channel) {
        Set<String> favorites = favorites(country);
        if (!favorites.add(channel)) favorites.remove(channel);
        preferences.edit().putStringSet("favorites." + country, favorites).apply();
    }

    public List<String> order(String country, String row) {
        String data = preferences.getString("order." + country + "." + row, "[]");
        try {
            List<String> values = gson.fromJson(data, STRING_LIST);
            if (values == null || values.contains(null)) throw new JsonParseException("Invalid order");
            return values;
        } catch (JsonParseException error) {
            Log.e("PersonalizationStore", "Invalid saved channel order", error);
            Toast.makeText(context, "Saved channel order could not be read.", Toast.LENGTH_LONG).show();
            return new ArrayList<>();
        }
    }

    public void saveOrder(String country, String row, List<String> ids) {
        preferences.edit().putString("order." + country + "." + row, gson.toJson(ids)).apply();
    }

    public Map<String, Map<String, Boolean>> placements(String country) {
        try {
            return readPlacements(country);
        } catch (JsonParseException | ClassCastException error) {
            reportPlacements(error);
            return new LinkedHashMap<>();
        }
    }

    public boolean saveMove(String country, Map<String, List<Channel>> catalog, ChannelMove move) {
        Map<String, List<Channel>> preview = move.preview();
        Map<String, Map<String, Boolean>> changes;
        try {
            changes = readPlacements(country);
        } catch (JsonParseException | ClassCastException error) {
            reportPlacements(error);
            return false;
        }
        Set<String> touched = new LinkedHashSet<>();
        touched.add(move.origin());
        touched.add(move.row());
        SharedPreferences.Editor editor = preferences.edit();
        for (String row : touched) {
            List<Channel> visible = preview.get(row);
            ChannelPlacement.update(changes, catalog, row, move.channelId(),
                    ChannelMove.indexOf(visible, move.channelId()) >= 0);
            Set<String> merged = new LinkedHashSet<>();
            for (Channel channel : visible) merged.add(channel.id);
            merged.addAll(order(country, row));
            editor.putString("order." + country + "." + row, gson.toJson(merged));
        }
        Set<String> favorites = favorites(country);
        if (PersonalizedSections.FAVORITES.equals(move.row())) favorites.add(move.channelId());
        else if (PersonalizedSections.FAVORITES.equals(move.origin())) favorites.remove(move.channelId());
        editor.putStringSet("favorites." + country, favorites);
        editor.putString("placements." + country, gson.toJson(changes)).apply();
        return true;
    }

    private Map<String, Map<String, Boolean>> readPlacements(String country) {
        String data = preferences.getString("placements." + country, "{}");
        Map<String, Map<String, Boolean>> result = gson.fromJson(data, PLACEMENTS);
        if (result == null || result.containsKey(null)) throw new JsonParseException("Invalid placement");
        for (Map<String, Boolean> row : result.values()) {
            if (row == null || row.containsKey(null) || row.containsValue(null)) {
                throw new JsonParseException("Invalid placement");
            }
        }
        return result;
    }

    private void reportPlacements(Exception error) {
        Log.e("PersonalizationStore", "Invalid saved channel placements", error);
        Toast.makeText(context, "Saved channel placement is invalid; unable to save moves.",
                Toast.LENGTH_LONG).show();
    }
}
