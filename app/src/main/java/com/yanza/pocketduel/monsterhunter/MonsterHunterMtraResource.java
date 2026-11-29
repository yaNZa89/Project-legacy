package com.yanza.pocketduel.monsterhunter;

/**
 * Validates and retains the original MascotCapsule MTRA animation resource.
 *
 * MTRA is an ActionTable animation stream, not a Figure mesh. Geometry is
 * supplied separately to Figure by the original game's resource-bank loader.
 * The proprietary animation payload is deliberately kept opaque until its
 * format is decoded; no DoJa classes or bytecode are executed here.
 */
public final class MonsterHunterMtraResource {
    private final byte[] data;
    private final int formatVersion;

    public MonsterHunterMtraResource(byte[] source) {
        if (source == null || source.length < 22) {
            throw new IllegalArgumentException("MTRA resource is missing or truncated");
        }
        if (source[0] != 'M' || source[1] != 'T') {
            throw new IllegalArgumentException("Invalid MTRA signature");
        }
        this.formatVersion = (source[2] & 255) | ((source[3] & 255) << 8);
        if (formatVersion < 1 || formatVersion > 16) {
            throw new IllegalArgumentException("Unsupported MTRA version: " + formatVersion);
        }
        this.data = new byte[source.length];
        System.arraycopy(source, 0, this.data, 0, source.length);
    }

    public int getFormatVersion() {
        return formatVersion;
    }

    public int getSize() {
        return data.length;
    }

    public byte[] copyBytes() {
        byte[] copy = new byte[data.length];
        System.arraycopy(data, 0, copy, 0, data.length);
        return copy;
    }
}
