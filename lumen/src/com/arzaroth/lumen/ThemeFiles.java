package com.arzaroth.lumen;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.JsonReader;
import android.util.JsonToken;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

final class ThemeFiles {
    static final String MANIFEST = "theme.json";

    private ThemeFiles() {
    }

    static void require(boolean valid) throws IOException {
        if (!valid) throw new IOException("Invalid theme data");
    }

    static void copy(InputStream source, OutputStream out, int limit) throws IOException {
        try (InputStream in = source) {
            require(in != null);
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1; ) {
                limit -= n;
                require(limit >= 0);
                out.write(buffer, 0, n);
            }
        }
    }

    static String json(InputStream source) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        copy(source, out, 65536);
        String text = out.toString(StandardCharsets.UTF_8.name());
        try (JsonReader reader = new JsonReader(new StringReader(text))) {
            int depth = 0;
            while (reader.peek() != JsonToken.END_DOCUMENT) {
                switch (reader.peek()) {
                    case BEGIN_ARRAY: reader.beginArray(); depth++; break;
                    case BEGIN_OBJECT: reader.beginObject(); depth++; break;
                    case END_ARRAY: reader.endArray(); depth--; break;
                    case END_OBJECT: reader.endObject(); depth--; break;
                    case NAME: reader.nextName(); break;
                    default: reader.skipValue();
                }
                require(depth <= 10);
            }
        }
        return text;
    }

    static void checkId(String id) throws IOException {
        require(id.matches("[a-z0-9][a-z0-9_-]{0,47}"));
    }

    static String label(String name) throws IOException {
        require(!name.trim().isEmpty() && name.length() <= 36 && !name.matches("(?s).*[\\p{Cc}\\p{Cf}].*"));
        return name;
    }

    static Set<String> images(Pack pack) throws IOException, JSONException {
        checkId(pack.id);
        label(pack.name);
        for (String name : pack.names.values()) label(name);
        for (float v : new float[]{pack.from[0], pack.from[1], pack.to[0], pack.to[1]}) {
            require(v >= 0 && v <= 1 && (v == 0 || v >= 0.01f) && (v == 1 || v <= 0.99f));
        }
        Set<String> files = new LinkedHashSet<>();
        files.add(pack.image);
        require(pack.layers.size() <= 8);
        Set<String> seen = new LinkedHashSet<>();
        for (Pack.Layer layer : pack.layers) {
            JSONObject spec = layer.spec;
            require(layer.type.matches("portrait|glow|stars|sparks|cloth|snow"));
            require(seen.add(layer.type) || layer.type.equals("cloth"));
            if (layer.type.equals("portrait")) files.add(spec.getString("background"));
            for (java.util.Iterator<String> it = spec.keys(); it.hasNext(); ) {
                String key = it.next();
                if (key.equals("type") || key.equals("background")) continue;
                if (key.equals("colors")) {
                    require(spec.getJSONArray(key).length() <= 32);
                    continue;
                }
                JSONArray pair = spec.optJSONArray(key);
                if (pair != null) {
                    require(pair.length() == 2);
                    for (int i = 0; i < 2; i++) checkNumber(key, pair.getDouble(i));
                } else {
                    checkNumber(key, spec.getDouble(key));
                }
            }
        }
        for (String file : files) require(file.matches("(?i)[a-z0-9][a-z0-9_.-]{0,95}\\.(jpg|jpeg|png|webp)"));
        return files;
    }

    private static void checkNumber(String key, double value) throws IOException {
        switch (key) {
            case "angle": require(Math.abs(value) <= 360); break;
            case "rate": case "count": require(value >= 0 && value <= 400); break;
            case "life": case "period": case "size": require(value >= 0.01 && value <= 120); break;
            case "gravity": require(Math.abs(value) <= 2); break;
            case "radius": require(value > 0 && value <= 0.25); break;
            default: require(value >= 0 && value <= 1);
        }
    }

    static Bitmap bitmap(Pack.Files files, String name, int maxPixels) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = files.open(name)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0 && bounds.outWidth <= 4096 && bounds.outHeight <= 4096
                && bounds.outWidth * bounds.outHeight <= maxPixels);
        try (InputStream in = files.open(name)) {
            Bitmap image = BitmapFactory.decodeStream(in);
            require(image != null);
            return image;
        }
    }
}
