package com.yanza.pocketduel.monsterhunter;

/**
 * Reads the original game's length-prefixed resource-bank format.
 *
 * The table is: u8 recordCount, recordCount little-endian u16 lengths,
 * followed by the concatenated record payloads.
 */
public final class MonsterHunterIndexedBank {
    private final byte[][] records;

    private MonsterHunterIndexedBank(byte[][] records) {
        this.records = records;
    }

    public static MonsterHunterIndexedBank parse(byte[] data) {
        if (data == null || data.length < 1) {
            throw new IllegalArgumentException("Indexed bank is missing");
        }
        int count = data[0] & 255;
        int tableEnd = 1 + count * 2;
        if (tableEnd > data.length) {
            throw new IllegalArgumentException("Indexed bank length table is truncated");
        }
        int[] lengths = new int[count];
        long expectedLength = tableEnd;
        for (int i = 0; i < count; i++) {
            int offset = 1 + i * 2;
            int length = (data[offset] & 255) | ((data[offset + 1] & 255) << 8);
            lengths[i] = length;
            expectedLength += length;
        }
        if (expectedLength != data.length) {
            throw new IllegalArgumentException("Indexed bank size mismatch: expected "
                    + expectedLength + ", got " + data.length);
        }
        byte[][] records = new byte[count][];
        int cursor = tableEnd;
        for (int i = 0; i < count; i++) {
            records[i] = new byte[lengths[i]];
            System.arraycopy(data, cursor, records[i], 0, lengths[i]);
            cursor += lengths[i];
        }
        return new MonsterHunterIndexedBank(records);
    }

    public int size() {
        return records.length;
    }

    public byte[] getRecord(int index) {
        if (index < 0 || index >= records.length) {
            throw new IndexOutOfBoundsException("Resource record " + index);
        }
        byte[] source = records[index];
        byte[] copy = new byte[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }

    public int getRecordSize(int index) {
        if (index < 0 || index >= records.length) {
            throw new IndexOutOfBoundsException("Resource record " + index);
        }
        return records[index].length;
    }
}
