package com.arzaroth.lumen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ThemeFilesTest {
    @Test
    public void acceptsTheSameFormatAsTheBundledPacks() throws Exception {
        for (String id : new String[]{"volcano", "napoleon"}) {
            Pack.Files assets = file -> Robo.context().getAssets().open("themes/" + id + "/" + file);
            Pack pack = Pack.parse(ThemeFiles.json(assets.open("theme.json")), assets);
            assertEquals(id, pack.id);
            assertTrue(ThemeFiles.images(pack).contains(pack.image));
        }
        Pack.Files files = file -> Robo.context().getAssets().open("themes/volcano/night.jpg");
        assertThrows(IOException.class, () -> ThemeFiles.bitmap(files, "image", 1));
        assertTrue(ThemeFiles.bitmap(files, "image", 3000000).getWidth() > 0);
    }

    @Test
    public void rejectsBadPathsAndUnboundedWork() {
        for (String json : new String[]{"{id:'../escape',image:'x.jpg'}", "{id:'x',image:'../x.jpg'}",
                "{id:'x',image:'x.jpg',layers:[{type:'portrait',background:'https://remote/x.jpg'}]}",
                "{id:'x',image:'x.jpg',layers:[{type:'script'}]}",
                "{id:'x',image:'x.jpg',layers:[{type:'sparks',rate:1e30}]}",
                "{id:'x',image:'x.jpg',layers:[{type:'snow',count:999999}]}",
                "{id:'x',image:'x.jpg',layers:[{type:'cloth',radius:[1,1]}]}"}) {
            assertThrows(IOException.class, () -> ThemeFiles.images(Pack.parse(json, null)));
        }
        assertThrows(IOException.class, () -> ThemeFiles.json(new ByteArrayInputStream(new byte[65537])));
        assertThrows(IOException.class, () -> ThemeFiles.json(new ByteArrayInputStream("[[[[[[[[[[[[]]]]]]]]]]]]".getBytes())));
        assertThrows(IOException.class, () -> ThemeFiles.label(" "));
    }
}
