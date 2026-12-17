package com.arzaroth.lumen;

import android.content.ComponentName;
import android.graphics.Bitmap;

final class AppEntry {
    final ComponentName component;
    final String label;
    final Bitmap banner;
    final int accent;
    final boolean systemApp;

    AppEntry(ComponentName component, String label, Bitmap banner, int accent, boolean systemApp) {
        this.component = component;
        this.label = label;
        this.banner = banner;
        this.accent = accent;
        this.systemApp = systemApp;
    }

    String key() {
        return component.flattenToShortString();
    }
}
