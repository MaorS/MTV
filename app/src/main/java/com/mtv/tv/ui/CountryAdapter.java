package com.mtv.tv.ui;

import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class CountryAdapter extends RecyclerView.Adapter<CountryAdapter.Holder> {
    /** Pinned above the alphabetical list. */
    private static final String PINNED = "IL";
    private static final int REGIONAL_INDICATOR_A = 0x1F1E6;

    private final List<String> codes = new ArrayList<>(Arrays.asList(Locale.getISOCountries()));
    private final Consumer<String> onSelect;

    public CountryAdapter(Consumer<String> onSelect) {
        this.onSelect = onSelect;
        Collections.sort(codes, order());
    }

    static Comparator<String> order() {
        return (a, b) -> {
            boolean pinnedA = PINNED.equals(a), pinnedB = PINNED.equals(b);
            if (pinnedA != pinnedB) return pinnedA ? -1 : 1;
            return name(a).compareToIgnoreCase(name(b));
        };
    }

    public static String name(String code) {
        return new Locale("", code).getDisplayCountry(Locale.getDefault());
    }

    /** The regional-indicator pair that renders as {@code code}'s flag. */
    static String flag(String code) {
        if (code == null || code.length() != 2) return "";
        String upper = code.toUpperCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 2; i++) {
            char letter = upper.charAt(i);
            if (letter < 'A' || letter > 'Z') return "";
            builder.appendCodePoint(REGIONAL_INDICATOR_A + (letter - 'A'));
        }
        return builder.toString();
    }

    static String label(String code) {
        String flag = flag(code);
        return (flag.isEmpty() ? "" : flag + "  ") + name(code) + "  ·  " + code;
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        TextView view = Ui.button(parent.getContext(), "", () -> {});
        view.setGravity(android.view.Gravity.CENTER_VERTICAL);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(parent.getContext(), 58));
        params.setMargins(0, 0, Ui.dp(parent.getContext(), 16), Ui.dp(parent.getContext(), 10));
        view.setLayoutParams(params);
        return new Holder(view);
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        String code = codes.get(position);
        holder.text.setText(label(code));
        holder.text.setContentDescription(name(code));
        holder.text.setOnClickListener(v -> onSelect.accept(code));
    }

    @Override public int getItemCount() { return codes.size(); }
    static final class Holder extends RecyclerView.ViewHolder {
        final TextView text;
        Holder(TextView view) { super(view); text = view; }
    }
}
