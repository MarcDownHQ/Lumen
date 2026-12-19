package com.arzaroth.lumen;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public final class LumenKeys extends AccessibilityService {
    private static final String TV_SETTINGS = "com.android.tv.settings";
    private static final int SETTINGS_EVENTS = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
    private static LumenKeys instance;
    private static boolean homeInFront;

    private final Handler stopTimeout = new Handler(Looper.getMainLooper());
    private String stopPackage;

    static final String SMARTTUBE = "org.smarttube.stable";

    static void setHomeInFront(boolean front) {
        homeInFront = front;
        if (instance == null) return;
        if (front) instance.cancelForceStop();
        instance.filterKeys(front && instance.enabled());
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
        filterKeys(homeInFront && enabled());
        Relaunch.home(this, true);
    }

    private boolean enabled() {
        return getSharedPreferences("lumen", MODE_PRIVATE).getInt(Prefs.KEYS, 0) == 0;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        cancelForceStop();
        instance = null;
        return super.onUnbind(intent);
    }

    // Any key filter stops held keys from repeating (volume moves one step per press), so filter only on Home.
    private void filterKeys(boolean on) {
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) return;
        boolean now = (info.flags & AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) != 0;
        if (now == on) return;
        if (on) info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        else info.flags &= ~AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        setServiceInfo(info);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        String app;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_TV_INPUT:
                app = null;
                break;
            case KeyEvent.KEYCODE_BUTTON_3:
                boolean smart = getSharedPreferences("lumen", MODE_PRIVATE).getInt(Prefs.YOUTUBE, 0) == 1;
                app = smart ? SMARTTUBE : "com.google.android.youtube.tv";
                break;
            case KeyEvent.KEYCODE_BUTTON_4:
                app = "com.netflix.ninja";
                break;
            case KeyEvent.KEYCODE_BUTTON_6:
                app = "com.disney.disneyplus";
                break;
            default:
                return false;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            if (app == null) {
                start(new Intent(this, LumenActivity.class).setAction(LumenActivity.ACTION_INPUTS));
            } else {
                Intent launch = getPackageManager().getLeanbackLaunchIntentForPackage(app);
                start(launch != null ? launch : new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + app)));
                if (launch != null) Habits.record(getSharedPreferences("lumen", MODE_PRIVATE), app);
            }
        }
        return true;
    }

    private void start(Intent i) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException ignored) {
        }
    }

    static void requestForceStop(String pkg) {
        if (instance == null) return;
        AccessibilityServiceInfo info = instance.getServiceInfo();
        if (info == null) return;
        instance.stopPackage = pkg;
        instance.stopTimeout.removeCallbacksAndMessages(null);
        instance.stopTimeout.postDelayed(instance::cancelForceStop, 5000);
        info.eventTypes |= SETTINGS_EVENTS;
        instance.setServiceInfo(info);
    }

    private void cancelForceStop() {
        if (stopPackage == null) return;
        stopPackage = null;
        stopTimeout.removeCallbacksAndMessages(null);
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.eventTypes &= ~SETTINGS_EVENTS;
            setServiceInfo(info);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (stopPackage == null || (event.getEventType() & SETTINGS_EVENTS) == 0
                || !TV_SETTINGS.equals(event.getPackageName())) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getWindowId() != event.getWindowId()
                || !TV_SETTINGS.equals(root.getPackageName()) || visibleText(root, stopPackage) == null) return;
        AccessibilityNodeInfo row = visibleText(root, getString(R.string.force_close));
        while (row != null && row.isVisibleToUser() && row.isEnabled()) {
            if (row.isClickable()) {
                cancelForceStop();
                row.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return;
            }
            row = row.getParent();
        }
    }

    private static AccessibilityNodeInfo visibleText(AccessibilityNodeInfo root, String text) {
        for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText(text)) {
            if (node.isVisibleToUser() && TextUtils.equals(text, node.getText())) return node;
        }
        return null;
    }

    @Override
    public void onInterrupt() {
        cancelForceStop();
    }
}
