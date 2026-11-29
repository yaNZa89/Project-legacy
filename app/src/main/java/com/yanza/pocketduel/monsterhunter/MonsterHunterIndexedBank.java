package com.yanza.pocketduel.monsterhunter;

/**
 * Reads the original game's indexed segment bank. Segments are still packed resource streams; they are not decoded meshes.
 *
 * The table is: u8 segmentCount, segmentCount little-endian u16 lengths,
 * followed by the concatenated packed segments.
 */
public final class MonsterHunterIndexedBank {
    private final byte[][] segments;

    private MonsterHunterIndexedBank(byte[][] segments) {
        this.segments = segments;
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
        byte[][] segments = new byte[count][];
        int cursor = tableEnd;
        for (int i = 0; i < count; i++) {
            segments[i] = new byte[lengths[i]];
            System.arraycopy(data, cursor, segments[i], 0, lengths[i]);
            cursor += lengths[i];
        }
        return new MonsterHunterIndexedBank(segments);
    }

    public int size() {
        return segments.length;
    }

    public byte[] getSegment(int index) {
        if (index < 0 || index >= segments.length) {
            throw new IndexOutOfBoundsException("Resource record " + index);
        }
        byte[] source = segments[index];
        byte[] copy = new byte[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }

    public int getSegmentSize(int index) {
        if (index < 0 || index >= segments.length) {
            throw new IndexOutOfBoundsException("Resource record " + index);
        }
        return segments[index].length;
    }
}
