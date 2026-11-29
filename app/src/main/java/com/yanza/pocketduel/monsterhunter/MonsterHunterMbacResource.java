package com.yanza.pocketduel.monsterhunter;

/**
 * Validates the common MBAC Figure header. Geometry streams are not decoded yet.
 * All integer fields in this header are little-endian.
 */
public final class MonsterHunterMbacResource {
    private final int version;
    private final int vertexFormat;
    private final int normalFormat;
    private final int polygonFormat;
    private final int boneFormat;
    private final int vertexCount;
    private final int triangleCount;
    private final int quadCount;
    private final int boneCount;
    private final int faceTriangleCount;
    private final int faceQuadCount;
    private final int materialCount;
    private final int maxMaterialGroup;
    private final int colorCount;
    private final int headerSize;

    private MonsterHunterMbacResource(byte[] data) {
        version = u16(data, 2);
        int cursor = 4;
        if (version > 3) {
            require(data, cursor, 4);
            vertexFormat = u8(data, cursor++);
            normalFormat = u8(data, cursor++);
            polygonFormat = u8(data, cursor++);
            boneFormat = u8(data, cursor++);
        } else {
            vertexFormat = 1;
            normalFormat = 0;
            polygonFormat = 1;
            boneFormat = 1;
        }
        require(data, cursor, 8);
        vertexCount = u16(data, cursor); cursor += 2;
        triangleCount = u16(data, cursor); cursor += 2;
        quadCount = u16(data, cursor); cursor += 2;
        boneCount = u16(data, cursor); cursor += 2;

        int f3 = 0, f4 = 0, materials = 0, maxGroup = 0, colors = 0;
        if (polygonFormat >= 3) {
            require(data, cursor, 10);
            f3 = u16(data, cursor); cursor += 2;
            f4 = u16(data, cursor); cursor += 2;
            materials = u16(data, cursor); cursor += 2;
            maxGroup = u16(data, cursor); cursor += 2;
            colors = u16(data, cursor); cursor += 2;
            long extra = (long) maxGroup * (4L + (long) materials * 4L);
            if (extra > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("MBAC material header is too large");
            }
            require(data, cursor, (int) extra);
            cursor += (int) extra;
        }
        faceTriangleCount = f3;
        faceQuadCount = f4;
        materialCount = materials;
        maxMaterialGroup = maxGroup;
        colorCount = colors;
        headerSize = cursor;
    }

    public static MonsterHunterMbacResource parse(byte[] data) {
        if (data == null || data.length < 16) {
            throw new IllegalArgumentException("MBAC resource is missing or truncated");
        }
        if (data[0] != 'M' || data[1] != 'B') {
            throw new IllegalArgumentException("Invalid MBAC signature");
        }
        MonsterHunterMbacResource resource = new MonsterHunterMbacResource(data);
        if (resource.version < 1 || resource.version > 5) {
            throw new IllegalArgumentException("Unsupported MBAC version " + resource.version);
        }
        if (resource.headerSize > data.length - 20) {
            throw new IllegalArgumentException("MBAC header overlaps the encrypted trailer");
        }
        return resource;
    }

    private static int u8(byte[] data, int offset) {
        return data[offset] & 255;
    }

    private static int u16(byte[] data, int offset) {
        return (data[offset] & 255) | ((data[offset + 1] & 255) << 8);
    }

    private static void require(byte[] data, int offset, int length) {
        if (offset < 0 || length < 0 || offset > data.length - length) {
            throw new IllegalArgumentException("Truncated MBAC header");
        }
    }

    public int getVersion() { return version; }
    public int getVertexFormat() { return vertexFormat; }
    public int getNormalFormat() { return normalFormat; }
    public int getPolygonFormat() { return polygonFormat; }
    public int getBoneFormat() { return boneFormat; }
    public int getVertexCount() { return vertexCount; }
    public int getTriangleCount() { return triangleCount; }
    public int getQuadCount() { return quadCount; }
    public int getBoneCount() { return boneCount; }
    public int getFaceTriangleCount() { return faceTriangleCount; }
    public int getFaceQuadCount() { return faceQuadCount; }
    public int getMaterialCount() { return materialCount; }
    public int getMaxMaterialGroup() { return maxMaterialGroup; }
    public int getColorCount() { return colorCount; }
    public int getHeaderSize() { return headerSize; }
}
