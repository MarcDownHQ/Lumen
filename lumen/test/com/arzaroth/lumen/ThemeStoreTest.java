package com.arzaroth.lumen;

import static org.junit.Assert.*;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ThemeStoreTest {
    private static Pack.Files pack(String id) {
        return name -> name.equals("theme.json")
                ? new ByteArrayInputStream(("{\"id\":\"" + id + "\",\"image\":\"night.jpg\"}").getBytes())
                : Robo.context().getAssets().open("themes/volcano/" + name);
    }

    @Test
    public void installsOnceAndReloadsOnlyCompletePacks() throws Exception {
        Themes.load(Robo.context());
        ThemeStore store = new ThemeStore(Robo.context());
        assertThrows(ThemeStore.Duplicate.class, () -> store.install(pack("space"), null));
        assertThrows(IOException.class, () -> store.remove("space"));
        assertThrows(IOException.class, () -> store.install(pack("other"), "mine"));
        assertThrows(IOException.class, () -> store.install(name -> name.equals("theme.json")
                ? pack("mine").open(name) : new ByteArrayInputStream(new byte[8]), null));
        assertFalse(Themes.contains("mine"));
        assertEquals("mine", store.install(pack("mine"), null));
        assertThrows(ThemeStore.Duplicate.class, () -> store.install(pack("mine"), null));
        Themes.refresh(new ThemeStore(Robo.context()));
        assertTrue(Themes.removable("mine"));
        assertEquals("mine", Themes.byId("mine").id());
        File root = new File(Robo.context().getFilesDir(), "themes");
        assertTrue(new File(root, "mine/night.jpg").delete());
        Themes.refresh(store);
        assertEquals("space", Themes.byId("mine").id());
        assertTrue(new File(root, ".install").mkdir());
        assertEquals("mine", store.install(pack("mine"), "mine"));
        store.remove("mine");
        assertFalse(Themes.contains("mine"));
        assertFalse(new File(root, "mine").exists());
    }
}
