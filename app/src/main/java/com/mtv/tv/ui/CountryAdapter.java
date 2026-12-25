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
    private final List<String> codes = new ArrayList<>(Arrays.asList(Locale.getISOCountries()));
    private final Consumer<String> onSelect;

    public CountryAdapter(Consumer<String> onSelect) {
        this.onSelect = onSelect;
        Collections.sort(codes, Comparator.comparing(CountryAdapter::name));
    }

    public static String name(String code) {
        return new Locale("", code).getDisplayCountry(Locale.getDefault());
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
        holder.text.setText(name(code) + "  ·  " + code);
        holder.text.setContentDescription(name(code));
        holder.text.setOnClickListener(v -> onSelect.accept(code));
    }

    @Override public int getItemCount() { return codes.size(); }
    static final class Holder extends RecyclerView.ViewHolder {
        final TextView text;
        Holder(TextView view) { super(view); text = view; }
    }
}
