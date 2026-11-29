package com.yanza.pocketduel.monsterhunter;

import android.content.res.AssetManager;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Reads the original DoJa archive as data only. No DoJa classes are loaded or
 * executed. Embedded ZIP-style bundles are unpacked for the native parsers.
 */
public final class MonsterHunterAssetCatalog {
    private static final String JAR_ASSET = "monsterhunter/mhi_9.jar";
    private static final String SP_ASSET = "monsterhunter/mhi_9.sp";

    private final AssetManager assets;
    private final Map<String, byte[]> files = new HashMap<String, byte[]>();
    private final List<String> names = new ArrayList<String>();

    public MonsterHunterAssetCatalog(AssetManager assets) {
        this.assets = assets;
    }

    public void load() throws IOException {
        files.clear();
        names.clear();
        InputStream input = assets.open(JAR_ASSET);
        ZipInputStream jar = new ZipInputStream(input);
        try {
            ZipEntry entry;
            while ((entry = jar.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                byte[] data = readAll(jar);
                put(entry.getName(), data);
                if (entry.getName().endsWith(".dat") || "syokibugu".equals(entry.getName())) {
                    unpackEmbedded(entry.getName(), data);
                }
                jar.closeEntry();
            }
        } finally {
            jar.close();
        }

        InputStream sp = assets.open(SP_ASSET);
        try {
            byte[] data = readAll(sp);
            unpackEmbedded("mhi_9.sp", data);
        } finally {
            sp.close();
        }
    }

    private void unpackEmbedded(String bundleName, byte[] data) throws IOException {
        int offset = findZipHeader(data);
        if (offset < 0) return;
        ZipInputStream nested = new ZipInputStream(new ByteArrayInputStream(data, offset, data.length - offset));
        try {
            ZipEntry entry;
            while ((entry = nested.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    String qualified = bundleName + "/" + entry.getName();
                    put(qualified, readAll(nested));
                }
                nested.closeEntry();
            }
        } finally {
            nested.close();
        }
    }

    private static int findZipHeader(byte[] data) {
        for (int i = 0; i + 3 < data.length; i++) {
            if (data[i] == 'P' && data[i + 1] == 'K'
                    && data[i + 2] == 3 && data[i + 3] == 4) return i;
        }
        return -1;
    }

    private void put(String name, byte[] data) {
        if (!files.containsKey(name)) names.add(name);
        files.put(name, data);
    }

    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        return output.toByteArray();
    }

    public byte[] get(String name) {
        return files.get(name);
    }

    public int size() {
        return files.size();
    }

    public List<String> getNames() {
        return new ArrayList<String>(names);
    }
}
