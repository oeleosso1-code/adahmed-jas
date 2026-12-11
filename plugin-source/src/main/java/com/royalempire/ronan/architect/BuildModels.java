package com.royalempire.ronan.architect;

import org.bukkit.boss.BarColor;

import java.util.List;
import java.util.UUID;

/**
 * Immutable Java 25 Records & Sealed Interfaces governing RONAN's
 * 4-stage construction pipeline, spatial transforms, and schematic volumes.
 */
public final class BuildModels {

    private BuildModels() {}

    public enum BuildStage {
        FOUNDATION(1, "المرحلة 1/4: الأساسات والأرضيات", BarColor.BLUE),
        STRUCTURE(2, "المرحلة 2/4: الأعمدة والجدران الحاملة", BarColor.GREEN),
        ROOF_AND_ARCHES(3, "المرحلة 3/4: الأسقف والقباب والأبراج", BarColor.PURPLE),
        DETAILS_AND_LIGHTING(4, "المرحلة 4/4: النوافذ والإضاءة والزخارف", BarColor.YELLOW);

        private final int order;
        private final String labelAr;
        private final BarColor barColor;

        BuildStage(int order, String labelAr, BarColor barColor) {
            this.order = order;
            this.labelAr = labelAr;
            this.barColor = barColor;
        }

        public int order() { return order; }
        public String labelAr() { return labelAr; }
        public BarColor barColor() { return barColor; }
    }

    public enum StructureType {
        PALACE, CASTLE, MOSQUE, SKYSCRAPER, TOWER, BRIDGE, STADIUM, DOME, PYRAMID, VILLA, MARKET
    }

    public enum ArchitecturalStyle {
        ROYAL, ISLAMIC, GOTHIC, MODERN, FUTURISTIC
    }

    public record ArchitectureSpec(
            StructureType type,
            ArchitecturalStyle style,
            String title,
            int width,
            int length,
            int floors,
            int floorHeight,
            String primaryBlock,
            String secondaryBlock,
            String trimBlock,
            String roofBlock,
            String glassBlock,
            String lightBlock,
            boolean courtyard,
            boolean minaretsOrSpires,
            boolean colonnade
    ) {}

    public record BlueprintData(
            String name,
            int width,
            int height,
            int length,
            String[] palette,
            int[] blocks
    ) {
        public long volume() {
            return (long) width * height * length;
        }
    }

    public record SpatialOptions(
            int rotationDegrees,
            boolean autoRotateToPlayer,
            boolean mirrorX,
            boolean snapToTerrain,
            boolean buildFoundationPillars,
            boolean replaceExisting,
            boolean skipPreview,
            boolean turboRequested
    ) {
        public static SpatialOptions defaults(boolean autoRotate, boolean replace, boolean skipPreview, boolean turbo) {
            return new SpatialOptions(0, autoRotate, false, true, true, replace, skipPreview, turbo);
        }
    }

    public record LocalVoxel(
            int localX,
            int localY,
            int localZ,
            int paletteIndex,
            BuildStage stage
    ) {}

    public record CompiledBlueprint(
            String displayName,
            BuildOrigin origin,
            int width,
            int height,
            int length,
            String[] palette,
            int[] worldOffsetsX,
            int[] worldOffsetsY,
            int[] worldOffsetsZ,
            int[] paletteIndices,
            byte[] stageOrders,
            int[] supportColumnOffsetsX,
            int[] supportColumnOffsetsZ,
            String supportPillarBlock
    ) {
        public int count() {
            return paletteIndices.length;
        }
    }

    public record PendingPreview(
            UUID ownerId,
            String ownerName,
            String worldName,
            int originX,
            int originY,
            int originZ,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int rotationDegrees,
            boolean mirrorX,
            boolean turboMode,
            boolean replaceExisting,
            CompiledBlueprint blueprint,
            List<PreparedStilt> stilts,
            long expiresAtMillis
    ) {}

    public record PreparedStilt(int x, int startY, int bottomY, int z, String blockData) {}

    public sealed interface BuildOrigin permits
            BuildOrigin.ProceduralOrigin,
            BuildOrigin.SchematicFileOrigin,
            BuildOrigin.OnlineImportOrigin {

        String label();

        record ProceduralOrigin(ArchitectureSpec spec, String originalPrompt) implements BuildOrigin {
            @Override
            public String label() { return spec.title(); }
        }

        record SchematicFileOrigin(String fileName) implements BuildOrigin {
            @Override
            public String label() { return fileName; }
        }

        record OnlineImportOrigin(String sourceUrl, String savedFileName) implements BuildOrigin {
            @Override
            public String label() { return savedFileName; }
        }
    }
}
