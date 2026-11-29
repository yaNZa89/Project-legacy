package com.yanza.pocketduel.monsterhunter;

/**
 * Structural reader for the original battle23.map resource.
 *
 * The file starts with unsigned width/height bytes followed by a fixed 21-byte
 * record for each cell. Record byte meanings are intentionally left raw until
 * the original game call sites are fully mapped.
 */
public final class MonsterHunterMapData {
    private final int width;
    private final int height;
    private final int recordSize;
    private final byte[] records;

    private MonsterHunterMapData(int width, int height, int recordSize, byte[] records) {
        this.width = width;
        this.height = height;
        this.recordSize = recordSize;
        this.records = records;
    }

    public static MonsterHunterMapData parse(byte[] data) {
        if (data == null || data.length < 2) {
            throw new IllegalArgumentException("Map data is missing or truncated");
        }
        int width = data[0] & 255;
        int height = data[1] & 255;
        if (width == 0 || height == 0 || (data.length - 2) % (width * height) != 0) {
            throw new IllegalArgumentException("Unsupported map record layout");
        }
        int recordSize = (data.length - 2) / (width * height);
        if (recordSize != 21) {
            throw new IllegalArgumentException("Unexpected map cell size: " + recordSize);
        }
        byte[] records = new byte[data.length - 2];
        System.arraycopy(data, 2, records, 0, records.length);
        return new MonsterHunterMapData(width, height, recordSize, records);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getRecordSize() {
        return recordSize;
    }

    public int getValue(int x, int y, int field) {
        if (x < 0 || x >= width || y < 0 || y >= height
                || field < 0 || field >= recordSize) {
            throw new IndexOutOfBoundsException("Map cell field outside data");
        }
        return records[(y * width + x) * recordSize + field] & 255;
    }

    public byte[] getCellRecord(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException("Map cell outside data");
        }
        byte[] cell = new byte[recordSize];
        System.arraycopy(records, (y * width + x) * recordSize, cell, 0, recordSize);
        return cell;
    }
}
