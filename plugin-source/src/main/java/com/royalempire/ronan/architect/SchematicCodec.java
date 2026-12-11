package com.royalempire.ronan.architect;

import com.royalempire.ronan.architect.BuildModels.BlueprintData;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Shared hardened NBT decoder + Sponge Schematic v2/v3 parser.
 * Enforces strict node-count, nesting depth, and allocation budgets to defeat
 * malformed or compressed NBT bombs completely off the server main thread.
 */
public final class SchematicCodec {

    private static final long MAX_DECOMPRESSED_BYTES = 64L * 1024L * 1024L;

    private SchematicCodec() {}

    public static Map<?, ?> readRootNbt(byte[] bytes, long maxCompressedBytes) throws IOException {
        if (bytes == null || bytes.length == 0 || bytes.length > maxCompressedBytes) {
            throw new IOException("حجم ملف المخطط غير صالح أو يتجاوز الحد المسموح.");
        }
        InputStream raw = new ByteArrayInputStream(bytes);
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0x1F && (bytes[1] & 0xFF) == 0x8B) {
            raw = new GZIPInputStream(raw);
        }
        Object root;
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new LimitedInputStream(raw, MAX_DECOMPRESSED_BYTES)))) {
            int rootType = in.readUnsignedByte();
            if (rootType != 10) {
                throw new IOException("المخطط لا يبدأ بمركّب NBT صالح.");
            }
            in.readUTF();
            root = readNbtPayload(in, 10, 0, new NbtBudget());
        }
        if (!(root instanceof Map<?, ?> rootMap)) {
            throw new IOException("جذر NBT غير صالح.");
        }
        return rootMap;
    }

    public static BlueprintData parseSpongeSchematic(String name, byte[] bytes, long maxDownloadBytes,
                                                     int maxBlocks, int maxDim) throws IOException {
        Map<?, ?> rootMap = readRootNbt(bytes, maxDownloadBytes);
        Map<?, ?> schematic = rootMap;
        Object nested = rootMap.get("Schematic");
        if (nested instanceof Map<?, ?> nestedMap) {
            schematic = nestedMap;
        }

        int version = intVal(schematic.get("Version"));
        if (version != 2 && version != 3) {
            throw new IOException("إصدار Sponge Schematic غير مدعوم: " + version + " (المدعوم v2 / v3)");
        }

        int width = unsignedShort(schematic.get("Width"));
        int height = unsignedShort(schematic.get("Height"));
        int length = unsignedShort(schematic.get("Length"));
        if (width < 1 || height < 1 || length < 1 || width > maxDim || height > maxDim || length > maxDim) {
            throw new IOException("أبعاد المخطط خارج النطاق المسموح: " + width + "×" + height + "×" + length);
        }
        long totalLong = (long) width * height * length;
        if (totalLong > maxBlocks || totalLong > Integer.MAX_VALUE) {
            throw new IOException("عدد بلوكات المخطط يتجاوز الحد الآمن: " + totalLong);
        }

        Map<?, ?> blockContainer = schematic;
        if (version == 3) {
            Object blocksObject = schematic.get("Blocks");
            if (!(blocksObject instanceof Map<?, ?> blocksMap)) {
                throw new IOException("مخطط Sponge v3 يفتقد قسم Blocks.");
            }
            blockContainer = blocksMap;
        }

        Object paletteObject = blockContainer.get("Palette");
        Object blockDataObject = version == 3 ? blockContainer.get("Data") : schematic.get("BlockData");
        if (!(paletteObject instanceof Map<?, ?> paletteMap) || !(blockDataObject instanceof byte[] blockBytes)) {
            throw new IOException("مخطط Sponge v" + version + " لا يحتوي Palette أو BlockData.");
        }

        Map<Integer, String> sortedPalette = new HashMap<>();
        int maxPaletteIndex = -1;
        for (Map.Entry<?, ?> entry : paletteMap.entrySet()) {
            if (!(entry.getKey() instanceof String state)) continue;
            int idx = intVal(entry.getValue());
            if (idx < 0 || idx > 65_535 || sortedPalette.containsKey(idx)) {
                throw new IOException("فهرس Palette خارج النطاق أو مكرر: " + idx);
            }
            sortedPalette.put(idx, normalizeBlockState(state));
            if (idx > maxPaletteIndex) maxPaletteIndex = idx;
        }
        if (sortedPalette.isEmpty() || maxPaletteIndex < 0) {
            throw new IOException("لوحة ألوان المخطط (Palette) فارغة.");
        }

        String[] palette = new String[maxPaletteIndex + 1];
        for (Map.Entry<Integer, String> entry : sortedPalette.entrySet()) {
            palette[entry.getKey()] = entry.getValue();
        }
        for (int i = 0; i < palette.length; i++) {
            if (palette[i] == null) palette[i] = "minecraft:air";
        }

        int[] blocks = new int[(int) totalLong];
        int cursor = 0;
        for (int i = 0; i < blocks.length; i++) {
            int value = 0;
            int shift = 0;
            boolean complete = false;
            while (cursor < blockBytes.length && shift < 35) {
                int b = blockBytes[cursor++] & 0xFF;
                value |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) {
                    complete = true;
                    break;
                }
                shift += 7;
            }
            if (!complete || value < 0 || value >= palette.length) {
                throw new IOException("بيانات VarInt في المخطط تالفة أو تتجاوز نطاق Palette.");
            }
            blocks[i] = value;
        }
        if (cursor != blockBytes.length) {
            throw new IOException("يحتوي المخطط على بايتات زائدة لا تطابق أبعاده المعلنة.");
        }
        return new BlueprintData(name, width, height, length, palette, blocks);
    }

    public static String normalizeBlockState(String state) throws IOException {
        String clean = state == null ? "" : state.trim();
        if (clean.isEmpty() || clean.length() > 256) {
            throw new IOException("حالة بلوكة غير صالحة في المخطط.");
        }
        if (!clean.contains(":")) clean = "minecraft:" + clean;
        if (!clean.matches("[a-z0-9_.-]+:[a-z0-9_./-]+(?:\\[[a-z0-9_=,.-]+])?")) {
            throw new IOException("حالة البلوكة تحتوي أحرفاً غير مدعومة.");
        }
        return clean;
    }

    public static int intVal(Object value) throws IOException {
        if (value instanceof Number n) return n.intValue();
        throw new IOException("متوقع قيمة رقمية في حقول NBT.");
    }

    public static int unsignedShort(Object value) throws IOException {
        if (value instanceof Short s) return s & 0xFFFF;
        if (value instanceof Number n) return n.intValue() & 0xFFFF;
        throw new IOException("متوقع قيمة أبعاد رقمية في حقول NBT.");
    }

    private static Object readNbtPayload(DataInputStream in, int type, int depth, NbtBudget budget) throws IOException {
        if (depth > 64) throw new IOException("عمق تداخل NBT يتجاوز الحد المسموح.");
        budget.visit(1);
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> {
                int len = safeLength(in.readInt(), 8_000_000);
                budget.consume(len);
                byte[] a = new byte[len];
                in.readFully(a);
                yield a;
            }
            case 8 -> {
                String value = in.readUTF();
                if (value.length() > 8192) throw new IOException("سلسلة NBT أطول من الحد الآمن.");
                budget.consume(value.length() * 2L);
                yield value;
            }
            case 9 -> {
                int childType = in.readUnsignedByte();
                int len = safeLength(in.readInt(), 1_000_000);
                if (len > 0 && (childType < 1 || childType > 12)) {
                    throw new IOException("نوع عناصر قائمة NBT غير صالح.");
                }
                budget.visit(len);
                List<Object> list = new ArrayList<>(Math.min(len, 100_000));
                for (int i = 0; i < len; i++) {
                    list.add(readNbtPayload(in, childType, depth + 1, budget));
                }
                yield list;
            }
            case 10 -> {
                Map<String, Object> map = new HashMap<>();
                int count = 0;
                while (true) {
                    int child = in.readUnsignedByte();
                    if (child == 0) break;
                    if (++count > 100_000) throw new IOException("مركب NBT يحتوي وسوماً أكثر من الحد.");
                    if (child < 1 || child > 12) throw new IOException("نوع وسم NBT غير صالح.");
                    String key = in.readUTF();
                    if (key.length() > 8192) throw new IOException("اسم وسم NBT أطول من الحد.");
                    budget.consume(key.length() * 2L);
                    map.put(key, readNbtPayload(in, child, depth + 1, budget));
                }
                yield map;
            }
            case 11 -> {
                int len = safeLength(in.readInt(), 1_000_000);
                budget.consume((long) len * Integer.BYTES);
                int[] a = new int[len];
                for (int i = 0; i < len; i++) a[i] = in.readInt();
                yield a;
            }
            case 12 -> {
                int len = safeLength(in.readInt(), 1_000_000);
                budget.consume((long) len * Long.BYTES);
                long[] a = new long[len];
                for (int i = 0; i < len; i++) a[i] = in.readLong();
                yield a;
            }
            default -> throw new IOException("وسم NBT غير مدعوم: " + type);
        };
    }

    private static int safeLength(int len, int max) throws IOException {
        if (len < 0 || len > max) throw new IOException("طول مصفوفة NBT خارج الحدود.");
        return len;
    }

    private static final class NbtBudget {
        private static final long MAX_NODES = 350_000L;
        private static final long MAX_ALLOCATED_BYTES = 64L * 1024L * 1024L;
        private long nodes;
        private long allocated;

        void visit(long count) throws IOException {
            nodes += count;
            if (nodes > MAX_NODES) throw new IOException("تجاوز المخطط الحد الأقصى لعقد NBT.");
        }

        void consume(long bytes) throws IOException {
            allocated += bytes;
            if (allocated > MAX_ALLOCATED_BYTES) throw new IOException("تجاوز المخطط ميزانية الذاكرة المخصصة.");
        }
    }

    private static final class LimitedInputStream extends FilterInputStream {
        private final long limit;
        private long consumed;

        LimitedInputStream(InputStream input, long limit) {
            super(input);
            this.limit = limit;
        }

        @Override
        public int read() throws IOException {
            int val = super.read();
            if (val >= 0 && ++consumed > limit) {
                throw new IOException("حماية ضد قنابل الضغط: تجاوز فك الضغط الحد الأقصى 64MB.");
            }
            return val;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            int val = super.read(buffer, offset, length);
            if (val > 0) {
                consumed += val;
                if (consumed > limit) {
                    throw new IOException("حماية ضد قنابل الضغط: تجاوز فك الضغط الحد الأقصى 64MB.");
                }
            }
            return val;
        }
    }
}
