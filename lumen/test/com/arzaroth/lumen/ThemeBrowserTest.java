package com.arzaroth.lumen;

import static com.arzaroth.lumen.ActivityTest.key;
import static com.arzaroth.lumen.UpdaterTest.until;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w960dp-h540dp-land-mdpi")
public class ThemeBrowserTest {
    private ActivityController<LumenActivity> controller;
    private SharedPreferences prefs;
    private LumenActivity home;
    private Menu menu;
    private ThemeBrowser browser;

    @Before
    public void start() {
        prefs = Robo.context().getSharedPreferences("lumen", Context.MODE_PRIVATE);
        prefs.edit().clear().putInt(Prefs.INTRO, 1).commit();
        ActivityTest.apps(2);
        controller = ActivityTest.launch(null);
        home = controller.get();
        menu = home.menu();
        browser = new ThemeBrowser(home, prefs, ThemeSourcesTest.catalogFiles(
                "[{\"id\":\"aurora\",\"name\":\"Northern Lights\"}]"));
        Robo.set(home, "browser", browser);
        home.dropMenu(((LumenSettings) Robo.get(home, "settings")).root());
        menu.move(1);
        menu.activate();
        key(home, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Preview", page().rows.get(0).label);
    }

    @After
    public void stop() throws Exception {
        controller.pause().stop().destroy();
        if (Themes.removable("aurora")) new ThemeStore(Robo.context()).remove("aurora");
    }

    private Menu.Page page() {
        return Robo.call(menu, "top");
    }

    private String wearing() {
        return Robo.<Theme>get(Robo.get(home, "stage"), "theme").id();
    }

    private void draw() {
        Robo.idle(400);
        Robo.wrap(menu);
        menu.draw(Robo.canvas(menu.getWidth(), menu.getHeight()));
        assertTrue(menu.getHeight() < 450);
    }

    @Test
    public void previewsAreTemporaryUntilApply() {
        key(home, KeyEvent.KEYCODE_DPAD_RIGHT);
        draw();
        assertEquals("fireworks", wearing());
        assertFalse(prefs.contains(Prefs.THEME));
        key(home, KeyEvent.KEYCODE_BACK);
        assertEquals("space", wearing());
        home.browseThemes();
        menu.side(1);
        menu.activate();
        menu.activate();
        assertEquals("fireworks", prefs.getString(Prefs.THEME, ""));
        assertEquals("fireworks", wearing());
        home.browseThemes();
        menu.side(-1);
        menu.close();
        Robo.idle(400);
        assertEquals("fireworks", wearing());
    }

    @Test
    public void downloadsPreviewsAppliesAndRemovesAnActiveTheme() {
        menu.move(1);
        menu.activate();
        until(() -> page().preview != null);
        draw();
        menu.activate();
        until(() -> wearing().equals("aurora"));
        assertTrue(Themes.removable("aurora"));
        assertFalse(prefs.contains(Prefs.THEME));
        menu.move(1);
        menu.activate();
        assertEquals("aurora", prefs.getString(Prefs.THEME, ""));
        home.browseThemes();
        menu.move(1);
        menu.activate();
        until(() -> page().rows.get(0).label.startsWith("All available"));
        menu.pop();
        menu.move(-1);
        menu.move(-1);
        menu.activate();
        assertTrue(page().isQuestion());
        menu.activate();
        assertTrue(Themes.contains("aurora"));
        menu.activate();
        menu.side(1);
        menu.activate();
        until(() -> wearing().equals("space"));
        assertFalse(Themes.contains("aurora"));
        assertFalse(prefs.contains(Prefs.THEME));
    }

    private EditText field(View view) {
        if (view instanceof EditText) return (EditText) view;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText child = field(group.getChildAt(i));
                if (child != null) return child;
            }
        }
        return null;
    }

    private void enterUrl(String address) {
        page().rows.get(3).action.run();
        AlertDialog dialog = Robo.get(browser, "dialog");
        field(dialog.getWindow().getDecorView()).setText(address);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        Robo.idle(1);
    }

    @Test
    public void userLinksBypassTheCatalogAndErrorsPreserveTheCurrentTheme() {
        String address = "https://my-site.example/dusk/metadata.json";
        ThemeSources sources = new ThemeSources(url -> {
            if (url.toString().equals(address)) return new java.io.FileInputStream("../catalog/aurora/theme.json");
            if (url.toString().equals("https://my-site.example/dusk/fjord.jpg")) return new java.io.FileInputStream("../catalog/aurora/fjord.jpg");
            throw new java.io.IOException();
        });
        browser = new ThemeBrowser(home, prefs, sources);
        browser.open();
        enterUrl(address);
        until(() -> wearing().equals("aurora"));
        menu.close();
        browser.open();
        enterUrl(address);
        until(() -> home.getString(R.string.theme_duplicate).equals(ShadowToast.getTextOfLatestToast()));
        assertEquals("space", wearing());
        enterUrl("file:///data");
        until(() -> home.getString(R.string.theme_failed).equals(ShadowToast.getTextOfLatestToast()));
        assertFalse(prefs.contains(Prefs.THEME));
        browser.stop();
    }

    @Test
    public void folderPickerReturnsToHomeEvenWhenCanceledOrUnreadable() {
        page().rows.get(4).action.run();
        assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, shadowOf(home).getNextStartedActivityForResult().intent.getAction());
        home.onActivityResult(ThemeBrowser.FOLDER, Activity.RESULT_CANCELED, null);
        assertEquals("Preview", page().rows.get(0).label);
        home.onActivityResult(ThemeBrowser.FOLDER, Activity.RESULT_OK, new Intent().setData(Uri.parse("file:///")));
        until(() -> home.getString(R.string.theme_failed).equals(ShadowToast.getTextOfLatestToast()));
        assertEquals("space", wearing());
    }
}
