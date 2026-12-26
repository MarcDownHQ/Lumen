package com.arzaroth.lumen;

import static com.arzaroth.lumen.ThemeFiles.require;

import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ThemeSources {
    static final String CATALOG = "https://raw.githubusercontent.com/MarcDownHQ/Lumen/master/catalog/";

    interface Download {
        InputStream open(URL url) throws IOException;
    }

    private final Download download;

    ThemeSources(Download download) {
        this.download = download;
    }

    static InputStream https(URL url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "Lumen");
        if (c.getResponseCode() == HttpURLConnection.HTTP_OK) return c.getInputStream();
        c.disconnect();
        throw new IOException("Cannot download theme");
    }

    Pack.Files remote(String address) throws IOException {
        URI uri;
        try {
            uri = URI.create(address.trim());
        } catch (IllegalArgumentException e) {
            throw new IOException(e);
        }
        require("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null);
        URL manifest = uri.toURL();
        return name -> download.open(ThemeFiles.MANIFEST.equals(name) ? manifest : new URL(manifest, name));
    }

    static Pack.Files local(ContentResolver resolver, Uri tree) throws IOException {
        require(ContentResolver.SCHEME_CONTENT.equals(tree.getScheme()));
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        Map<String, Uri> files = new HashMap<>();
        String[] columns = {Document.COLUMN_DISPLAY_NAME, Document.COLUMN_DOCUMENT_ID};
        try (Cursor cursor = resolver.query(children, columns, null, null, null)) {
            require(cursor != null);
            while (cursor.moveToNext()) {
                require(files.size() < 512);
                files.put(cursor.getString(0), DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(1)));
            }
        }
        return name -> {
            Uri file = files.get(name);
            require(file != null);
            return resolver.openInputStream(file);
        };
    }

    static final class Entry {
        final String id, name;

        Entry(JSONObject item, Locale locale) throws IOException, JSONException {
            id = item.getString("id");
            ThemeFiles.checkId(id);
            JSONObject names = item.optJSONObject("names");
            String fallback = item.getString("name");
            name = ThemeFiles.label(names == null ? fallback : names.optString(locale.getLanguage(), fallback));
        }

        String address() {
            return CATALOG + id + "/" + ThemeFiles.MANIFEST;
        }
    }

    List<Entry> catalog(Locale locale) throws IOException, JSONException {
        JSONArray index = new JSONArray(ThemeFiles.json(download.open(new URL(CATALOG + "index.json"))));
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < index.length(); i++) {
            Entry entry = new Entry(index.getJSONObject(i), locale);
            if (!Themes.contains(entry.id)) entries.add(entry);
        }
        return entries;
    }

    Bitmap preview(Entry entry) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ThemeFiles.copy(remote(entry.address()).open("preview.jpg"), out, 512 * 1024);
        byte[] bytes = out.toByteArray();
        return ThemeFiles.bitmap(name -> new ByteArrayInputStream(bytes), "preview.jpg", 640 * 360);
    }
}
