package com.royalempire.ronan.architect;

import com.royalempire.ronan.architect.BuildModels.ArchitecturalStyle;
import com.royalempire.ronan.architect.BuildModels.ArchitectureSpec;
import com.royalempire.ronan.architect.BuildModels.StructureType;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bilingual Arabic + English Semantic Prompt Parser.
 * Extracts structure archetype, architectural style, materials, dimensions,
 * and floor count from natural language prompts.
 */
public final class SemanticPromptParser {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b(\\d{1,3})\\b");
    private static final Pattern DIMS_PATTERN = Pattern.compile("(\\d{2,3})\\s*[xX×*]\\s*(\\d{2,3})");
    private static final Pattern FLOORS_PATTERN = Pattern.compile("(\\d{1,2})\\s*(?:طابق|طوابق|أدوار|دور|floor|floors|stories|story)");

    private SemanticPromptParser() {}

    public static ArchitectureSpec parse(String rawPrompt) {
        String text = rawPrompt == null ? "" : rawPrompt.trim();
        String lower = text.toLowerCase(Locale.ROOT);

        StructureType type = detectType(lower);
        ArchitecturalStyle style = detectStyle(lower, type);

        int[] defaultDims = defaultDimensions(type);
        int width = defaultDims[0];
        int length = defaultDims[1];
        int floors = defaultDims[2];
        int floorHeight = defaultDims[3];

        Matcher dimMatcher = DIMS_PATTERN.matcher(lower);
        if (dimMatcher.find()) {
            width = clamp(Integer.parseInt(dimMatcher.group(1)), 9, 96);
            length = clamp(Integer.parseInt(dimMatcher.group(2)), 9, 96);
        } else {
            Matcher numMatcher = NUMBER_PATTERN.matcher(lower);
            if (numMatcher.find()) {
                int n = Integer.parseInt(numMatcher.group(1));
                if (type == StructureType.SKYSCRAPER || type == StructureType.TOWER) {
                    floors = clamp(n > 15 ? Math.max(4, n / 4) : n, 3, 24);
                } else {
                    int sized = clamp(n, 11, 72);
                    width = sized;
                    length = sized;
                }
            }
        }

        Matcher floorsMatcher = FLOORS_PATTERN.matcher(lower);
        if (floorsMatcher.find()) {
            floors = clamp(Integer.parseInt(floorsMatcher.group(1)), 1, 24);
        } else {
            if (containsAny(lower, "ضخم", "عملاق", "كبير", "أسطوري", "اسطوري", "grand", "massive", "huge", "epic", "imperial")) {
                width = Math.min(84, (int) Math.round(width * 1.35));
                length = Math.min(84, (int) Math.round(length * 1.35));
                floors = Math.min(20, floors + (type == StructureType.SKYSCRAPER ? 4 : 1));
            } else if (containsAny(lower, "صغير", "بسيط", "compact", "small", "cozy")) {
                width = Math.max(9, (int) Math.round(width * 0.75));
                length = Math.max(9, (int) Math.round(length * 0.75));
            }
        }

        // Ensure odd symmetry for clean arches, gates, and domes
        if (width % 2 == 0) width++;
        if (length % 2 == 0) length++;

        MaterialPalette palette = resolvePalette(lower, style, type);
        boolean courtyard = type == StructureType.PALACE || type == StructureType.MOSQUE || type == StructureType.CASTLE || containsAny(lower, "فناء", "ساحة", "courtyard");
        boolean spires = type == StructureType.MOSQUE || type == StructureType.CASTLE || type == StructureType.PALACE || containsAny(lower, "مئذنة", "أبراج", "برج", "minaret", "spire", "turret");
        boolean colonnade = type == StructureType.PALACE || type == StructureType.MOSQUE || type == StructureType.VILLA || containsAny(lower, "أعمدة", "رواق", "colonnade", "pillar");

        String title = buildArabicTitle(type, style, width, length);
        return new ArchitectureSpec(
                type, style, title,
                width, length, floors, floorHeight,
                palette.primary, palette.secondary, palette.trim, palette.roof, palette.glass, palette.light,
                courtyard, spires, colonnade
        );
    }

    private static StructureType detectType(String lower) {
        if (containsAny(lower, "مسجد", "جامع", "mosque")) return StructureType.MOSQUE;
        if (containsAny(lower, "قلعة", "حصن", "castle", "citadel", "fortress")) return StructureType.CASTLE;
        if (containsAny(lower, "قصر", "palace", "chateau")) return StructureType.PALACE;
        if (containsAny(lower, "ناطحة", "skyscraper", "highrise", "high-rise")) return StructureType.SKYSCRAPER;
        if (containsAny(lower, "جسر", "كوبري", "bridge", "viaduct")) return StructureType.BRIDGE;
        if (containsAny(lower, "ملعب", "استاد", "stadium", "arena")) return StructureType.STADIUM;
        if (containsAny(lower, "هرم", "pyramid")) return StructureType.PYRAMID;
        if (containsAny(lower, "قبة", "مرصد", "dome", "rotunda")) return StructureType.DOME;
        if (containsAny(lower, "برج", "منارة", "tower", "watchtower", "spire")) return StructureType.TOWER;
        if (containsAny(lower, "سوق", "بازار", "متجر", "market", "bazaar", "hall")) return StructureType.MARKET;
        if (containsAny(lower, "فيلا", "منزل", "بيت", "villa", "mansion", "house")) return StructureType.VILLA;
        return StructureType.PALACE;
    }

    private static ArchitecturalStyle detectStyle(String lower, StructureType type) {
        if (containsAny(lower, "إسلامي", "اسلامي", "أندلسي", "islamic", "arabian", "moorish") || type == StructureType.MOSQUE) {
            return ArchitecturalStyle.ISLAMIC;
        }
        if (containsAny(lower, "قوطي", "قروسطي", "حجري", "gothic", "medieval") || type == StructureType.CASTLE) {
            return ArchitecturalStyle.GOTHIC;
        }
        if (containsAny(lower, "مستقبلي", "سايبر", "فضائي", "futuristic", "sci-fi", "cyber")) {
            return ArchitecturalStyle.FUTURISTIC;
        }
        if (containsAny(lower, "حديث", "عصري", "مودرن", "modern", "glass") || type == StructureType.SKYSCRAPER || type == StructureType.VILLA) {
            return ArchitecturalStyle.MODERN;
        }
        return ArchitecturalStyle.ROYAL;
    }

    private static int[] defaultDimensions(StructureType type) {
        return switch (type) {
            case PALACE -> new int[]{29, 25, 3, 6};
            case CASTLE -> new int[]{31, 31, 2, 7};
            case MOSQUE -> new int[]{29, 29, 2, 7};
            case SKYSCRAPER -> new int[]{19, 19, 10, 5};
            case TOWER -> new int[]{13, 13, 6, 5};
            case BRIDGE -> new int[]{35, 11, 1, 6};
            case STADIUM -> new int[]{37, 29, 2, 5};
            case DOME -> new int[]{25, 25, 1, 12};
            case PYRAMID -> new int[]{29, 29, 1, 14};
            case VILLA -> new int[]{21, 17, 2, 5};
            case MARKET -> new int[]{25, 19, 1, 6};
        };
    }

    private record MaterialPalette(String primary, String secondary, String trim, String roof, String glass, String light) {}

    private static MaterialPalette resolvePalette(String lower, ArchitecturalStyle style, StructureType type) {
        String primary = switch (style) {
            case ISLAMIC -> "minecraft:smooth_sandstone";
            case GOTHIC -> "minecraft:stone_bricks";
            case MODERN -> "minecraft:white_concrete";
            case FUTURISTIC -> "minecraft:polished_deepslate";
            case ROYAL -> "minecraft:smooth_quartz";
        };
        String secondary = switch (style) {
            case ISLAMIC -> "minecraft:chiseled_sandstone";
            case GOTHIC -> "minecraft:cracked_stone_bricks";
            case MODERN -> "minecraft:light_gray_concrete";
            case FUTURISTIC -> "minecraft:cyan_terracotta";
            case ROYAL -> "minecraft:quartz_pillar";
        };
        String trim = switch (style) {
            case ISLAMIC -> "minecraft:gold_block";
            case GOTHIC -> "minecraft:deepslate_bricks";
            case MODERN -> "minecraft:dark_oak_planks";
            case FUTURISTIC -> "minecraft:sea_lantern";
            case ROYAL -> "minecraft:polished_deepslate";
        };
        String roof = switch (style) {
            case ISLAMIC -> "minecraft:oxidized_copper";
            case GOTHIC -> "minecraft:deepslate_tile_stairs";
            case MODERN -> "minecraft:smooth_stone_slab";
            case FUTURISTIC -> "minecraft:blackstone";
            case ROYAL -> "minecraft:dark_prismarine";
        };
        String glass = switch (style) {
            case ISLAMIC -> "minecraft:yellow_stained_glass_pane";
            case GOTHIC -> "minecraft:purple_stained_glass_pane";
            case MODERN -> "minecraft:light_blue_stained_glass_pane";
            case FUTURISTIC -> "minecraft:cyan_stained_glass_pane";
            case ROYAL -> "minecraft:blue_stained_glass_pane";
        };

        String light = (style == ArchitecturalStyle.FUTURISTIC || style == ArchitecturalStyle.MODERN)
                ? "minecraft:sea_lantern"
                : "minecraft:lantern";

        // Explicit material overrides from prompt
        if (containsAny(lower, "ذهب", "ذهبي", "gold")) trim = "minecraft:gold_block";
        if (containsAny(lower, "دايموند", "ألماس", "الماس", "diamond")) trim = "minecraft:diamond_block";
        if (containsAny(lower, "زمرد", "emerald")) roof = "minecraft:emerald_block";
        if (containsAny(lower, "رخام", "كوارتز", "marble", "quartz")) {
            primary = "minecraft:smooth_quartz";
            secondary = "minecraft:quartz_bricks";
        }
        if (containsAny(lower, "رملي", "sandstone")) primary = "minecraft:smooth_sandstone";
        if (containsAny(lower, "أحمر", "red", "crimson", "nether")) roof = "minecraft:red_nether_bricks";
        if (containsAny(lower, "أوبسيديان", "أسود", "blackstone", "deepslate")) {
            primary = "minecraft:polished_blackstone_bricks";
            trim = "minecraft:gilded_blackstone";
        }
        if (containsAny(lower, "خشب", "wood", "oak", "sakura", "ساكورا", "وردي", "cherry")) {
            boolean cherry = containsAny(lower, "ساكورا", "وردي", "cherry");
            primary = cherry ? "minecraft:cherry_planks" : "minecraft:oak_planks";
            secondary = cherry ? "minecraft:stripped_cherry_log" : "minecraft:stripped_oak_log";
            roof = cherry ? "minecraft:cherry_stairs" : "minecraft:spruce_stairs";
        }
        if (containsAny(lower, "معدني", "نحاس", "copper")) roof = "minecraft:cut_copper";
        if (type == StructureType.SKYSCRAPER && style == ArchitecturalStyle.MODERN) {
            glass = "minecraft:light_blue_stained_glass";
        }

        return new MaterialPalette(primary, secondary, trim, roof, glass, light);
    }

    private static String buildArabicTitle(StructureType type, ArchitecturalStyle style, int w, int l) {
        String typeAr = switch (type) {
            case PALACE -> "قصر";
            case CASTLE -> "قلعة";
            case MOSQUE -> "مسجد جامع";
            case SKYSCRAPER -> "ناطحة سحاب";
            case TOWER -> "برج مراقبة";
            case BRIDGE -> "جسر قوسي";
            case STADIUM -> "ملعب إمبراطوري";
            case DOME -> "قبة فلكية";
            case PYRAMID -> "هرم مدرّج";
            case VILLA -> "فيلا فاخرة";
            case MARKET -> "سوق مركزي";
        };
        String styleAr = switch (style) {
            case ROYAL -> "ملكي";
            case ISLAMIC -> "إسلامي";
            case GOTHIC -> "قوطي";
            case MODERN -> "حديث";
            case FUTURISTIC -> "مستقبلي";
        };
        return typeAr + " " + styleAr + " (" + w + "×" + l + ")";
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
