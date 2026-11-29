package com.yanza.pocketduel.monsterhunter;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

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
 * Reads original DoJa resources as data only. DoJa bytecode is never loaded or
 * executed. The idata.dat GIF stream is decoded into native Android Bitmaps.
 */
public final class MonsterHunterAssetCatalog {
    private static final String JAR_ASSET = "monsterhunter/mhi_9.jar";
    private static final String SP_ASSET = "monsterhunter/mhi_9.sp";
    private static final int ORIGINAL_IMAGE_COUNT = 54;

    private final AssetManager assets;
    private final Map<String, byte[]> files = new HashMap<String, byte[]>();
    private final List<String> names = new ArrayList<String>();
    private Bitmap[] images = new Bitmap[0];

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

        byte[] imageData = files.get("idata.dat");
        if (imageData == null) throw new IOException("Original idata.dat is missing");
        decodeOriginalImages(imageData);
    }

    private void decodeOriginalImages(byte[] data) throws IOException {
        int expected = data.length > 0 ? data[0] & 255 : 0;
        if (expected != ORIGINAL_IMAGE_COUNT) {
            throw new IOException("Unexpected original image count: " + expected);
        }
        Bitmap[] decoded = new Bitmap[expected];
        int cursor = 0;
        int found = 0;
        while (found < expected) {
            int start = findGif(data, cursor);
            if (start < 0) break;
            int end = findGifEnd(data, start);
            if (end <= start) throw new IOException("Invalid GIF record " + found);
            Bitmap bitmap = BitmapFactory.decodeByteArray(data, start, end - start);
            if (bitmap == null) throw new IOException("Cannot decode original GIF " + found);
            decoded[found] = bitmap;
            found++;
            cursor = end;
        }
        if (found != expected) {
            throw new IOException("Decoded " + found + " of " + expected + " original images");
        }
        images = decoded;
    }

    private static int findGif(byte[] data, int from) {
        for (int i = Math.max(0, from); i + 5 < data.length; i++) {
            if (data[i] == 'G' && data[i + 1] == 'I' && data[i + 2] == 'F'
                    && data[i + 3] == '8' && (data[i + 4] == '7' || data[i + 4] == '9')
                    && data[i + 5] == 'a') return i;
        }
        return -1;
    }

    /** Returns the byte immediately after a complete GIF data stream. */
    private static int findGifEnd(byte[] data, int start) {
        int p = start + 6;
        if (p + 7 > data.length) return -1;
        int screenFlags = data[p + 4] & 255;
        p += 7;
        if ((screenFlags & 0x80) != 0) {
            p += 3 * (1 << ((screenFlags & 7) + 1));
        }
        while (p < data.length) {
            int marker = data[p++] & 255;
            if (marker == 0x3b) return p;
            if (marker == 0x21) {
                if (p >= data.length) return -1;
                p++; // Extension label.
                p = skipSubBlocks(data, p);
                if (p < 0) return -1;
            } else if (marker == 0x2c) {
                if (p + 9 > data.length) return -1;
                int imageFlags = data[p + 8] & 255;
                p += 9;
                if ((imageFlags & 0x80) != 0) {
                    p += 3 * (1 << ((imageFlags & 7) + 1));
                }
                if (p >= data.length) return -1;
                p++; // LZW minimum code size.
                p = skipSubBlocks(data, p);
                if (p < 0) return -1;
            } else {
                return -1;
            }
        }
        return -1;
    }

    private static int skipSubBlocks(byte[] data, int p) {
        while (p < data.length) {
            int length = data[p++] & 255;
            if (length == 0) return p;
            if (p + length > data.length) return -1;
            p += length;
        }
        return -1;
    }

    /**
     * Some original resources are a sequence of independent ZIP streams rather
     * than one ZIP file. In particular, syokibugu has a three-byte prefix and
     * four concatenated archives (MBAC, two texture BMPs, and MTRA).
     */
    private void unpackEmbedded(String bundleName, byte[] data) throws IOException {
        int searchFrom = 0;
        int offset;
        while ((offset = findZipHeader(data, searchFrom)) >= 0) {
            ZipInputStream nested = new ZipInputStream(
                    new ByteArrayInputStream(data, offset, data.length - offset));
            boolean foundEntry = false;
            try {
                ZipEntry entry = nested.getNextEntry();
                if (entry != null) {
                    foundEntry = true;
                    if (!entry.isDirectory()) {
                        String qualified = bundleName + "/" + entry.getName();
                        put(qualified, readAll(nested));
                    }
                    nested.closeEntry();
                }
            } finally {
                nested.close();
            }
            // Advance past this local header. The next independent archive
            // begins after the current archive's central directory.
            searchFrom = offset + 4;
            if (!foundEntry) {
                if (searchFrom >= data.length) break;
            }
        }
    }

    private static int findZipHeader(byte[] data, int from) {
        for (int i = Math.max(0, from); i + 3 < data.length; i++) {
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

    public Bitmap getImage(int index) {
        if (index < 0 || index >= images.length) return null;
        return images[index];
    }

    public int getImageCount() {
        return images.length;
    }

    public int size() {
        return files.size();
    }

    public List<String> getNames() {
        return new ArrayList<String>(names);
    }
}
