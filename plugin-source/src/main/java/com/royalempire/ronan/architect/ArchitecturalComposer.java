package com.royalempire.ronan.architect;

import com.royalempire.ronan.architect.BuildModels.ArchitectureSpec;
import com.royalempire.ronan.architect.BuildModels.BuildOrigin;
import com.royalempire.ronan.architect.BuildModels.BuildStage;
import com.royalempire.ronan.architect.BuildModels.CompiledBlueprint;
import com.royalempire.ronan.architect.BuildModels.LocalVoxel;
import com.royalempire.ronan.architect.BuildModels.SpatialOptions;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Multi-Layer Procedural Architectural Composer.
 * Crafts rich multi-stage architecture (stepped stone plinths, recessed walls,
 * projecting pillars, arched entrances, framed windows, colonnades, balconies,
 * pitched/stepped roofs & domes, staircases, mosaic floors, and lanterns).
 * Runs 100% asynchronously off the Paper main thread using Java 25 Virtual Threads.
 */
public final class ArchitecturalComposer {

    private ArchitecturalComposer() {}

    private static final class DraftCanvas {
        private final Map<String, Integer> paletteIndex = new LinkedHashMap<>();
        private final Map<Long, LocalVoxel> grid = new LinkedHashMap<>();
        private int maxHeight = 1;

        int index(String blockState) {
            return paletteIndex.computeIfAbsent(blockState, k -> paletteIndex.size());
        }

        void set(int x, int y, int z, String blockState, BuildStage stage) {
            if (x < 0 || y < 0 || z < 0 || x > 255 || y > 255 || z > 255) return;
            long key = (((long) x & 0xFFL) << 16) | (((long) y & 0xFFL) << 8) | ((long) z & 0xFFL);
            grid.put(key, new LocalVoxel(x, y, z, index(blockState), stage));
            if (y + 1 > maxHeight) maxHeight = y + 1;
        }

        void clear(int x, int y, int z) {
            if (x < 0 || y < 0 || z < 0) return;
            long key = (((long) x & 0xFFL) << 16) | (((long) y & 0xFFL) << 8) | ((long) z & 0xFFL);
            grid.remove(key);
        }

        void fillBox(int x1, int y1, int z1, int x2, int y2, int z2, String blockState, BuildStage stage) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                    for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                        set(x, y, z, blockState, stage);
                    }
                }
            }
        }

        String[] paletteArray() {
            return paletteIndex.keySet().toArray(String[]::new);
        }

        List<LocalVoxel> voxels() {
            return new ArrayList<>(grid.values());
        }
    }

    public static CompiledBlueprint compose(
            ArchitectureSpec spec,
            String originalPrompt,
            SpatialOptions options,
            int anchorX,
            int anchorZ
    ) {
        DraftCanvas canvas = new DraftCanvas();
        switch (spec.type()) {
            case PALACE, VILLA -> composePalaceOrVilla(canvas, spec);
            case CASTLE -> composeCastle(canvas, spec);
            case MOSQUE -> composeMosque(canvas, spec);
            case SKYSCRAPER -> composeSkyscraper(canvas, spec);
            case TOWER -> composeTower(canvas, spec);
            case BRIDGE -> composeBridge(canvas, spec);
            case STADIUM -> composeStadium(canvas, spec);
            case DOME -> composeGrandDome(canvas, spec);
            case PYRAMID -> composePyramid(canvas, spec);
            case MARKET -> composeMarket(canvas, spec);
        }

        BuildOrigin origin = new BuildOrigin.ProceduralOrigin(spec, originalPrompt);
        return SpatialTransform.compileProcedural(
                spec.title(), origin,
                spec.width(), canvas.maxHeight, spec.length(),
                canvas.voxels(), canvas.paletteArray(),
                options, anchorX, anchorZ, spec.trimBlock()
        );
    }

    // ------------------------------------------------------------------------
    // 1) IMPERIAL PALACE & LUXURY VILLA (Multi-floor, Colonnade, Arch Gate, Balcony, Concentric Dome)
    // ------------------------------------------------------------------------
    private static void composePalaceOrVilla(DraftCanvas c, ArchitectureSpec s) {
        int w = s.width();
        int l = s.length();
        int floors = Math.min(4, Math.max(1, s.floors()));
        int fh = Math.max(5, s.floorHeight());
        int margin = 2; // space for stepped plinth and stairs outside main walls

        // Stage 1: Stepped Foundation Plinth & Mosaic Floor
        c.fillBox(0, 0, 0, w - 1, 0, l - 1, s.trimBlock(), BuildStage.FOUNDATION);
        c.fillBox(1, 1, 1, w - 2, 1, l - 2, s.secondaryBlock(), BuildStage.FOUNDATION);
        for (int x = margin + 1; x < w - margin - 1; x++) {
            for (int z = margin + 1; z < l - margin - 1; z++) {
                boolean border = (x + z) % 2 == 0;
                c.set(x, 1, z, border ? s.primaryBlock() : s.secondaryBlock(), BuildStage.FOUNDATION);
            }
        }
        // Grand front staircase on South edge (z = 0..1 leading into z = 2)
        int centerX = w / 2;
        for (int dx = -2; dx <= 2; dx++) {
            c.set(centerX + dx, 0, 0, "minecraft:quartz_stairs[facing=south]", BuildStage.FOUNDATION);
            c.set(centerX + dx, 1, 1, "minecraft:quartz_stairs[facing=south]", BuildStage.FOUNDATION);
        }

        int curBaseY = 2;
        for (int floor = 0; floor < floors; floor++) {
            int inset = floor == floors - 1 && floors >= 3 ? margin + 2 : margin;
            int minX = inset;
            int maxX = w - 1 - inset;
            int minZ = inset;
            int maxZ = l - 1 - inset;
            int topY = curBaseY + fh - 1;

            // Floor slab above level 0
            if (floor > 0) {
                c.fillBox(minX, curBaseY - 1, minZ, maxX, curBaseY - 1, maxZ, s.secondaryBlock(), BuildStage.STRUCTURE);
                // Perimeter Balcony cornice trim
                for (int x = minX - 1; x <= maxX + 1; x++) {
                    c.set(x, curBaseY - 1, minZ - 1, s.trimBlock(), BuildStage.DETAILS_AND_LIGHTING);
                    c.set(x, curBaseY - 1, maxZ + 1, s.trimBlock(), BuildStage.DETAILS_AND_LIGHTING);
                    c.set(x, curBaseY, minZ - 1, "minecraft:stone_brick_wall", BuildStage.DETAILS_AND_LIGHTING);
                    c.set(x, curBaseY, maxZ + 1, "minecraft:stone_brick_wall", BuildStage.DETAILS_AND_LIGHTING);
                }
            }

            // Walls + Pilasters + Framed Stained Glass Windows
            buildLayeredFacade(c, minX, minZ, maxX, maxZ, curBaseY, fh, s, floor == 0);

            // Interior Spiral Staircase linking to upper floor
            if (floor < floors - 1) {
                int sx = minX + 3;
                int sz = maxZ - 3;
                for (int step = 0; step < fh; step++) {
                    c.clear(sx + step, curBaseY + fh - 1, sz);
                    c.set(sx + step, curBaseY + step, sz, "minecraft:quartz_stairs[facing=east]", BuildStage.DETAILS_AND_LIGHTING);
                }
            }

            // Chandelier suspended from ceiling center
            c.set(centerX, topY - 1, l / 2, "minecraft:chain", BuildStage.DETAILS_AND_LIGHTING);
            boolean hangableLantern = "minecraft:lantern".equals(s.lightBlock())
                    || "minecraft:soul_lantern".equals(s.lightBlock());
            String chandelierBlock = hangableLantern ? s.lightBlock() + "[hanging=true]" : s.lightBlock();
            c.set(centerX, topY - 2, l / 2, chandelierBlock, BuildStage.DETAILS_AND_LIGHTING);

            curBaseY += fh;
        }

        // Front Portico Colonnade on floor 0 (z = margin - 1)
        if (s.colonnade()) {
            for (int y = 2; y <= 2 + fh - 1; y++) {
                c.set(centerX - 3, y, margin - 1, s.secondaryBlock(), BuildStage.STRUCTURE);
                c.set(centerX + 3, y, margin - 1, s.secondaryBlock(), BuildStage.STRUCTURE);
            }
            c.fillBox(centerX - 3, 2 + fh, margin - 1, centerX + 3, 2 + fh, margin, s.trimBlock(), BuildStage.ROOF_AND_ARCHES);
            c.set(centerX - 3, 2 + fh - 1, margin - 1, "minecraft:lantern[hanging=true]", BuildStage.DETAILS_AND_LIGHTING);
            c.set(centerX + 3, 2 + fh - 1, margin - 1, "minecraft:lantern[hanging=true]", BuildStage.DETAILS_AND_LIGHTING);
        }

        // Stage 3: Pitched Rim + Central Crown Dome
        int lastInset = floors >= 3 ? margin + 2 : margin;
        int roofMinX = lastInset - 1;
        int roofMaxX = w - lastInset;
        int roofMinZ = lastInset - 1;
        int roofMaxZ = l - lastInset;
        buildCorniceAndDomeRoof(c, roofMinX, roofMinZ, roofMaxX, roofMaxZ, curBaseY, s);
    }

    // ------------------------------------------------------------------------
    // 2) FORTRESS CASTLE (Corner Bastions, Double Curtain Walls, Battlements, Gatehouse)
    // ------------------------------------------------------------------------
    private static void composeCastle(DraftCanvas c, ArchitectureSpec s) {
        int w = s.width();
        int l = s.length();
        int wallH = Math.max(8, s.floorHeight() + 2);
        int turretR = 3;

        // Stage 1: Heavy Foundation Stone Apron & Cobble/Bricks Courtyard
        c.fillBox(0, 0, 0, w - 1, 1, l - 1, s.trimBlock(), BuildStage.FOUNDATION);
        for (int x = 3; x < w - 3; x++) {
            for (int z = 3; z < l - 3; z++) {
                c.set(x, 1, z, ((x + z) % 3 == 0) ? s.secondaryBlock() : "minecraft:stone_bricks", BuildStage.FOUNDATION);
            }
        }

        // Thick Outer Curtain Walls with Walkway & Crenellations
        for (int x = 2; x <= w - 3; x++) {
            for (int z = 2; z <= l - 3; z++) {
                boolean outer = x == 2 || x == w - 3 || z == 2 || z == l - 3;
                boolean inner = x == 4 || x == w - 5 || z == 4 || z == l - 5;
                boolean walkway = (x == 3 || x == w - 4 || z == 3 || z == l - 4);
                if (outer || inner) {
                    for (int y = 2; y < 2 + wallH; y++) {
                        boolean isGateOpening = (z <= 4 && Math.abs(x - (w / 2)) <= 2 && y <= 6);
                        if (isGateOpening) {
                            if (y == 6 && z == 2) {
                                c.set(x, y, z, "minecraft:iron_bars", BuildStage.DETAILS_AND_LIGHTING);
                            }
                            continue;
                        }
                        String mat = (y % 4 == 2) ? s.trimBlock() : s.primaryBlock();
                        c.set(x, y, z, mat, BuildStage.STRUCTURE);
                    }
                    // Battlements on outer edge
                    if (outer && (x + z) % 2 == 0) {
                        c.set(x, 2 + wallH, z, s.trimBlock(), BuildStage.ROOF_AND_ARCHES);
                    }
                }
                if (walkway) {
                    c.set(x, 1 + wallH, z, s.secondaryBlock(), BuildStage.STRUCTURE);
                }
            }
        }

        // Four Corner Bastion Towers
        int[][] corners = new int[][]{
                {3, 3}, {w - 4, 3}, {3, l - 4}, {w - 4, l - 4}
        };
        int towerH = wallH + 7;
        for (int[] corner : corners) {
            composeCylindricalTurret(c, corner[0], 2, corner[1], turretR, towerH, s);
        }

        // Central Inner Citadel Keep
        int keepW = Math.max(9, w / 2);
        int keepStartX = (w - keepW) / 2;
        int keepStartZ = (l - keepW) / 2;
        int keepH = wallH + 5;
        buildLayeredFacade(c, keepStartX, keepStartZ, keepStartX + keepW - 1, keepStartZ + keepW - 1, 2, keepH, s, true);
        buildCorniceAndDomeRoof(c, keepStartX - 1, keepStartZ - 1, keepStartX + keepW, keepStartZ + keepW, 2 + keepH, s);
    }

    // ------------------------------------------------------------------------
    // 3) GRAND MOSQUE (Riwaq Colonnade, Iwan Portal, Concentric Dome, Tall Minarets)
    // ------------------------------------------------------------------------
    private static void composeMosque(DraftCanvas c, ArchitectureSpec s) {
        int w = s.width();
        int l = s.length();
        int hallH = Math.max(8, s.floorHeight() + 2);
        int minX = 3, maxX = w - 4, minZ = 3, maxZ = l - 4;

        // Stage 1: Smooth Sandstone / Quartz Marble Base
        c.fillBox(0, 0, 0, w - 1, 0, l - 1, s.trimBlock(), BuildStage.FOUNDATION);
        c.fillBox(1, 1, 1, w - 2, 1, l - 2, "minecraft:smooth_quartz", BuildStage.FOUNDATION);
        // Geometric Prayer Carpet Motif inside
        for (int x = minX + 2; x <= maxX - 2; x++) {
            for (int z = minZ + 2; z <= maxZ - 2; z++) {
                String carpet = ((x + z) % 2 == 0) ? "minecraft:emerald_block" : "minecraft:green_wool";
                if (x == minX + 2 || x == maxX - 2 || z == minZ + 2 || z == maxZ - 2) {
                    carpet = "minecraft:gold_block";
                }
                c.set(x, 1, z, carpet, BuildStage.FOUNDATION);
            }
        }

        // Stage 2: Arched Walls & Interior Prayer Hall Columns
        buildLayeredFacade(c, minX, minZ, maxX, maxZ, 2, hallH, s, true);
        for (int x = minX + 4; x <= maxX - 4; x += 4) {
            for (int z = minZ + 4; z <= maxZ - 4; z += 4) {
                if (Math.abs(x - w / 2) <= 2 && Math.abs(z - l / 2) <= 2) continue; // Keep central dome sightline clear
                for (int y = 2; y < 2 + hallH; y++) {
                    c.set(x, y, z, "minecraft:quartz_pillar", BuildStage.STRUCTURE);
                }
                c.set(x, 2 + hallH - 2, z + 1, "minecraft:lantern[hanging=true]", BuildStage.DETAILS_AND_LIGHTING);
            }
        }

        // Stage 3: Flat Cornice + Grand Octagonal Drum + Concentric Golden/Copper Dome
        buildCorniceAndDomeRoof(c, minX - 1, minZ - 1, maxX + 1, maxZ + 1, 2 + hallH, s);

        // Twin Front Minarets with Balconies (Shurfa) and Golden Finials
        int minaretH = hallH + 14;
        composeMinaret(c, 2, 2, 2, minaretH, s);
        composeMinaret(c, w - 3, 2, 2, minaretH, s);
        composeMinaret(c, 2, 2, l - 3, minaretH - 2, s);
        composeMinaret(c, w - 3, 2, l - 3, minaretH - 2, s);
    }

    // ------------------------------------------------------------------------
    // 4) FUTURISTIC / MODERN SKYSCRAPER (Core, Curtain Glass, Setbacks, Spire)
    // ------------------------------------------------------------------------
    private static void composeSkyscraper(DraftCanvas c, ArchitectureSpec s) {
        int w = Math.min(27, Math.max(15, s.width()));
        int l = Math.min(27, Math.max(15, s.length()));
        int floors = Math.max(6, Math.min(18, s.floors()));
        int fh = Math.max(4, s.floorHeight());

        c.fillBox(0, 0, 0, w - 1, 1, l - 1, s.trimBlock(), BuildStage.FOUNDATION);
        int curY = 2;
        int inset = 0;

        for (int f = 0; f < floors; f++) {
            if (f == (floors * 2) / 3) inset = 2;
            int minX = 1 + inset;
            int maxX = w - 2 - inset;
            int minZ = 1 + inset;
            int maxZ = l - 2 - inset;

            // Floor plate & Sky-terrace on setback floor
            c.fillBox(minX, curY, minZ, maxX, curY, maxZ, s.secondaryBlock(), BuildStage.STRUCTURE);
            if (f == (floors * 2) / 3) {
                for (int x = 1; x <= w - 2; x++) {
                    c.set(x, curY + 1, 1, s.glassBlock(), BuildStage.DETAILS_AND_LIGHTING);
                    c.set(x, curY + 1, l - 2, s.glassBlock(), BuildStage.DETAILS_AND_LIGHTING);
                }
            }

            // Facade Glass Curtain Wall & Mullions
            for (int y = curY + 1; y < curY + fh; y++) {
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        boolean perimeter = x == minX || x == maxX || z == minZ || z == maxZ;
                        boolean corner = (x == minX || x == maxX) && (z == minZ || z == maxZ);
                        boolean mullion = ((x - minX) % 3 == 0 && (z == minZ || z == maxZ))
                                || ((z - minZ) % 3 == 0 && (x == minX || x == maxX));
                        boolean isLobbyDoor = f == 0 && z == minZ && Math.abs(x - w / 2) <= 1 && y <= curY + 3;
                        if (isLobbyDoor) continue;

                        if (corner) {
                            c.set(x, y, z, s.trimBlock(), BuildStage.STRUCTURE);
                        } else if (perimeter) {
                            c.set(x, y, z, mullion ? s.primaryBlock() : s.glassBlock(),
                                    mullion ? BuildStage.STRUCTURE : BuildStage.DETAILS_AND_LIGHTING);
                        }
                    }
                }
            }

            // Central structural elevator core + floor lighting
            int cx = w / 2;
            int cz = l / 2;
            for (int y = curY + 1; y < curY + fh; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean coreWall = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                        if (coreWall && !(dx == 0 && dz == -1 && y <= curY + 2)) {
                            c.set(cx + dx, y, cz + dz, s.trimBlock(), BuildStage.STRUCTURE);
                        }
                    }
                }
            }
            c.set(minX + 2, curY + fh - 1, minZ + 2, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
            c.set(maxX - 2, curY + fh - 1, maxZ - 2, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
            curY += fh;
        }

        // Crown Roof + Illuminated Spire
        int topMinX = 1 + inset, topMaxX = w - 2 - inset;
        int topMinZ = 1 + inset, topMaxZ = l - 2 - inset;
        c.fillBox(topMinX, curY, topMinZ, topMaxX, curY, topMaxZ, s.roofBlock(), BuildStage.ROOF_AND_ARCHES);
        int cx = w / 2, cz = l / 2;
        for (int y = curY + 1; y <= curY + 8; y++) {
            c.set(cx, y, cz, y >= curY + 6 ? "minecraft:sea_lantern" : s.trimBlock(), BuildStage.ROOF_AND_ARCHES);
        }
    }

    // ------------------------------------------------------------------------
    // 5) ARCHED TOWER
    // ------------------------------------------------------------------------
    private static void composeTower(DraftCanvas c, ArchitectureSpec s) {
        int maxRadius = Math.max(3, (Math.min(s.width(), s.length()) - 3) / 2);
        int r = Math.max(3, Math.min(7, maxRadius));
        int h = Math.max(16, Math.min(220, s.floors() * s.floorHeight()));
        composeCylindricalTurret(c, s.width() / 2, 0, s.length() / 2, r, h, s);
    }

    // ------------------------------------------------------------------------
    // 6) PARABOLIC ARCH BRIDGE
    // ------------------------------------------------------------------------
    private static void composeBridge(DraftCanvas c, ArchitectureSpec s) {
        int len = Math.max(25, s.width());
        int deckW = Math.max(9, Math.min(13, s.length()));
        int halfLen = len / 2;

        for (int x = 0; x < len; x++) {
            double norm = (x / (double) (len - 1)) * Math.PI;
            int archY = 2 + (int) Math.round(Math.sin(norm) * 5.0);
            int underArchY = Math.max(0, archY - 2);

            // End Abutments & Mid Piers
            boolean isPier = x <= 2 || x >= len - 3 || Math.abs(x - halfLen) == 7;
            if (isPier) {
                c.fillBox(x, 0, 0, x, archY, deckW - 1, s.trimBlock(), BuildStage.FOUNDATION);
            }

            for (int z = 0; z < deckW; z++) {
                boolean rim = z == 0 || z == deckW - 1;
                // Underside rib arches
                if (rim || z == deckW / 2) {
                    c.set(x, underArchY, z, s.trimBlock(), BuildStage.STRUCTURE);
                    c.set(x, archY - 1, z, s.secondaryBlock(), BuildStage.STRUCTURE);
                }
                // Roadway Deck
                String deckMat = (z == deckW / 2) ? s.secondaryBlock() : (rim ? s.trimBlock() : s.primaryBlock());
                c.set(x, archY, z, deckMat, BuildStage.STRUCTURE);

                // Stone Balustrades & Suspended Lanterns
                if (rim) {
                    c.set(x, archY + 1, z, "minecraft:stone_brick_wall", BuildStage.DETAILS_AND_LIGHTING);
                    if (x % 5 == 0) {
                        c.set(x, archY + 2, z, s.secondaryBlock(), BuildStage.DETAILS_AND_LIGHTING);
                        c.set(x, archY + 3, z, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------
    // 7) IMPERIAL STADIUM (Tiered Stands, Floodlight Towers, Marked Pitch)
    // ------------------------------------------------------------------------
    private static void composeStadium(DraftCanvas c, ArchitectureSpec s) {
        int w = Math.max(33, s.width());
        int l = Math.max(25, s.length());
        c.fillBox(0, 0, 0, w - 1, 0, l - 1, s.trimBlock(), BuildStage.FOUNDATION);

        // Pitch
        for (int x = 5; x < w - 5; x++) {
            for (int z = 5; z < l - 5; z++) {
                boolean line = x == 5 || x == w - 6 || z == 5 || z == l - 6 || x == w / 2;
                String mat = line ? "minecraft:white_concrete"
                        : ((x % 2 == 0) ? "minecraft:lime_concrete" : "minecraft:green_concrete");
                c.set(x, 1, z, mat, BuildStage.FOUNDATION);
            }
        }
        // Tiered Bleachers (4 stepped rows)
        for (int tier = 0; tier < 4; tier++) {
            int y = 2 + tier;
            int minX = 4 - tier, maxX = w - 5 + tier;
            int minZ = 4 - tier, maxZ = l - 5 + tier;
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (x == minX || x == maxX || z == minZ || z == maxZ) {
                        c.set(x, y, z, s.primaryBlock(), BuildStage.STRUCTURE);
                    }
                }
            }
        }
        // Four Corner Floodlight Pylons
        int[][] corners = {{1, 1}, {w - 2, 1}, {1, l - 2}, {w - 2, l - 2}};
        for (int[] p : corners) {
            for (int y = 1; y <= 11; y++) c.set(p[0], y, p[1], s.trimBlock(), BuildStage.ROOF_AND_ARCHES);
            c.fillBox(p[0] - 1, 12, p[1] - 1, p[0] + 1, 13, p[1] + 1, "minecraft:sea_lantern", BuildStage.DETAILS_AND_LIGHTING);
        }
    }

    // ------------------------------------------------------------------------
    // 8) ASTRONOMICAL DOME / ROTUNDA
    // ------------------------------------------------------------------------
    private static void composeGrandDome(DraftCanvas c, ArchitectureSpec s) {
        int r = Math.max(9, Math.min(18, Math.min(s.width(), s.length()) / 2 - 1));
        int cx = r + 1, cz = r + 1;
        c.fillBox(0, 0, 0, cx * 2, 0, cz * 2, s.trimBlock(), BuildStage.FOUNDATION);
        // Colonnade Drum Base (height 5)
        for (int angle = 0; angle < 360; angle += 18) {
            int px = (int) Math.round(cx + Math.cos(Math.toRadians(angle)) * r);
            int pz = (int) Math.round(cz + Math.sin(Math.toRadians(angle)) * r);
            for (int y = 1; y <= 5; y++) c.set(px, y, pz, s.secondaryBlock(), BuildStage.STRUCTURE);
        }
        // Tiered Dome Shell
        for (int x = -r; x <= r; x++) {
            for (int y = 0; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= r && d >= r - 1.35) {
                        boolean rib = (Math.abs(x) <= 1 || Math.abs(z) <= 1);
                        String mat = (y >= r - 1) ? "minecraft:gold_block" : (rib ? s.trimBlock() : s.roofBlock());
                        c.set(cx + x, 5 + y, cz + z, mat, BuildStage.ROOF_AND_ARCHES);
                    }
                }
            }
        }
        c.set(cx, 5 + r + 1, cz, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
    }

    // ------------------------------------------------------------------------
    // 9) STEPPED PYRAMID WITH ENTRANCE TEMPLE
    // ------------------------------------------------------------------------
    private static void composePyramid(DraftCanvas c, ArchitectureSpec s) {
        int size = Math.max(15, Math.min(41, Math.min(s.width(), s.length())));
        int h = (size / 2) + 1;
        c.fillBox(0, 0, 0, size - 1, 0, size - 1, s.trimBlock(), BuildStage.FOUNDATION);
        for (int y = 0; y < h; y++) {
            for (int x = y; x < size - y; x++) {
                for (int z = y; z < size - y; z++) {
                    boolean edge = x == y || x == size - 1 - y || z == y || z == size - 1 - y;
                    if (edge || y == h - 1) {
                        boolean portal = z == 0 && Math.abs(x - size / 2) <= 1 && y <= 3;
                        if (portal) continue;
                        String mat = (y == h - 1) ? "minecraft:gold_block"
                                : (y % 4 == 0 ? s.trimBlock() : s.primaryBlock());
                        c.set(x, 1 + y, z, mat, y > h / 2 ? BuildStage.ROOF_AND_ARCHES : BuildStage.STRUCTURE);
                    }
                }
            }
        }
        // Entrance Temple Pillars
        int mid = size / 2;
        for (int y = 1; y <= 4; y++) {
            c.set(mid - 2, y, 0, s.secondaryBlock(), BuildStage.STRUCTURE);
            c.set(mid + 2, y, 0, s.secondaryBlock(), BuildStage.STRUCTURE);
        }
        c.set(mid - 2, 5, 0, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
        c.set(mid + 2, 5, 0, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
    }

    // ------------------------------------------------------------------------
    // 10) GRAND BAZAAR / MARKET HALL
    // ------------------------------------------------------------------------
    private static void composeMarket(DraftCanvas c, ArchitectureSpec s) {
        int w = Math.max(19, s.width());
        int l = Math.max(15, s.length());
        c.fillBox(0, 0, 0, w - 1, 0, l - 1, "minecraft:stone_bricks", BuildStage.FOUNDATION);
        // Striped Awning Roof + Timber Pillars + Lantern Stalls
        for (int x = 2; x <= w - 3; x += 4) {
            for (int y = 1; y <= 5; y++) {
                c.set(x, y, 1, s.trimBlock(), BuildStage.STRUCTURE);
                c.set(x, y, l - 2, s.trimBlock(), BuildStage.STRUCTURE);
            }
        }
        for (int x = 1; x <= w - 2; x++) {
            for (int z = 1; z <= l - 2; z++) {
                int archLift = (int) Math.round(Math.sin((z / (double) (l - 1)) * Math.PI) * 3.0);
                String stripe = (x % 2 == 0) ? "minecraft:red_wool" : "minecraft:white_wool";
                c.set(x, 5 + archLift, z, stripe, BuildStage.ROOF_AND_ARCHES);
                if (x % 4 == 0 && (z == 2 || z == l - 3)) {
                    c.set(x, 4 + archLift, z, "minecraft:lantern[hanging=true]", BuildStage.DETAILS_AND_LIGHTING);
                }
            }
        }
    }

    // ========================================================================
    // Shared Architectural Craft Helpers (Layered Walls, Arches, Turrets, Domes)
    // ========================================================================
    private static void buildLayeredFacade(
            DraftCanvas c,
            int minX, int minZ, int maxX, int maxZ,
            int baseY, int fh,
            ArchitectureSpec s,
            boolean hasMainDoor
    ) {
        int midX = (minX + maxX) / 2;
        int midZ = (minZ + maxZ) / 2;

        for (int y = baseY; y < baseY + fh; y++) {
            boolean lintelRow = (y == baseY + fh - 1);
            boolean sillRow = (y == baseY + 1);
            boolean windowRow = (y >= baseY + 2 && y <= baseY + fh - 2);

            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    boolean onXEdge = (x == minX || x == maxX);
                    boolean onZEdge = (z == minZ || z == maxZ);
                    if (!onXEdge && !onZEdge) continue;

                    boolean corner = onXEdge && onZEdge;
                    boolean pillar = corner || ((onZEdge && Math.abs(x - minX) % 4 == 0)
                            || (onXEdge && Math.abs(z - minZ) % 4 == 0));

                    // Grand Arched Double Door Entrance on South face (z == minZ)
                    if (hasMainDoor && z == minZ && Math.abs(x - midX) <= 1 && y <= baseY + 3) {
                        if (y == baseY + 3 && Math.abs(x - midX) == 1) {
                            c.set(x, y, z, s.trimBlock(), BuildStage.ROOF_AND_ARCHES); // Arched corner spandrel
                        }
                        continue;
                    }

                    if (corner || pillar) {
                        c.set(x, y, z, s.secondaryBlock(), BuildStage.STRUCTURE);
                        // Exterior projecting buttress column on bottom half
                        if (corner && x > 0 && z > 0) {
                            int outX = x == minX ? x - 1 : x + 1;
                            int outZ = z == minZ ? z - 1 : z + 1;
                            if (y == baseY || y == baseY + fh - 1) {
                                c.set(outX, y, outZ, s.trimBlock(), BuildStage.STRUCTURE);
                            }
                        }
                    } else if (lintelRow) {
                        c.set(x, y, z, s.trimBlock(), BuildStage.STRUCTURE);
                    } else if (windowRow && ((onZEdge && Math.abs(x - minX) % 4 == 2)
                            || (onXEdge && Math.abs(z - minZ) % 4 == 2))) {
                        c.set(x, y, z, s.glassBlock(), BuildStage.DETAILS_AND_LIGHTING);
                    } else if (sillRow && ((onZEdge && Math.abs(x - minX) % 4 == 2)
                            || (onXEdge && Math.abs(z - minZ) % 4 == 2))) {
                        c.set(x, y, z, s.trimBlock(), BuildStage.DETAILS_AND_LIGHTING);
                    } else {
                        c.set(x, y, z, s.primaryBlock(), BuildStage.STRUCTURE);
                    }
                }
            }
        }

        // Torch / Lantern brackets flanking entrance
        if (hasMainDoor) {
            c.set(midX - 2, baseY + 2, minZ - 1, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
            c.set(midX + 2, baseY + 2, minZ - 1, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
            // Side arched exits for large halls
            if (maxZ - minZ >= 12) {
                for (int y = baseY; y <= baseY + 2; y++) {
                    c.clear(minX, y, midZ);
                    c.clear(maxX, y, midZ);
                }
            }
        }
    }

    private static void buildCorniceAndDomeRoof(
            DraftCanvas c,
            int minX, int minZ, int maxX, int maxZ,
            int baseY,
            ArchitectureSpec s
    ) {
        // Overhanging Cornice
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                c.set(x, baseY, z, (x == minX || x == maxX || z == minZ || z == maxZ)
                        ? s.trimBlock() : s.roofBlock(), BuildStage.ROOF_AND_ARCHES);
            }
        }
        // Stepped Hip Rim (2 levels)
        for (int step = 1; step <= 2; step++) {
            for (int x = minX + step; x <= maxX - step; x++) {
                for (int z = minZ + step; z <= maxZ - step; z++) {
                    if (x == minX + step || x == maxX - step || z == minZ + step || z == maxZ - step) {
                        c.set(x, baseY + step, z, s.roofBlock(), BuildStage.ROOF_AND_ARCHES);
                    }
                }
            }
        }
        // Central Crown Dome
        int cx = (minX + maxX) / 2;
        int cz = (minZ + maxZ) / 2;
        int domeR = Math.max(4, Math.min((maxX - minX) / 3, (maxZ - minZ) / 3));
        for (int x = -domeR; x <= domeR; x++) {
            for (int y = 0; y <= domeR; y++) {
                for (int z = -domeR; z <= domeR; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= domeR && d >= domeR - 1.35) {
                        boolean rib = Math.abs(x) == 0 || Math.abs(z) == 0;
                        c.set(cx + x, baseY + 2 + y, cz + z,
                                rib ? "minecraft:gold_block" : s.roofBlock(), BuildStage.ROOF_AND_ARCHES);
                    }
                }
            }
        }
        // Golden Finial Spire + Light Beacon
        c.set(cx, baseY + 2 + domeR + 1, cz, "minecraft:gold_block", BuildStage.ROOF_AND_ARCHES);
        c.set(cx, baseY + 2 + domeR + 2, cz, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
    }

    private static void composeCylindricalTurret(
            DraftCanvas c,
            int cx, int baseY, int cz,
            int r, int height,
            ArchitectureSpec s
    ) {
        for (int y = baseY; y < baseY + height; y++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double dist = Math.hypot(dx, dz);
                    if (dist <= r + 0.35 && dist >= r - 1.15) {
                        boolean window = (y % 5 == 3) && (Math.abs(dx) <= 0 || Math.abs(dz) <= 0);
                        String mat = window ? s.glassBlock()
                                : (y % 5 == 0 ? s.trimBlock() : s.primaryBlock());
                        c.set(cx + dx, y, cz + dz, mat,
                                window ? BuildStage.DETAILS_AND_LIGHTING : BuildStage.STRUCTURE);
                    }
                }
            }
        }
        // Conical / Crenellated Turret Crown
        for (int layer = 0; layer <= r + 1; layer++) {
            int cr = Math.max(0, r + 1 - layer);
            for (int dx = -cr; dx <= cr; dx++) {
                for (int dz = -cr; dz <= cr; dz++) {
                    if (Math.hypot(dx, dz) <= cr + 0.4) {
                        c.set(cx + dx, baseY + height + layer, cz + dz,
                                layer == r + 1 ? "minecraft:gold_block" : s.roofBlock(),
                                BuildStage.ROOF_AND_ARCHES);
                    }
                }
            }
        }
        c.set(cx, baseY + height + r + 2, cz, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
    }

    private static void composeMinaret(
            DraftCanvas c,
            int cx, int baseY, int cz,
            int height,
            ArchitectureSpec s
    ) {
        for (int y = baseY; y < baseY + height; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                    if (edge) {
                        c.set(cx + dx, y, cz + dz,
                                (y % 6 == 0) ? s.trimBlock() : s.secondaryBlock(), BuildStage.STRUCTURE);
                    }
                }
            }
            // Balcony (Shurfa) near upper third
            if (y == baseY + (height * 2) / 3) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                            c.set(cx + dx, y, cz + dz, s.trimBlock(), BuildStage.ROOF_AND_ARCHES);
                            c.set(cx + dx, y + 1, cz + dz, "minecraft:stone_brick_wall", BuildStage.DETAILS_AND_LIGHTING);
                        }
                    }
                }
            }
        }
        c.fillBox(cx - 1, baseY + height, cz - 1, cx + 1, baseY + height, cz + 1, s.roofBlock(), BuildStage.ROOF_AND_ARCHES);
        c.set(cx, baseY + height + 1, cz, "minecraft:gold_block", BuildStage.ROOF_AND_ARCHES);
        c.set(cx, baseY + height + 2, cz, s.lightBlock(), BuildStage.DETAILS_AND_LIGHTING);
    }
}
