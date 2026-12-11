package com.royalempire.ronan.architect;

import com.royalempire.ronan.architect.BuildModels.BlueprintData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Complete async Litematica (.litematic) NBT decoder.
 * Decodes variable bit-width packed long[] BlockStates across multiple regions
 * and unifies them into a single positive-coordinate BlueprintData volume.
 */
public final class LitematicParser {

    private LitematicParser() {}

    private record RegionVolume(
            int minX, int minY, int minZ,
            int sizeX, int sizeY, int sizeZ,
            String[] palette,
            long[] packedStates
    ) {}

    public static BlueprintData parse(String name, byte[] bytes, long maxDownloadBytes,
                                      int maxBlocks, int maxDim) throws IOException {
        Map<?, ?> root = SchematicCodec.readRootNbt(bytes, maxDownloadBytes);
        Object regionsObj = root.get("Regions");
        if (!(regionsObj instanceof Map<?, ?> regionsMap) || regionsMap.isEmpty()) {
            throw new IOException("ملف .litematic لا يحتوي أي منطقة صالحة (Regions).");
        }

        List<RegionVolume> regions = new ArrayList<>();
        int globalMinX = Integer.MAX_VALUE, globalMinY = Integer.MAX_VALUE, globalMinZ = Integer.MAX_VALUE;
        int globalMaxX = Integer.MIN_VALUE, globalMaxY = Integer.MIN_VALUE, globalMaxZ = Integer.MIN_VALUE;

        for (Map.Entry<?, ?> entry : regionsMap.entrySet()) {
            if (!(entry.getValue() instanceof Map<?, ?> region)) continue;
            Map<?, ?> pos = asMap(region.get("Position"), "Region.Position");
            Map<?, ?> size = asMap(region.get("Size"), "Region.Size");

            int px = SchematicCodec.intVal(pos.get("x"));
            int py = SchematicCodec.intVal(pos.get("y"));
            int pz = SchematicCodec.intVal(pos.get("z"));

            int sxRaw = SchematicCodec.intVal(size.get("x"));
            int syRaw = SchematicCodec.intVal(size.get("y"));
            int szRaw = SchematicCodec.intVal(size.get("z"));
            if (sxRaw == 0 || syRaw == 0 || szRaw == 0) continue;

            // Litematica allows negative sizes when dragged backwards from Position.
            int minX = sxRaw > 0 ? px : px + sxRaw + 1;
            int minY = syRaw > 0 ? py : py + syRaw + 1;
            int minZ = szRaw > 0 ? pz : pz + szRaw + 1;
            int sx = Math.abs(sxRaw);
            int sy = Math.abs(syRaw);
            int sz = Math.abs(szRaw);

            Object rawPalette = region.get("BlockStatePalette");
            Object rawStates = region.get("BlockStates");
            if (!(rawPalette instanceof List<?> paletteList) || !(rawStates instanceof long[] packedStates)) {
                throw new IOException("إحدى مناطق .litematic تفتقد BlockStatePalette أو BlockStates.");
            }
            String[] palette = new String[paletteList.size()];
            for (int i = 0; i < paletteList.size(); i++) {
                palette[i] = decodeLitematicaBlockState(paletteList.get(i));
            }
            if (palette.length == 0) continue;

            regions.add(new RegionVolume(minX, minY, minZ, sx, sy, sz, palette, packedStates));
            globalMinX = Math.min(globalMinX, minX);
            globalMinY = Math.min(globalMinY, minY);
            globalMinZ = Math.min(globalMinZ, minZ);
            globalMaxX = Math.max(globalMaxX, minX + sx - 1);
            globalMaxY = Math.max(globalMaxY, minY + sy - 1);
            globalMaxZ = Math.max(globalMaxZ, minZ + sz - 1);
        }

        if (regions.isEmpty()) {
            throw new IOException("لم يتم العثور على أي خلايا صالحة داخل ملف .litematic.");
        }

        int totalW = (globalMaxX - globalMinX) + 1;
        int totalH = (globalMaxY - globalMinY) + 1;
        int totalL = (globalMaxZ - globalMinZ) + 1;
        if (totalW < 1 || totalH < 1 || totalL < 1 || totalW > maxDim || totalH > maxDim || totalL > maxDim) {
            throw new IOException("أبعاد .litematic تتجاوز الحد المسموح: " + totalW + "×" + totalH + "×" + totalL);
        }
        long totalVolume = (long) totalW * totalH * totalL;
        if (totalVolume > maxBlocks || totalVolume > Integer.MAX_VALUE) {
            throw new IOException("حجم .litematic يتجاوز الحد الآمن: " + totalVolume);
        }

        Map<String, Integer> mergedPaletteIndex = new LinkedHashMap<>();
        mergedPaletteIndex.put("minecraft:air", 0);
        int[] outBlocks = new int[(int) totalVolume];

        for (RegionVolume region : regions) {
            int bitsPerEntry = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, region.palette().length - 1)));
            long entryMask = (1L << bitsPerEntry) - 1L;
            int[] localToGlobal = new int[region.palette().length];
            for (int i = 0; i < region.palette().length; i++) {
                String state = region.palette()[i];
                localToGlobal[i] = mergedPaletteIndex.computeIfAbsent(state, k -> mergedPaletteIndex.size());
            }

            long regionVol = (long) region.sizeX() * region.sizeY() * region.sizeZ();
            for (int y = 0; y < region.sizeY(); y++) {
                for (int z = 0; z < region.sizeZ(); z++) {
                    for (int x = 0; x < region.sizeX(); x++) {
                        long linearIdx = ((long) y * region.sizeZ() + z) * region.sizeX() + x;
                        if (linearIdx >= regionVol) continue;
                        int paletteIdx = readPackedValue(region.packedStates(), linearIdx, bitsPerEntry, entryMask);
                        if (paletteIdx < 0 || paletteIdx >= localToGlobal.length) continue;
                        int globalIdx = localToGlobal[paletteIdx];
                        if (globalIdx == 0) continue;

                        int gx = (region.minX() + x) - globalMinX;
                        int gy = (region.minY() + y) - globalMinY;
                        int gz = (region.minZ() + z) - globalMinZ;
                        int targetFlat = (gy * totalL + gz) * totalW + gx;
                        outBlocks[targetFlat] = globalIdx;
                    }
                }
            }
        }

        String[] finalPalette = mergedPaletteIndex.keySet().toArray(String[]::new);
        return new BlueprintData(name, totalW, totalH, totalL, finalPalette, outBlocks);
    }

    private static int readPackedValue(long[] packed, long index, int bitsPerEntry, long mask) {
        long bitOffset = index * bitsPerEntry;
        int longIndex = (int) (bitOffset >>> 6);
        int startBit = (int) (bitOffset & 63L);
        if (longIndex >= packed.length) return 0;

        long value = packed[longIndex] >>> startBit;
        int spill = startBit + bitsPerEntry - 64;
        if (spill > 0 && (longIndex + 1) < packed.length) {
            value |= packed[longIndex + 1] << (bitsPerEntry - spill);
        }
        return (int) (value & mask);
    }

    private static String decodeLitematicaBlockState(Object rawEntry) throws IOException {
        if (!(rawEntry instanceof Map<?, ?> entry)) {
            throw new IOException("عنصر Palette في .litematic غير صالح.");
        }
        Object nameObj = entry.get("Name");
        if (!(nameObj instanceof String rawName)) {
            throw new IOException("عنصر Palette في .litematic يفتقد الاسم (Name).");
        }
        StringBuilder sb = new StringBuilder(rawName.trim());
        Object propsObj = entry.get("Properties");
        if (propsObj instanceof Map<?, ?> props && !props.isEmpty()) {
            StringJoiner joiner = new StringJoiner(",", "[", "]");
            for (Map.Entry<?, ?> prop : props.entrySet()) {
                joiner.add(String.valueOf(prop.getKey()) + "=" + String.valueOf(prop.getValue()));
            }
            sb.append(joiner);
        }
        return SchematicCodec.normalizeBlockState(sb.toString());
    }

    private static Map<?, ?> asMap(Object obj, String field) throws IOException {
        if (obj instanceof Map<?, ?> map) return map;
        throw new IOException("حقل .litematic مفقود: " + field);
    }
}
