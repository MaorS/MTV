package com.mtv.tv.data;

import android.content.Context;
import java.util.Arrays;
import java.util.Locale;

public final class CountryStore {
    private final Context context;
    public CountryStore(Context context) { this.context = context.getApplicationContext(); }

    public String get() {
        String code = context.getSharedPreferences("preferences", Context.MODE_PRIVATE)
                .getString("country", "");
        return Arrays.asList(Locale.getISOCountries()).contains(code) ? code : "";
    }

    public void set(String code) {
        if (!Arrays.asList(Locale.getISOCountries()).contains(code)) {
            throw new IllegalArgumentException("Invalid country code");
        }
        context.getSharedPreferences("preferences", Context.MODE_PRIVATE)
                .edit().putString("country", code).apply();
    }
}
