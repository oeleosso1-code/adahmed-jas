package com.royalempire.ronan.architect;

import com.royalempire.ronan.architect.BuildModels.BlueprintData;
import com.royalempire.ronan.architect.BuildModels.BuildOrigin;
import com.royalempire.ronan.architect.BuildModels.BuildStage;
import com.royalempire.ronan.architect.BuildModels.CompiledBlueprint;
import com.royalempire.ronan.architect.BuildModels.LocalVoxel;
import com.royalempire.ronan.architect.BuildModels.PreparedStilt;
import com.royalempire.ronan.architect.BuildModels.SpatialOptions;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Spatial Geometry Transformer:
 * - Resolves cardinal rotation (0/90/180/270) from player yaw
 * - Transforms local voxel coordinates + maps BlockData rotations cleanly
 * - Classifies builds into Stages 1..4 and sorts every cell by (stage, chunkX, chunkZ, y, x, z)
 * - Samples terrain ground elevation and plans downward foundation stilts over slopes
 */
public final class SpatialTransform {

    private SpatialTransform() {}

    public static int snapYawToRotationDegrees(float yaw) {
        // Facing South (+Z) is standard front; yaw ~0 = South, 90 = West, 180 = North, 270 = East
        float normalized = ((yaw % 360f) + 360f) % 360f;
        if (normalized >= 315f || normalized < 45f) return 0;      // South
        if (normalized >= 45f && normalized < 135f) return 90;    // West
        if (normalized >= 135f && normalized < 225f) return 180;  // North
        return 270;                                               // East
    }

    public static StructureRotation toBukkitRotation(int degrees) {
        int norm = ((degrees % 360) + 360) % 360;
        return switch (norm) {
            case 90 -> StructureRotation.CLOCKWISE_90;
            case 180 -> StructureRotation.CLOCKWISE_180;
            case 270 -> StructureRotation.COUNTERCLOCKWISE_90;
            default -> StructureRotation.NONE;
        };
    }

    /**
     * Computes transformed origin ahead of the builder without colliding with them.
     */
    public static int[] computeAnchorOrigin(Location playerLoc, int rotW, int rotL) {
        float yaw = ((playerLoc.getYaw() % 360f) + 360f) % 360f;
        int px = playerLoc.getBlockX();
        int py = playerLoc.getBlockY();
        int pz = playerLoc.getBlockZ();

        int ox;
        int oz;
        if (yaw >= 315f || yaw < 45f) { // Facing South (+Z)
            ox = px - (rotW / 2);
            oz = pz + 4;
        } else if (yaw >= 45f && yaw < 135f) { // Facing West (-X)
            ox = px - rotW - 4;
            oz = pz - (rotL / 2);
        } else if (yaw >= 135f && yaw < 225f) { // Facing North (-Z)
            ox = px - (rotW / 2);
            oz = pz - rotL - 4;
        } else { // Facing East (+X)
            ox = px + 4;
            oz = pz - (rotL / 2);
        }
        return new int[]{ox, py, oz};
    }

    /**
     * Compiles procedural LocalVoxels into a chunk-grouped, stage-ordered CompiledBlueprint (Async-safe).
     */
    public static CompiledBlueprint compileProcedural(
            String displayName,
            BuildOrigin origin,
            int rawW, int rawH, int rawL,
            List<LocalVoxel> voxels,
            String[] palette,
            SpatialOptions options,
            int worldAnchorX,
            int worldAnchorZ,
            String pillarMaterial
    ) {
        int rot = normalizeDeg(options.rotationDegrees());
        boolean mirrorX = options.mirrorX();
        boolean swapAxes = (rot == 90 || rot == 270);
        int outW = swapAxes ? rawL : rawW;
        int outL = swapAxes ? rawW : rawL;

        int n = voxels.size();
        Integer[] order = new Integer[n];
        int[] rx = new int[n];
        int[] ry = new int[n];
        int[] rz = new int[n];
        int[] palIdx = new int[n];
        byte[] stageOrd = new byte[n];
        int[] chunkKeysX = new int[n];
        int[] chunkKeysZ = new int[n];

        for (int i = 0; i < n; i++) {
            LocalVoxel v = voxels.get(i);
            int[] rotated = rotateXZ(v.localX(), v.localZ(), rawW, rawL, rot, mirrorX);
            rx[i] = rotated[0];
            ry[i] = v.localY();
            rz[i] = rotated[1];
            palIdx[i] = v.paletteIndex();
            stageOrd[i] = (byte) v.stage().order();
            chunkKeysX[i] = (worldAnchorX + rx[i]) >> 4;
            chunkKeysZ[i] = (worldAnchorZ + rz[i]) >> 4;
            order[i] = i;
        }

        Arrays.sort(order, (a, b) -> {
            int cmp = Byte.compare(stageOrd[a], stageOrd[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(chunkKeysX[a], chunkKeysX[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(chunkKeysZ[a], chunkKeysZ[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(ry[a], ry[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(rx[a], rx[b]);
            if (cmp != 0) return cmp;
            return Integer.compare(rz[a], rz[b]);
        });

        int[] sortedX = new int[n];
        int[] sortedY = new int[n];
        int[] sortedZ = new int[n];
        int[] sortedPal = new int[n];
        byte[] sortedStages = new byte[n];
        for (int i = 0; i < n; i++) {
            int idx = order[i];
            sortedX[i] = rx[idx];
            sortedY[i] = ry[idx];
            sortedZ[i] = rz[idx];
            sortedPal[i] = palIdx[idx];
            sortedStages[i] = stageOrd[idx];
        }

        List<int[]> pillars = collectPerimeterPillarOffsets(outW, outL);
        int[] supX = new int[pillars.size()];
        int[] supZ = new int[pillars.size()];
        for (int i = 0; i < pillars.size(); i++) {
            supX[i] = pillars.get(i)[0];
            supZ[i] = pillars.get(i)[1];
        }

        return new CompiledBlueprint(
                displayName, origin, outW, rawH, outL,
                palette, sortedX, sortedY, sortedZ, sortedPal, sortedStages,
                supX, supZ, pillarMaterial
        );
    }

    /**
     * Compiles a Sponge .schem or .litematic BlueprintData into a chunk-grouped, stage-ordered CompiledBlueprint (Async-safe).
     */
    public static CompiledBlueprint compileSchematic(
            BlueprintData bp,
            BuildOrigin origin,
            SpatialOptions options,
            int worldAnchorX,
            int worldAnchorZ
    ) {
        int rot = normalizeDeg(options.rotationDegrees());
        boolean mirrorX = options.mirrorX();
        boolean swapAxes = (rot == 90 || rot == 270);
        int outW = swapAxes ? bp.length() : bp.width();
        int outL = swapAxes ? bp.width() : bp.length();

        BuildStage[] paletteStages = new BuildStage[bp.palette().length];
        boolean[] isAirEntry = new boolean[bp.palette().length];
        for (int i = 0; i < bp.palette().length; i++) {
            String s = bp.palette()[i];
            String lower = s.toLowerCase(Locale.ROOT);
            isAirEntry[i] = lower.equals("minecraft:air") || lower.equals("minecraft:cave_air") || lower.equals("minecraft:void_air");
            paletteStages[i] = classifyMaterialStageHint(lower);
        }

        // First count non-air cells to allocate exact compact arrays
        int nonAirCount = 0;
        for (int pal : bp.blocks()) {
            if (pal >= 0 && pal < bp.palette().length && !isAirEntry[pal]) {
                nonAirCount++;
            }
        }

        int[] rx = new int[nonAirCount];
        int[] ry = new int[nonAirCount];
        int[] rz = new int[nonAirCount];
        int[] palIdx = new int[nonAirCount];
        byte[] stageOrd = new byte[nonAirCount];
        int[] chunkKeysX = new int[nonAirCount];
        int[] chunkKeysZ = new int[nonAirCount];
        Integer[] order = new Integer[nonAirCount];

        int w = bp.width();
        int h = bp.height();
        int l = bp.length();
        int cursor = 0;

        for (int flat = 0; flat < bp.blocks().length; flat++) {
            int pal = bp.blocks()[flat];
            if (pal < 0 || pal >= bp.palette().length || isAirEntry[pal]) continue;

            int lx = flat % w;
            int lz = (flat / w) % l;
            int ly = flat / (w * l);

            int[] rotated = rotateXZ(lx, lz, w, l, rot, mirrorX);
            BuildStage stage = refineStageByHeight(paletteStages[pal], ly, h);

            rx[cursor] = rotated[0];
            ry[cursor] = ly;
            rz[cursor] = rotated[1];
            palIdx[cursor] = pal;
            stageOrd[cursor] = (byte) stage.order();
            chunkKeysX[cursor] = (worldAnchorX + rx[cursor]) >> 4;
            chunkKeysZ[cursor] = (worldAnchorZ + rz[cursor]) >> 4;
            order[cursor] = cursor;
            cursor++;
        }

        Arrays.sort(order, (a, b) -> {
            int cmp = Byte.compare(stageOrd[a], stageOrd[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(chunkKeysX[a], chunkKeysX[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(chunkKeysZ[a], chunkKeysZ[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(ry[a], ry[b]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(rx[a], rx[b]);
            if (cmp != 0) return cmp;
            return Integer.compare(rz[a], rz[b]);
        });

        int[] sortedX = new int[nonAirCount];
        int[] sortedY = new int[nonAirCount];
        int[] sortedZ = new int[nonAirCount];
        int[] sortedPal = new int[nonAirCount];
        byte[] sortedStages = new byte[nonAirCount];
        for (int i = 0; i < nonAirCount; i++) {
            int idx = order[i];
            sortedX[i] = rx[idx];
            sortedY[i] = ry[idx];
            sortedZ[i] = rz[idx];
            sortedPal[i] = palIdx[idx];
            sortedStages[i] = stageOrd[idx];
        }

        List<int[]> pillars = collectPerimeterPillarOffsets(outW, outL);
        int[] supX = new int[pillars.size()];
        int[] supZ = new int[pillars.size()];
        for (int i = 0; i < pillars.size(); i++) {
            supX[i] = pillars.get(i)[0];
            supZ[i] = pillars.get(i)[1];
        }

        return new CompiledBlueprint(
                bp.name(), origin, outW, h, outL,
                bp.palette(), sortedX, sortedY, sortedZ, sortedPal, sortedStages,
                supX, supZ, "minecraft:stone_bricks"
        );
    }

    /**
     * Main-Thread Terrain & Ground Snapping:
     * Probes highest solid surface at footprint corners + center to establish an
     * anchor elevation so buildings do not sink into hills or float over valleys,
     * and generates downward support stilts below perimeter columns down to bedrock/ground.
     */
    public static int snapGroundYAndPlanStilts(
            World world,
            int originX,
            int playerY,
            int originZ,
            CompiledBlueprint blueprint,
            SpatialOptions options,
            int maxPillarDepth,
            List<PreparedStilt> stiltsOut
    ) {
        if (!options.snapToTerrain()) {
            return playerY;
        }
        int[] sampleX = new int[]{
                originX,
                originX + blueprint.width() - 1,
                originX + (blueprint.width() / 2),
                originX,
                originX + blueprint.width() - 1
        };
        int[] sampleZ = new int[]{
                originZ,
                originZ,
                originZ + (blueprint.length() / 2),
                originZ + blueprint.length() - 1,
                originZ + blueprint.length() - 1
        };

        int[] heights = new int[sampleX.length];
        for (int i = 0; i < sampleX.length; i++) {
            int cx = sampleX[i] >> 4;
            int cz = sampleZ[i] >> 4;
            if (world.isChunkLoaded(cx, cz)) {
                int ySurface = world.getHighestBlockYAt(sampleX[i], sampleZ[i]);
                heights[i] = ySurface + 1;
            } else {
                heights[i] = playerY;
            }
        }
        Arrays.sort(heights);
        int medianSurface = heights[heights.length / 2];
        // Snap gently if terrain surface is within 10 blocks of player's standing Y
        int snappedY = Math.abs(medianSurface - playerY) <= 10 ? medianSurface : playerY;
        snappedY = Math.max(world.getMinHeight() + 2, Math.min(world.getMaxHeight() - blueprint.height() - 2, snappedY));

        if (options.buildFoundationPillars()) {
            String pillarMat = blueprint.supportPillarBlock();
            for (int i = 0; i < blueprint.supportColumnOffsetsX().length; i++) {
                int wx = originX + blueprint.supportColumnOffsetsX()[i];
                int wz = originZ + blueprint.supportColumnOffsetsZ()[i];
                int cx = wx >> 4;
                int cz = wz >> 4;
                if (!world.isChunkLoaded(cx, cz)) continue;

                int lowestNeeded = snappedY - 1;
                boolean hitAirGap = false;
                for (int dy = 1; dy <= maxPillarDepth; dy++) {
                    int checkY = snappedY - dy;
                    if (checkY <= world.getMinHeight() + 1) break;
                    Block below = world.getBlockAt(wx, checkY, wz);
                    if (below.getType().isSolid()) {
                        break;
                    }
                    hitAirGap = true;
                    lowestNeeded = checkY;
                }
                if (hitAirGap) {
                    stiltsOut.add(new PreparedStilt(wx, snappedY - 1, lowestNeeded, wz, pillarMat));
                }
            }
        }
        return snappedY;
    }

    /**
     * Converts unique BlockData palette strings cleanly on the main thread with exact
     * Bukkit StructureRotation and Mirror transforms (stairs, doors, logs, lanterns, etc.).
     */
    public static BlockData[] transformPaletteOnMainThread(String[] rawPalette, int rotDeg, boolean mirrorX,
                                                           com.royalempire.ronan.security.SecurityGuard security) {
        StructureRotation rotation = toBukkitRotation(rotDeg);
        Mirror mirror = mirrorX ? Mirror.LEFT_RIGHT : Mirror.NONE;
        BlockData[] result = new BlockData[rawPalette.length];
        for (int i = 0; i < rawPalette.length; i++) {
            try {
                BlockData data = Bukkit.createBlockData(rawPalette[i]);
                Material type = data.getMaterial();
                if (security.isUnsafeSchematicMaterial(type)) {
                    result[i] = null;
                    continue;
                }
                if (mirror != Mirror.NONE) {
                    data.mirror(mirror);
                }
                if (rotation != StructureRotation.NONE) {
                    data.rotate(rotation);
                }
                result[i] = data;
            } catch (IllegalArgumentException ex) {
                result[i] = null;
            }
        }
        return result;
    }

    public static int[] rotateXZ(int x, int z, int w, int l, int rotDeg, boolean mirrorX) {
        int mx = mirrorX ? (w - 1 - x) : x;
        int norm = normalizeDeg(rotDeg);
        return switch (norm) {
            case 90 -> new int[]{l - 1 - z, mx};
            case 180 -> new int[]{w - 1 - mx, l - 1 - z};
            case 270 -> new int[]{z, w - 1 - mx};
            default -> new int[]{mx, z};
        };
    }

    public static int normalizeDeg(int deg) {
        int mod = ((deg % 360) + 360) % 360;
        if (mod >= 45 && mod < 135) return 90;
        if (mod >= 135 && mod < 225) return 180;
        if (mod >= 225 && mod < 315) return 270;
        return 0;
    }

    private static List<int[]> collectPerimeterPillarOffsets(int w, int l) {
        List<int[]> list = new ArrayList<>();
        Map<Long, Boolean> seen = new LinkedHashMap<>();
        int step = Math.max(3, Math.min(6, Math.min(w, l) / 4));
        for (int x = 0; x < w; x += step) {
            addUnique(list, seen, x, 0);
            addUnique(list, seen, x, l - 1);
        }
        addUnique(list, seen, w - 1, 0);
        addUnique(list, seen, w - 1, l - 1);
        for (int z = 0; z < l; z += step) {
            addUnique(list, seen, 0, z);
            addUnique(list, seen, w - 1, z);
        }
        return list;
    }

    private static void addUnique(List<int[]> list, Map<Long, Boolean> seen, int x, int z) {
        long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
        if (seen.putIfAbsent(key, Boolean.TRUE) == null) {
            list.add(new int[]{x, z});
        }
    }

    private static BuildStage classifyMaterialStageHint(String state) {
        if (state.contains("lantern") || state.contains("torch") || state.contains("glass")
                || state.contains("bars") || state.contains("door") || state.contains("carpet")
                || state.contains("flower") || state.contains("pot") || state.contains("fence")
                || state.contains("glowstone")) {
            return BuildStage.DETAILS_AND_LIGHTING;
        }
        if (state.contains("copper") || state.contains("terracotta") || state.contains("prismarine")) {
            return BuildStage.ROOF_AND_ARCHES;
        }
        return BuildStage.STRUCTURE;
    }

    private static BuildStage refineStageByHeight(BuildStage hint, int y, int height) {
        if (y <= Math.max(0, Math.min(2, height / 10))) {
            return BuildStage.FOUNDATION;
        }
        if (hint == BuildStage.DETAILS_AND_LIGHTING) {
            return BuildStage.DETAILS_AND_LIGHTING;
        }
        if (y >= (height * 2) / 3) {
            return BuildStage.ROOF_AND_ARCHES;
        }
        return BuildStage.STRUCTURE;
    }
}
