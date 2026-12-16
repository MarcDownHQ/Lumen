package com.arzaroth.lumen;

/** One of a theme's own settings: a row of choices in Lumen settings, kept as an int under `key`. Label and values are string resources. */
final class Option {
    final String key;
    final int label, fallback;
    final int[] values;

    Option(String key, int label, int fallback, int... values) {
        this.key = key;
        this.label = label;
        this.fallback = fallback;
        this.values = values;
    }
}
