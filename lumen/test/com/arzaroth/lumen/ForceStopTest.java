package com.arzaroth.lumen;

import static android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
import static android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w960dp-h540dp-land-mdpi")
public class ForceStopTest {
    private static final String SETTINGS = "com.android.tv.settings";
    private static final String TARGET = "org.example.app1";
    private final AccessibilityServiceInfo info = new AccessibilityServiceInfo();
    private final AccessibilityNodeInfo root = mock(AccessibilityNodeInfo.class);
    private final AccessibilityNodeInfo row = mock(AccessibilityNodeInfo.class);
    private final AccessibilityEvent event = AccessibilityEvent.obtain(TYPE_WINDOW_CONTENT_CHANGED);
    private LumenKeys keys;
    private LumenActivity home;

    @Before
    public void connect() {
        keys = spy(Robolectric.setupService(LumenKeys.class));
        doReturn(info).when(keys).getServiceInfo();
        doReturn(root).when(keys).getRootInActiveWindow();
        keys.onServiceConnected();
        ActivityTest.apps(2);
        home = ActivityTest.launch(null).get();
        ActivityTest.key(home, KeyEvent.KEYCODE_DPAD_RIGHT);
        event.setPackageName(SETTINGS);
        when(root.getPackageName()).thenReturn(SETTINGS);
        when(root.getWindowId()).thenReturn(event.getWindowId());
        text(TARGET);
        when(row.isClickable()).thenReturn(true);
        when(row.isEnabled()).thenReturn(true);
        when(row.isVisibleToUser()).thenReturn(true);
        when(row.performAction(ACTION_CLICK)).thenReturn(true);
    }

    private AccessibilityNodeInfo text(String label) {
        AccessibilityNodeInfo node = mock(AccessibilityNodeInfo.class);
        when(node.getText()).thenReturn(label);
        when(node.isVisibleToUser()).thenReturn(true);
        when(node.isEnabled()).thenReturn(true);
        when(root.findAccessibilityNodeInfosByText(label)).thenReturn(List.of(node));
        return node;
    }

    @After
    public void disconnect() {
        keys.onUnbind(new Intent());
    }

    private void forceStop() {
        ActivityTest.longPress(home);
        ActivityTest.key(home, KeyEvent.KEYCODE_DPAD_CENTER);
        Intent intent = shadowOf(home.getApplication()).getNextStartedActivity();
        assertTrue((info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED) != 0);
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.getAction());
        assertEquals("package:" + TARGET, intent.getDataString());
        LumenKeys.setHomeInFront(false);
    }

    @Test
    public void onlyOpensTheSelectedAppsConfirmationOnce() {
        forceStop();
        keys.onAccessibilityEvent(event);
        AccessibilityNodeInfo label = text("Force stop");
        when(label.getParent()).thenReturn(row);
        event.setPackageName("other");
        keys.onAccessibilityEvent(event);
        verify(row, never()).performAction(ACTION_CLICK);
        event.setPackageName(SETTINGS);
        AccessibilityNodeInfo pkg = text(TARGET);
        when(pkg.getText()).thenReturn(TARGET + "2");
        keys.onAccessibilityEvent(event);
        verify(row, never()).performAction(ACTION_CLICK);
        when(pkg.getText()).thenReturn(TARGET);
        keys.onAccessibilityEvent(event);
        keys.onAccessibilityEvent(event);
        verify(row).performAction(ACTION_CLICK);
        assertEquals(0, info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED);
    }

    @Test
    @Config(qualifiers = "fr-w960dp-h540dp-land-mdpi")
    public void frenchSettingsUseTheFrenchAction() {
        forceStop();
        AccessibilityNodeInfo label = text("Forcer l'arrêt");
        when(label.getParent()).thenReturn(row);
        keys.onAccessibilityEvent(event);
        verify(row).performAction(ACTION_CLICK);
    }

    @Test
    public void disabledRowsAndLateEventsAreIgnored() {
        forceStop();
        AccessibilityNodeInfo label = text("Force stop");
        when(label.getParent()).thenReturn(row);
        when(row.isEnabled()).thenReturn(false);
        keys.onAccessibilityEvent(event);
        when(row.isEnabled()).thenReturn(true);
        Robo.idle(6000);
        keys.onAccessibilityEvent(event);
        assertEquals(0, info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED);
        verify(row, never()).performAction(ACTION_CLICK);
    }

    @Test
    public void ordinaryAppInfoAndFailedLaunchesNeverRequestTheShortcut() {
        ActivityTest.longPress(home);
        ActivityTest.key(home, KeyEvent.KEYCODE_DPAD_DOWN);
        ActivityTest.key(home, KeyEvent.KEYCODE_DPAD_DOWN);
        ActivityTest.key(home, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(0, info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED);
        shadowOf(home.getApplication()).checkActivities(true);
        ActivityTest.longPress(home);
        ActivityTest.key(home, KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(home.menu().isOpen());
        assertEquals("Can't open App info", org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
        assertEquals(0, info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED);
    }

    @Test
    public void otherWindowsAreIgnoredAndInterruptCancelsTheRequest() {
        forceStop();
        AccessibilityNodeInfo label = text("Force stop");
        when(label.getParent()).thenReturn(row);
        when(root.getPackageName()).thenReturn("other");
        keys.onAccessibilityEvent(event);
        when(root.getPackageName()).thenReturn(SETTINGS);
        when(root.getWindowId()).thenReturn(event.getWindowId() + 1);
        keys.onAccessibilityEvent(event);
        keys.onInterrupt();
        when(root.getWindowId()).thenReturn(event.getWindowId());
        keys.onAccessibilityEvent(event);
        verify(row, never()).performAction(ACTION_CLICK);
        assertEquals(0, info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED);
    }

    @Test
    public void returningHomeCancelsTheShortcut() {
        forceStop();
        LumenKeys.setHomeInFront(true);
        keys.onAccessibilityEvent(event);
        verify(keys, never()).getRootInActiveWindow();
        assertEquals(0, info.eventTypes & TYPE_WINDOW_CONTENT_CHANGED);
    }
}
