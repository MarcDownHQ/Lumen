package com.arzaroth.lumen;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

final class ThemeBrowser {
    static final int FOLDER = 301;
    private static final Executor IMPORTS = Executors.newSingleThreadExecutor();
    private static final Executor COVERS = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LumenActivity home;
    private final SharedPreferences prefs;
    private final Menu menu;
    private final ThemeStore store;
    private final ThemeSources sources;
    private Runnable preview;
    private AlertDialog dialog;
    private Menu.Page pending;

    ThemeBrowser(LumenActivity home, SharedPreferences prefs, ThemeSources sources) {
        this.home = home;
        this.prefs = prefs;
        this.sources = sources;
        menu = home.menu();
        store = new ThemeStore(home);
    }

    private String s(int id) {
        return home.getString(id);
    }

    private Theme current() {
        return Themes.byId(prefs.getString(Prefs.THEME, ""));
    }

    void open() {
        if (pending != null) home.dropMenu(pending);
        else show(current());
    }

    private void show(Theme theme) {
        home.dropMenu(library(theme));
        menu.onDismiss(() -> {
            cancelPreview();
            home.applySettings();
        });
        home.wear(theme);
    }

    private void cancelPreview() {
        if (preview != null) main.removeCallbacks(preview);
        preview = null;
    }

    private Menu.Page library(Theme theme) {
        List<Theme> themes = Themes.all();
        int at = themes.indexOf(theme);
        String[] names = new String[themes.size()];
        for (int i = 0; i < themes.size(); i++) names[i] = themes.get(i).name(home);
        Menu.Page page = new Menu.Page(title(R.string.theme_library, at, names.length), 540);
        Palette p = theme.palette();
        page.swatches = new int[]{p.hot, p.warm, p.glow, p.calm};
        page.add(Menu.Row.choice(s(R.string.theme_preview), names, at, i -> {
            Theme next = themes.get(i);
            menu.swap(library(next));
            cancelPreview();
            preview = () -> home.wear(next);
            main.postDelayed(preview, 220);
        }).onOk(() -> menu.move(1)));
        if (theme.id().equals(current().id())) {
            page.add(Menu.Row.note(s(R.string.theme_active)));
        } else {
            page.add(Menu.Row.action(s(R.string.theme_apply), () -> {
                prefs.edit().putString(Prefs.THEME, theme.id()).apply();
                menu.close();
            }));
        }
        page.add(Menu.Row.action(s(R.string.theme_community), this::community));
        page.add(Menu.Row.action(s(R.string.theme_url), this::url));
        page.add(Menu.Row.action(s(R.string.theme_folder), this::pickFolder));
        if (Themes.removable(theme.id())) {
            page.add(Menu.Row.action(s(R.string.theme_remove), () -> confirmRemoval(theme)));
        }
        return page;
    }

    private String title(int label, int at, int count) {
        return s(label) + "   " + (at + 1) + " / " + count;
    }

    private void confirmRemoval(Theme theme) {
        String message = home.getString(theme.id().equals(current().id()) ? R.string.theme_reset : R.string.theme_forget, theme.name(home));
        menu.push(Menu.Page.ask(s(R.string.theme_remove), message, s(R.string.cancel), menu::pop,
                s(R.string.theme_remove), () -> {
                    change(() -> {
                        store.remove(theme.id());
                        return null;
                    });
                }, 0));
    }

    private void community() {
        Menu.Page loading = notice(R.string.theme_loading);
        menu.push(loading);
        request(loading, () -> sources.catalog(home.getResources().getConfiguration().getLocales().get(0)), entries -> {
            if (entries.isEmpty()) menu.replace(notice(R.string.theme_empty));
            else catalog(entries, 0);
        });
    }

    private void catalog(List<ThemeSources.Entry> entries, int at) {
        ThemeSources.Entry entry = entries.get(at);
        String[] names = new String[entries.size()];
        for (int i = 0; i < names.length; i++) names[i] = entries.get(i).name;
        Runnable download = () -> change(() -> store.install(sources.remote(entry.address()), entry.id));
        Menu.Page page = new Menu.Page(title(R.string.theme_community, at, names.length), 540)
                .add(Menu.Row.choice(s(R.string.theme), names, at, i -> catalog(entries, i)).onOk(download))
                .add(Menu.Row.action(s(R.string.theme_download), download));
        menu.replace(page);
        main.postDelayed(() -> {
            if (menu.showing(page)) loadCover(entry, page);
        }, 180);
    }

    private void loadCover(ThemeSources.Entry entry, Menu.Page page) {
        COVERS.execute(() -> {
            try {
                Bitmap cover = sources.preview(entry);
                main.post(() -> {
                    if (menu.showing(page)) {
                        page.preview = cover;
                        menu.swap(page);
                    }
                });
            } catch (Exception ignored) {
            }
        });
    }

    private void url() {
        EditText field = new EditText(home);
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        field.setHint("https://example.org/theme.json");
        dialog = new AlertDialog.Builder(home).setTitle(R.string.theme_url).setView(field)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.theme_download, (d, which) -> {
                    String address = field.getText().toString();
                    change(() -> store.install(sources.remote(address), null));
                }).show();
        field.requestFocus();
    }

    void stop() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }

    private void pickFolder() {
        try {
            home.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), FOLDER);
        } catch (ActivityNotFoundException | SecurityException e) {
            menu.push(notice(R.string.theme_no_picker));
        }
    }

    void folder(Uri uri) {
        if (uri == null) open();
        else change(() -> store.install(ThemeSources.local(home.getContentResolver(), uri), null));
    }

    private Menu.Page notice(int message) {
        return new Menu.Page(s(R.string.theme), 540).add(Menu.Row.note(s(message)));
    }

    private void change(Callable<String> operation) {
        pending = notice(R.string.theme_working);
        home.dropMenu(pending);
        request(pending, operation, id -> show(id == null ? current() : Themes.byId(id)));
    }

    private <T> void request(Menu.Page loading, Callable<T> operation, Consumer<T> success) {
        IMPORTS.execute(() -> {
            try {
                T result = operation.call();
                main.post(() -> {
                    if (pending == loading) {
                        pending = null;
                        if (!Themes.contains(prefs.getString(Prefs.THEME, "space"))) {
                            prefs.edit().remove(Prefs.THEME).apply();
                            if (!home.isDestroyed()) home.applySettings();
                        }
                    }
                    if (menu.showing(loading)) success.accept(result);
                });
            } catch (Exception e) {
                int message = e instanceof ThemeStore.Duplicate ? R.string.theme_duplicate : R.string.theme_failed;
                main.post(() -> {
                    if (pending == loading) pending = null;
                    if (!menu.showing(loading)) return;
                    open();
                    Toast.makeText(home, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
