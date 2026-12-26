package com.arzaroth.lumen;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.content.ContentResolver;
import android.net.Uri;
import android.provider.DocumentsContract;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.fakes.BaseCursor;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ThemeSourcesTest {
    static ThemeSources catalogFiles(String index) {
        return new ThemeSources(url -> {
            assertTrue(url.toString().startsWith(ThemeSources.CATALOG));
            String path = url.toString().substring(ThemeSources.CATALOG.length());
            if (index != null && path.equals("index.json")) return new ByteArrayInputStream(index.getBytes());
            return new FileInputStream(new File("../catalog", path));
        });
    }

    @Test
    public void installsTheRealCatalogPackAndSkipsItNextTime() throws Exception {
        Themes.load(Robo.context());
        ThemeSources sources = catalogFiles(null);
        ThemeStore store = new ThemeStore(Robo.context());
        List<ThemeSources.Entry> entries = sources.catalog(Locale.FRENCH);
        assertTrue(entries.stream().anyMatch(e -> e.name.equals("Aurores boréales")));
        for (ThemeSources.Entry item : entries) {
            assertTrue(sources.preview(item).getWidth() > 0);
            assertEquals(item.id, store.install(sources.remote(item.address()), item.id));
        }
        assertTrue(sources.catalog(Locale.ENGLISH).isEmpty());
        for (ThemeSources.Entry item : entries) store.remove(item.id);
    }

    @Test
    public void opensTheExactUserUrlAndOnlyItsSiblings() throws Exception {
        List<String> requests = new ArrayList<>();
        ThemeSources sources = new ThemeSources(url -> {
            requests.add(url.toString());
            return new ByteArrayInputStream(new byte[0]);
        });
        String address = "https://example.org/a/metadata.json?key=abc";
        Pack.Files files = sources.remote(" " + address + " ");
        files.open("theme.json").close();
        files.open("sky.jpg").close();
        assertEquals(address, requests.get(0));
        assertEquals("https://example.org/a/sky.jpg", requests.get(1));
        for (String bad : new String[]{"file:///a", "http://example.org", "https://a@b", "not a url"}) {
            assertThrows(IOException.class, () -> sources.remote(bad));
        }
    }

    @Test
    public void readsOnlyNamedChildrenOfTheChosenDirectory() throws Exception {
        ContentResolver resolver = Robo.context().getContentResolver();
        Uri tree = DocumentsContract.buildTreeDocumentUri("test", "chosen");
        shadowOf(resolver).setCursor(new BaseCursor() {
            int row;
            @Override public void close() {}
            @Override public boolean moveToNext() { return row++ == 0; }
            @Override public String getString(int column) { return column == 0 ? "sky.jpg" : "opaque"; }
        });
        shadowOf(resolver).registerInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, "opaque"),
                new ByteArrayInputStream(new byte[]{42}));
        Pack.Files files = ThemeSources.local(resolver, tree);
        assertEquals(42, files.open("sky.jpg").read());
        assertThrows(IOException.class, () -> files.open("missing"));
    }
}
