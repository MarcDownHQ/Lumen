package com.arzaroth.lumen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowNetworkCapabilities;
import org.robolectric.shadows.ShadowSystemClock;

import java.util.ArrayList;
import java.util.Calendar;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w960dp-h540dp-land-mdpi")
public class ActivityTest {
    private Application app;
    private SharedPreferences prefs;

    @Before
    public void setUp() {
        app = (Application) Robo.context();
        prefs = app.getSharedPreferences("lumen", Context.MODE_PRIVATE);
        prefs.edit().clear().putInt(Prefs.INTRO, 1).commit();
    }

    @After
    public void tearDown() {
        Wall.clock = System::currentTimeMillis;
    }

    static void apps(int n) {
        String[] pkgs = new String[n];
        for (int i = 0; i < n; i++) pkgs[i] = i == 0 ? "com.netflix.ninja" : "org.example.app" + i;
        AppsTest.install(pkgs);
    }

    static ActivityController<LumenActivity> launch(Intent intent) {
        ActivityController<LumenActivity> c = intent == null ? Robolectric.buildActivity(LumenActivity.class)
                : Robolectric.buildActivity(LumenActivity.class, intent);
        c.setup();
        waitForApps(c.get());
        return c;
    }

    static void waitForApps(LumenActivity a) {
        for (int i = 0; i < 300; i++) {
            ShadowLooper.idleMainLooper();
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (i > 40 && !(boolean) Robo.get(a, "firstLayout")) break;
        }
        Robo.idle(800);
    }

    static void key(LumenActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        Robo.idle(60);
    }

    static void longPress(LumenActivity a) {
        long t = SystemClock.uptimeMillis();
        a.dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 0));
        a.dispatchKeyEvent(new KeyEvent(t, t + 100, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 1));
        a.dispatchKeyEvent(new KeyEvent(t, t + 700, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 2));
        a.dispatchKeyEvent(new KeyEvent(t, t + 750, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 3));
        a.dispatchKeyEvent(new KeyEvent(t, t + 800, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 0));
        Robo.idle(60);
    }

    static void startMoving(LumenActivity a) {
        longPress(a);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
    }

    private Intent started() {
        return shadowOf(app).getNextStartedActivity();
    }

    @Test
    public void walksTheDockTheGridAndTheTopBar() {
        apps(13);
        LumenActivity a = launch(null).get();
        assertEquals(13, ((ArrayList<?>) Robo.get(a, "tiles")).size());
        key(a, KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < 5; i++) key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        for (int i = 0; i < 4; i++) key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        assertEquals(0, (int) Robo.get(a, "zone"));
        key(a, KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < 3; i++) key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_BACK);
        a.onWindowFocusChanged(true);
        a.onWindowFocusChanged(false);
        assertFalse(a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A)));
        KeyEvent cancelled = KeyEvent.changeFlags(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK), KeyEvent.FLAG_CANCELED);
        a.dispatchKeyEvent(cancelled);
        a.dispatchKeyEvent(KeyEvent.changeFlags(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER), KeyEvent.FLAG_CANCELED));
    }

    @Test
    public void pillsOpenTheirMenusAndSettings() {
        apps(3);
        LumenActivity a = launch(null).get();
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        Menu menu = Robo.get(a, "menu");
        assertTrue(menu.isOpen());
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_LEFT);
        assertFalse(menu.isOpen());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(menu.isOpen());
        key(a, KeyEvent.KEYCODE_DPAD_LEFT);
        assertFalse(menu.isOpen());
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(Settings.ACTION_WIFI_SETTINGS, started().getAction());
        shadowOf(app).checkActivities(true);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        shadowOf(app).checkActivities(false);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(menu.isOpen());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(Settings.ACTION_SETTINGS, started().getAction());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_BACK);
        assertTrue(menu.isOpen());
        key(a, KeyEvent.KEYCODE_BACK);
        assertFalse(menu.isOpen());
        a.resetOrder();
        waitForApps(a);
        a.playIntro();
        Robo.idle(4000);
        a.playIntro();
        a.openSystemSettings();
        shadowOf(app).checkActivities(true);
        a.openSystemSettings();
    }

    @Test
    public void theSkyLooksTowardTheFocusedColumn() {
        apps(8);
        LumenActivity a = launch(null).get();
        Cosmos cosmos = Robo.get(Robo.get(a, "stage"), "backdrop");
        Robo.set(a, "index", 0);
        Robo.call(a, "applyFocus", false);
        assertEquals(-1f, Robo.<Float>get(cosmos, "parTarget"), 0f);
        for (int i = 0; i < 4; i++) key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(1f, Robo.<Float>get(cosmos, "parTarget"), 0f);
        assertEquals(0f, Robo.<Float>get(cosmos, "parYTarget"), 0f);
        View more = Robo.get(a, "more");
        assertTrue(Robo.<Boolean>get(a, "moreShown"));
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals(1f, Robo.<Float>get(cosmos, "parYTarget"), 0f);
        assertFalse(Robo.<Boolean>get(a, "moreShown"));
        Robo.idle(600);
        assertEquals(0f, more.getAlpha(), 0f);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        Robo.idle(1000);
        assertEquals(1f, more.getAlpha(), 0.01f);
        a.getSharedPreferences("lumen", android.content.Context.MODE_PRIVATE).edit().putInt(Prefs.PARALLAX, 1).commit();
        a.applySettings();
        assertEquals(0f, Robo.<Float>get(cosmos, "parTarget"), 0f);
        assertEquals(0f, (float) Robo.<Float>call(a, "parallaxOf", 3), 0f);
    }

    @Test
    public void theUpdateTakesTheScreenWhileItRuns() {
        apps(8);
        LumenActivity a = launch(null).get();
        Menu menu = Robo.get(a, "menu");
        Ascent ascent = Robo.get(a, "ascent");
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(menu.isOpen());
        a.showUpdate(Updater.State.CHECKING, null, 0);
        assertTrue(menu.isOpen());
        a.showUpdate(Updater.State.DOWNLOADING, "9.0.0", 10);
        assertFalse(menu.isOpen());
        assertTrue(ascent.shown());
        int focused = Robo.get(a, "index");
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(focused, (int) Robo.<Integer>get(a, "index"));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_UP));
        key(a, KeyEvent.KEYCODE_BACK);
        assertEquals(Ascent.Phase.GATHER, ascent.phase());
        a.showUpdate(Updater.State.INSTALLING, "9.0.0", 100);
        key(a, KeyEvent.KEYCODE_ESCAPE);
        assertEquals(Ascent.Phase.FADE, ascent.phase());
    }

    @Test
    public void aTilesBannerIsFoundWhereItIsDrawn() {
        apps(8);
        LumenActivity a = launch(null).get();
        ArrayList<Tile> tiles = Robo.get(a, "tiles");
        Tile t = tiles.get(0);
        android.graphics.RectF banner = Robo.call(a, "bannerOnStage", t);
        assertEquals(t.imgW * t.getScaleX(), banner.width(), 0.5f);
        assertEquals(t.imgH * t.getScaleY(), banner.height(), 0.5f);
        ((android.view.ViewGroup) t.getParent()).removeView(t);
        assertNull(Robo.call(a, "bannerOnStage", t));
    }

    @Test
    public void theDockCanFollowWhatGetsOpened() {
        apps(8);
        LumenActivity a = launch(null).get();
        ArrayList<Tile> tiles = Robo.get(a, "tiles");
        String first = tiles.get(0).app.key();
        for (int i = 0; i < 3; i++) key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        String used = tiles.get(3).app.key();
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertNotNull(started());
        a.onPause();
        a.onResume();
        assertEquals(first, ((ArrayList<Tile>) Robo.get(a, "tiles")).get(0).app.key());
        a.getSharedPreferences("lumen", android.content.Context.MODE_PRIVATE).edit().putInt(Prefs.ORDER, 1).commit();
        a.applySettings();
        tiles = Robo.get(a, "tiles");
        assertEquals(used, tiles.get(0).app.key());
        assertEquals(used, tiles.get((int) Robo.<Integer>get(a, "index")).app.key());
        a.onPause();
        a.onResume();
        startMoving(a);
        assertEquals(0, a.getSharedPreferences("lumen", android.content.Context.MODE_PRIVATE).getInt(Prefs.ORDER, 1));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void theWeatherShowsBesideTheDateWhenAskedFor() throws Exception {
        try (LocalWeb web = new LocalWeb()) {
            Weather.forecast = web.base + "/forecast";
            Place.lookup = web.base + "/where";
            apps(3);
            LumenActivity a = launch(null).get();
            android.content.SharedPreferences prefs = a.getSharedPreferences("lumen", android.content.Context.MODE_PRIVATE);
            prefs.edit().putInt(Prefs.WEATHER, 1).commit();
            a.applySettings();
            Weather weather = Robo.get(a, "weather");
            ((java.util.function.Consumer<Weather.Now>) Robo.get(weather, "listener")).accept(new Weather.Now(0.5f, 0.4f, 0f, 21f));
            DateView date = Robo.get(a, "date");
            assertTrue(Robo.<String>get(date, "now").endsWith("\u00b0"));
            prefs.edit().putInt(Prefs.WEATHER, 0).commit();
            a.applySettings();
            assertFalse(Robo.<String>get(date, "now").contains("\u00b0"));
        }
    }

    @Test
    public void theThemesPaletteLightsTheClockAndTheUpdate() {
        apps(3);
        LumenActivity a = launch(null).get();
        int[] dust = Robo.get(Robo.get(a, "clock"), "dust");
        assertEquals(Palette.SPACE.dust[0], dust[0]);
        assertEquals(Palette.SPACE.glow, (int) Robo.get(Robo.get(a, "ascent"), "glow"));
        Palette ember = new Palette(0xFFFFF1C2, 0xFFFF9A3C, new int[] {0xFFFFE6C0, 0xFFFF8A3D},
                new int[] {0xFFFFF1C2, 0xFFFF8A3D}, 0xFFFF7A2A, 0xFF0C0504, 0xFFFFB27A);
        ClockView clock = Robo.get(a, "clock");
        clock.setPalette(ember);
        Ascent ascent = Robo.get(a, "ascent");
        ascent.setPalette(ember);
        assertEquals(ember.dust[1], dust[2]);
        assertEquals(ember.glow, (int) Robo.get(ascent, "glow"));
        a.applySettings();
        assertEquals(Palette.SPACE.glow, (int) Robo.get(ascent, "glow"));
    }

    @Test
    public void theRealSkyIsAskedForWhereTheTvIs() throws Exception {
        try (LocalWeb web = new LocalWeb()) {
            Place.lookup = web.base + "/where";
            web.pages.put("/where", "{\"loc\":\"48.85,2.35\"}");
            apps(3);
            LumenActivity a = launch(null).get();
            android.content.SharedPreferences prefs = a.getSharedPreferences("lumen", android.content.Context.MODE_PRIVATE);
            prefs.edit().clear().putInt(Prefs.REAL_SKY, 1).commit();
            a.applySettings();
            Cosmos cosmos = Robo.get(Robo.get(a, "stage"), "backdrop");
            UpdaterTest.until(() -> Robo.get(cosmos, "place") != null && Robo.get(cosmos, "catalog") != null);
            prefs.edit().putInt(Prefs.REAL_SKY, 0).commit();
            a.applySettings();
            assertNull(Robo.get(cosmos, "place"));
        }
    }

    @Test
    public void tilesLaunchAndRearrange() {
        apps(8);
        LumenActivity a = launch(null).get();
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertNotNull(started());
        shadowOf(app).checkActivities(true);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        shadowOf(app).checkActivities(false);
        startMoving(a);
        assertTrue(Robo.<Boolean>get(a, "moving"));
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(Robo.<Boolean>get(a, "moving"));
        key(a, KeyEvent.KEYCODE_MENU);
        key(a, KeyEvent.KEYCODE_MENU);
        key(a, KeyEvent.KEYCODE_MENU);
        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_MENU);
        String order = prefs.getString("order", "");
        assertTrue(order.contains("com.netflix.ninja"));
        a.onNewIntent(new Intent(Intent.ACTION_MAIN));
        a.onNewIntent(new Intent(LumenActivity.ACTION_INPUTS));
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        a.onNewIntent(new Intent(Intent.ACTION_MAIN));
        key(a, KeyEvent.KEYCODE_MENU);
        a.onNewIntent(new Intent(Intent.ACTION_MAIN));
        key(a, KeyEvent.KEYCODE_MENU);
        app.sendBroadcast(new Intent(Intent.ACTION_TIME_TICK));
        Intent added = new Intent(Intent.ACTION_PACKAGE_ADDED, android.net.Uri.parse("package:org.example.new"));
        app.sendBroadcast(added);
        Robo.idle(600);
        waitForApps(a);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void forceStopFallsBackToAppInfoWithoutTheService() {
        apps(3);
        LumenActivity a = launch(null).get();
        Menu menu = Robo.get(a, "menu");
        AppEntry first = ((ArrayList<Tile>) Robo.get(a, "tiles")).get(0).app;
        longPress(a);
        assertTrue(menu.isOpen());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(menu.isOpen());
        Intent stop = started();
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, stop.getAction());
        assertEquals("package:" + first.component.getPackageName(), stop.getDataString());
        assertNull(org.robolectric.shadows.ShadowToast.getTextOfLatestToast());

        longPress(a);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        Intent info = started();
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, info.getAction());
        assertEquals("package:" + first.component.getPackageName(), info.getDataString());
        assertFalse(menu.isOpen());

        shadowOf(app).checkActivities(true);
        longPress(a);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(menu.isOpen());
        shadowOf(app).checkActivities(false);
    }

    @Test
    public void uninstallOpensTheSystemDialogForTheSelectedTile() {
        apps(3);
        LumenActivity a = launch(null).get();
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        longPress(a);
        Menu.Page page = Robo.call(a.menu(), "top");
        assertEquals("Uninstall", page.rows.get(3).label);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        shadowOf(app).checkActivities(true);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        shadowOf(app).checkActivities(false);
        assertTrue(a.menu().isOpen());
        assertEquals("Can't start uninstall for app1", org.robolectric.shadows.ShadowToast.getTextOfLatestToast());

        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        Intent delete = started();
        assertEquals(Intent.ACTION_DELETE, delete.getAction());
        assertEquals("package:org.example.app1", delete.getDataString());
        assertEquals(0, delete.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK);
        assertFalse(a.menu().isOpen());
        a.onPause();
        uninstall(a, "org.example.app1");
        assertNull(started());
    }

    @Test
    public void systemAppsKeepAppInfoWithoutUninstall() {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (int flag : new int[]{ApplicationInfo.FLAG_SYSTEM, ApplicationInfo.FLAG_UPDATED_SYSTEM_APP}) {
            ResolveInfo info = AppsTest.leanback("org.example.system" + flag, "Built in");
            info.activityInfo.applicationInfo.flags |= flag;
            shadowOf(app.getPackageManager()).addResolveInfoForIntent(query, info);
        }
        LumenActivity a = launch(null).get();
        for (int i = 0; i < 2; i++) {
            longPress(a);
            Menu.Page page = Robo.call(a.menu(), "top");
            assertEquals(3, page.rows.size());
            assertEquals("App info", page.rows.get(2).label);
            key(a, KeyEvent.KEYCODE_BACK);
            key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        }
    }

    private Uri openAppInfo(ActivityController<LumenActivity> controller) {
        LumenActivity a = controller.get();
        longPress(a);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        Intent info = started();
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, info.getAction());
        controller.pause().stop();
        return info.getData();
    }

    @Test
    public void onlyRemovingTheInspectedAppReturnsHomeAndKeepsGridFocus() {
        apps(9);
        ActivityController<LumenActivity> controller = launch(null);
        LumenActivity a = controller.get();
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        Uri inspected = openAppInfo(controller);
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED, Uri.parse("package:org.example.other")));
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED, inspected).putExtra(Intent.EXTRA_REPLACING, true));
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REPLACED, inspected));
        Robo.idle(100);
        assertNull(started());

        uninstall(a, inspected.getSchemeSpecificPart());
        Intent home = started();
        assertEquals(LumenActivity.class.getName(), home.getComponent().getClassName());
        int flags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP;
        assertEquals(flags, home.getFlags() & flags);
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED, inspected));
        Robo.idle(100);
        assertNull(started());
        controller.start().newIntent(home).resume();
        assertEquals(5, (int) Robo.get(a, "index"));
        a.onNewIntent(new Intent(Intent.ACTION_MAIN));
        assertEquals(0, (int) Robo.get(a, "index"));
    }

    @Test
    public void leavingAppInfoOrWaitingTooLongCancelsTheReturnHome() {
        apps(3);
        ActivityController<LumenActivity> controller = launch(null);
        Uri inspected = openAppInfo(controller);
        controller.start().resume().pause().stop();
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED, inspected));
        Robo.idle(100);
        assertNull(started());

        controller.start().resume();
        inspected = openAppInfo(controller);
        ShadowSystemClock.advanceBy(java.time.Duration.ofMinutes(6));
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED, inspected));
        Robo.idle(100);
        assertNull(started());
    }

    @Test
    public void aHeldOkOpensTheTileMenuWithoutRepeats() {
        apps(3);
        LumenActivity a = launch(null).get();
        Menu menu = Robo.get(a, "menu");
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        Robo.idle(600);
        assertTrue(menu.isOpen());
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        Robo.idle(60);
        assertTrue(menu.isOpen());
        assertNull(started());

        key(a, KeyEvent.KEYCODE_BACK);
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        a.onPause();
        Robo.idle(600);
        assertFalse(menu.isOpen());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void theTileMenuRisesOutOfItsTile() {
        apps(13);
        LumenActivity a = launch(null).get();
        Menu menu = Robo.get(a, "menu");
        View content = Robo.get(a, "content");
        ArrayList<Tile> tiles = Robo.get(a, "tiles");
        int width = Robo.get(a, "width");
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        longPress(a);
        Robo.idle(400);
        Tile middle = tiles.get(2);
        assertEquals(middle.getX() + middle.imgW / 2f, (menu.getLeft() + menu.getRight()) / 2f, 1f);
        assertEquals(menu.getWidth() / 2f, menu.getPivotX(), 1f);
        assertEquals(menu.getHeight(), menu.getPivotY(), 0.5f);
        assertTrue(menu.getBottom() < middle.getY());
        assertTrue(menu.getBottom() > middle.getY() - middle.imgH);
        assertEquals(1f, menu.getScaleX(), 0f);

        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_DPAD_LEFT);
        key(a, KeyEvent.KEYCODE_DPAD_LEFT);
        longPress(a);
        Robo.idle(400);
        Tile first = tiles.get(0);
        assertTrue(menu.getLeft() > 0);
        assertTrue(menu.getLeft() > first.getX() + first.imgW / 2f - menu.getWidth() / 2f);
        assertEquals(first.getX() + first.imgW / 2f, menu.getLeft() + menu.getPivotX(), 1f);

        key(a, KeyEvent.KEYCODE_BACK);
        for (int i = 0; i < 4; i++) key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        Robo.idle(600);
        longPress(a);
        Robo.idle(400);
        Tile last = tiles.get(9);
        assertTrue(content.getTranslationY() < 0);
        assertTrue(menu.getRight() < width);
        assertTrue(menu.getRight() < last.getX() + last.imgW / 2f + menu.getWidth() / 2f);
        assertTrue(menu.getTop() > 0);
        assertTrue(menu.getBottom() < last.getY() + content.getTranslationY());

        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        Robo.idle(400);
        assertTrue(menu.isOpen());
        assertEquals(width - (int) Robo.get(a, "side"), menu.getRight());
        assertTrue(menu.getTop() < first.getY() / 2);
        assertEquals(0f, menu.getPivotY(), 0f);
        assertEquals(1f, menu.getScaleX(), 0f);
    }

    @Test
    @Config(qualifiers = "fr-w960dp-h540dp-land-mdpi")
    public void aWideFrenchTileMenuStaysInsideTheDock() {
        AppsTest.install("org.example.a", "org.example.b", "org.example.c", "org.example.d",
                "org.example.WatchTheWorldChampionshipsAndHighlightsOnDemand");
        LumenActivity a = launch(null).get();
        for (int i = 0; i < 4; i++) key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        longPress(a);
        Robo.idle(400);
        Menu menu = a.menu();
        Menu.Page page = Robo.call(menu, "top");
        assertEquals("Forcer l'arrêt", page.rows.get(0).label);
        assertEquals("Désinstaller", page.rows.get(3).label);
        assertTrue(menu.getWidth() > 220);
        assertEquals(960 - 32, menu.getRight());
    }

    private void uninstall(LumenActivity a, String pkg) {
        AppsTest.uninstall(pkg);
        app.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED, android.net.Uri.parse("package:" + pkg)));
        Robo.idle(600);
        waitForApps(a);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void uninstallingAnAppKeepsTheFocusInPlace() {
        apps(8);
        LumenActivity a = launch(null).get();
        ArrayList<Tile> tiles = Robo.get(a, "tiles");
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        String next = tiles.get(3).app.key();
        uninstall(a, tiles.get(2).app.component.getPackageName());
        assertEquals(7, tiles.size());
        assertEquals(2, (int) Robo.get(a, "index"));
        assertEquals(next, tiles.get(2).app.key());

        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals(6, (int) Robo.get(a, "index"));
        uninstall(a, tiles.get(6).app.component.getPackageName());
        assertEquals(5, (int) Robo.get(a, "index"));

        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        assertEquals(0, (int) Robo.get(a, "zone"));
        String focused = tiles.get(2).app.key();
        uninstall(a, tiles.get(0).app.component.getPackageName());
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals(1, (int) Robo.get(a, "index"));
        assertEquals(focused, tiles.get(1).app.key());
    }

    @Test
    public void noAppsStillNavigates() {
        LumenActivity a = launch(null).get();
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_BACK);
        key(a, KeyEvent.KEYCODE_MENU);
        longPress(a);
        Robo.call(a, "startMoving");
        Robo.set(a, "zone", 1);
        Robo.call(a, "activate");
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT);
        key(a, KeyEvent.KEYCODE_BACK);
    }

    @Test
    public void inputsIntentAndLifecycle() {
        apps(2);
        prefs.edit().putString("focus", "org.example.app2/.Main").commit();
        ActivityController<LumenActivity> c = launch(new Intent(LumenActivity.ACTION_INPUTS));
        LumenActivity a = c.get();
        assertTrue(((Menu) Robo.get(a, "menu")).isOpen());
        c.pause().resume();
        longPress(a);
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        longPress(a);
        c.pause().stop().start().resume();
        Robo.call(a, "openInputs");
        c.pause().stop().destroy();
    }

    @Test
    public void settingsChangeTheHomeScreen() {
        apps(2);
        LumenActivity a = launch(null).get();
        for (int backdrop = 0; backdrop < 3; backdrop++) {
            prefs.edit().putString(Prefs.THEME, backdrop == 1 ? "fireworks" : "space").putInt(Prefs.STILL, backdrop / 2).putInt(Prefs.CLOCK, backdrop).putInt(Prefs.GREETING, backdrop % 2)
                    .putInt(Prefs.LOGO, backdrop % 2).putInt(Prefs.TURN, backdrop % 2).putInt(Prefs.PACE, backdrop).commit();
            a.applySettings();
        }
        Calendar c = Calendar.getInstance();
        for (int hour : new int[] {3, 9, 15, 21}) {
            c.set(Calendar.HOUR_OF_DAY, hour);
            long at = c.getTimeInMillis();
            Wall.clock = () -> at;
            Robo.call(a, "updateClock");
        }
    }

    @Test
    public void theIntroPlaysOncePerBoot() {
        prefs.edit().putInt(Prefs.INTRO, 0).commit();
        Settings.Global.putInt(app.getContentResolver(), Settings.Global.BOOT_COUNT, 7);
        apps(2);
        launch(null);
        assertEquals(7L, prefs.getLong(Prefs.INTRO_BOOT, -1));
        launch(null);
        Settings.Global.putString(app.getContentResolver(), Settings.Global.BOOT_COUNT, null);
        launch(null);
        assertTrue(prefs.getLong(Prefs.INTRO_BOOT, -1) != 7L);
    }

    @Test
    public void theNetworkPillNamesTheConnection() {
        apps(1);
        LumenActivity a = launch(null).get();
        NetworkCapabilities nc = ShadowNetworkCapabilities.newInstance();
        shadowOf(nc).addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET);
        Robo.call(a, "showNetwork", nc);
        Robo.call(a, "showNetwork", (Object) null);
        NetworkCapabilities cell = ShadowNetworkCapabilities.newInstance();
        shadowOf(cell).addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR);
        Robo.call(a, "showNetwork", cell);
        NetworkCapabilities wifi = ShadowNetworkCapabilities.newInstance();
        shadowOf(wifi).addTransportType(NetworkCapabilities.TRANSPORT_WIFI);
        WifiManager wm = app.getSystemService(WifiManager.class);
        for (String ssid : new String[] {"\"Home\"", WifiManager.UNKNOWN_SSID, "<unknown ssid>", "", "A network name far too long to show"}) {
            WifiInfo info = org.robolectric.shadows.ShadowWifiInfo.newInstance();
            shadowOf(info).setSSID(ssid);
            shadowOf(wm).setConnectionInfo(info);
            shadowOf(wifi).setTransportInfo(info);
            Robo.call(a, "showNetwork", wifi);
        }
        shadowOf(wm).setConnectionInfo(null);
        NetworkCapabilities bare = ShadowNetworkCapabilities.newInstance();
        shadowOf(bare).addTransportType(NetworkCapabilities.TRANSPORT_WIFI);
        Robo.call(a, "showNetwork", bare);
        ConnectivityManager cm = app.getSystemService(ConnectivityManager.class);
        for (ConnectivityManager.NetworkCallback cb : shadowOf(cm).getNetworkCallbacks()) {
            cb.onCapabilitiesChanged(null, nc);
            cb.onLost(null);
        }
    }
}
