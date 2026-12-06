package com.arzaroth.lumen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BootTest {
    private static final Intent HOME = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    private Application app;

    @Before
    public void setUp() {
        app = (Application) Robo.context();
    }

    private void homeIs(String pkg) {
        shadowOf(app.getPackageManager()).removeResolveInfosForIntent(HOME, app.getPackageName());
        ResolveInfo r = new ResolveInfo();
        r.activityInfo = new ActivityInfo();
        r.activityInfo.packageName = pkg;
        r.activityInfo.name = pkg + ".Home";
        shadowOf(app.getPackageManager()).addResolveInfoForIntent(HOME, r);
    }

    private void boot() {
        new Boot().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED));
    }

    @Test
    public void lumenComesUpOnceTheTvHasBooted() {
        homeIs(app.getPackageName());
        new Boot().onReceive(app, new Intent(Intent.ACTION_MY_PACKAGE_REPLACED));
        assertNull(shadowOf(app).getNextStartedActivity());
        boot();
        Intent home = shadowOf(app).getNextStartedActivity();
        assertEquals(LumenActivity.class.getName(), home.getComponent().getClassName());
        assertTrue((home.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) != 0);
    }

    @Test
    public void anotherHomeKeepsTheBoot() {
        homeIs("com.example.launcher");
        boot();
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test
    public void aRefusedStartIsNoCrash() {
        homeIs(app.getPackageName());
        new Boot().onReceive(new ContextWrapper(app) {
            @Override
            public void startActivity(Intent intent) {
                throw new SecurityException("background activity start");
            }
        }, new Intent(Intent.ACTION_BOOT_COMPLETED));
    }
}
