package com.mtv.tv.domain;

import java.util.Locale;

/** Human names for the audio and subtitle tracks a stream carries. */
public final class TrackLabels {
    private TrackLabels() {}

    public static String describe(String label, String language, int channelCount, int index) {
        return describe(label, language, channelCount, index, Locale.getDefault());
    }

    /**
     * The stream's own label when it has one, otherwise the language written in
     * {@code displayIn}, otherwise a numbered fallback. Surround sound is called
     * out the way tvOS calls it out, since it is what tells two dubs apart.
     */
    public static String describe(String label, String language, int channelCount, int index,
                                  Locale displayIn) {
        if (label != null && !label.trim().isEmpty()) {
            return withChannels(label.trim(), channelCount);
        }
        String named = language(language, displayIn);
        return withChannels(named != null ? named : "Track " + (index + 1), channelCount);
    }

    /** The language's name in {@code displayIn}, or null when the code says nothing. */
    static String language(String language, Locale displayIn) {
        if (language == null || language.trim().isEmpty()) return null;
        String code = language.trim();
        if (code.equalsIgnoreCase("und") || code.equalsIgnoreCase("mul")
                || code.equalsIgnoreCase("zxx")) {
            return null;
        }
        String display = Locale.forLanguageTag(code).getDisplayLanguage(displayIn);
        return display.isEmpty() || display.equalsIgnoreCase(code) ? null : display;
    }

    private static String withChannels(String name, int channelCount) {
        if (channelCount < 6) return name;
        return name + "  \u00b7  " + (channelCount >= 8 ? "7.1" : "5.1");
    }
}
