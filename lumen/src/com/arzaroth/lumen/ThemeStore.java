package com.arzaroth.lumen;

import static com.arzaroth.lumen.ThemeFiles.MANIFEST;
import static com.arzaroth.lumen.ThemeFiles.require;

import android.content.Context;

import org.json.JSONException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class ThemeStore {
    static final class Duplicate extends IOException {}

    private final File root;

    ThemeStore(Context context) {
        root = new File(context.getFilesDir(), "themes");
    }

    private static Pack.Files folder(File dir) {
        return name -> new FileInputStream(new File(dir, name));
    }

    List<Theme> installed() {
        List<Theme> themes = new ArrayList<>();
        File[] entries = root.listFiles();
        if (entries == null) return themes;
        Arrays.sort(entries);
        for (File dir : entries) {
            if (dir.isHidden()) continue;
            try {
                Pack.Files files = folder(dir);
                Pack pack = Pack.parse(ThemeFiles.json(files.open(MANIFEST)), files);
                require(dir.getName().equals(pack.id));
                for (String image : ThemeFiles.images(pack)) require(new File(dir, image).length() > 0);
                themes.add(new PackTheme(pack));
            } catch (IOException | JSONException | RuntimeException e) {
                android.util.Log.w("Lumen", "Skipping invalid theme " + dir.getName());
            }
        }
        return themes;
    }

    String install(Pack.Files source, String expected) throws IOException, JSONException {
        String json = ThemeFiles.json(source.open(MANIFEST));
        Pack pack = Pack.parse(json, source);
        java.util.Set<String> images = ThemeFiles.images(pack);
        require(expected == null || expected.equals(pack.id));
        if (Themes.contains(pack.id)) throw new Duplicate();
        Files.createDirectories(root.toPath());
        File dir = new File(root, pack.id);
        File temp = new File(root, ".install");
        clear(temp);
        require(temp.mkdir());
        try {
            Files.write(new File(temp, MANIFEST).toPath(), json.getBytes(StandardCharsets.UTF_8));
            for (String name : images) {
                try (FileOutputStream out = new FileOutputStream(new File(temp, name))) {
                    ThemeFiles.copy(source.open(name), out, 8 * 1024 * 1024);
                }
                ThemeFiles.bitmap(folder(temp), name, 2500000).recycle();
            }
            if (dir.exists()) clear(dir);
            require(temp.renameTo(dir));
        } finally {
            clear(temp);
        }
        Themes.refresh(this);
        return pack.id;
    }

    void remove(String id) throws IOException {
        require(Themes.removable(id));
        File dir = new File(root, id);
        File trash = new File(root, ".removed");
        clear(trash);
        require(dir.renameTo(trash));
        Themes.refresh(this);
        clear(trash);
    }

    private static void clear(File dir) throws IOException {
        File[] files = dir.listFiles();
        if (files != null) for (File file : files) Files.delete(file.toPath());
        Files.deleteIfExists(dir.toPath());
    }
}
