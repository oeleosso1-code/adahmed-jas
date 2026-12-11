package com.royalempire.ronan.architect;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.royalempire.ronan.architect.BuildModels.ArchitecturalStyle;
import com.royalempire.ronan.architect.BuildModels.ArchitectureSpec;
import com.royalempire.ronan.architect.BuildModels.StructureType;
import com.royalempire.ronan.core.RonanConfig;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Dual-Key OpenAI Director running on Java 25 Virtual Threads.
 * Reads RONAN_OPENAI_PRIMARY_KEY and RONAN_OPENAI_SECONDARY_KEY exclusively
 * from System.getenv() with automatic failover on rate limits or auth errors.
 */
public final class OpenAiDirector {

    private static final URI OPENAI_CHAT_URI = URI.create("https://api.openai.com/v1/chat/completions");

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final HttpClient http;

    public OpenAiDirector(JavaPlugin plugin, RonanConfig config, HttpClient http) {
        this.plugin = plugin;
        this.config = config;
        this.http = http;
    }

    public String maskKey(String envName) {
        String value = System.getenv(envName);
        return value == null || value.isBlank() ? "غير مضبوط" : "مضبوط عبر متغير بيئة (مخفي)";
    }

    public boolean isKeyConfigured(int index) {
        String env = index == 2 ? "RONAN_OPENAI_SECONDARY_KEY" : "RONAN_OPENAI_PRIMARY_KEY";
        String val = System.getenv(env);
        return val != null && !val.isBlank();
    }

    public String activeKeyLabel() {
        return config.activeKeyIndex() == 2 ? "المفتاح الثاني (Secondary)" : "المفتاح الأول (Primary)";
    }

    public String getKeyByIndex(int index) {
        String env = index == 2 ? "RONAN_OPENAI_SECONDARY_KEY" : "RONAN_OPENAI_PRIMARY_KEY";
        String key = System.getenv(env);
        return key == null ? "" : key.trim();
    }

    /**
     * Translates any Arabic/English build description into concise English Modrinth/GitHub search terms.
     */
    public String normalizeSearchQuery(String prompt) {
        String clean = prompt == null ? "" : prompt.trim();
        if (!config.isAiEnabled()) return fallbackTranslateQuery(clean);
        String system = "Convert the user's Minecraft architecture request into one concise English search query (2-5 keywords) for a downloadable Minecraft .schem or .litematic schematic. Return ONLY keywords.";
        try {
            String reply = sendCompletionWithFailover(system, clean, 60);
            String normalized = reply.replaceAll("[\\r\\n]+", " ").replaceAll("https?://\\S+", "").trim();
            return normalized.isBlank() ? fallbackTranslateQuery(clean)
                    : normalized.substring(0, Math.min(90, normalized.length()));
        } catch (Exception ex) {
            return fallbackTranslateQuery(clean);
        }
    }

    /**
     * Asks OpenAI for structured JSON architectural parameters, merging cleanly with
     * SemanticPromptParser and validating every block ID against Paper's Material registry.
     */
    public ArchitectureSpec planArchitecture(String prompt) {
        ArchitectureSpec base = SemanticPromptParser.parse(prompt);
        if (!config.isAiEnabled() || (!isKeyConfigured(1) && !isKeyConfigured(2))) {
            return base;
        }
        String system = """
                You are a master Minecraft architect AI for Paper 26.3.
                Respond strictly with a single JSON object (no markdown fences) matching:
                {"type":"PALACE|CASTLE|MOSQUE|SKYSCRAPER|TOWER|BRIDGE|STADIUM|DOME|PYRAMID|VILLA|MARKET",
                 "style":"ROYAL|ISLAMIC|GOTHIC|MODERN|FUTURISTIC",
                 "width":25,"length":25,"floors":3,"floorHeight":6,
                 "primaryBlock":"minecraft:smooth_quartz","secondaryBlock":"minecraft:quartz_bricks",
                 "trimBlock":"minecraft:polished_deepslate","roofBlock":"minecraft:dark_prismarine",
                 "glassBlock":"minecraft:light_blue_stained_glass_pane","lightBlock":"minecraft:lantern",
                 "courtyard":true,"spires":true,"colonnade":true}
                Keep dimensions between 11 and 72 (odd preferred), floors 1..20. Only real solid non-container Minecraft blocks.
                """;
        try {
            String raw = sendCompletionWithFailover(system, prompt, 240);
            String jsonText = extractJsonObject(raw);
            JsonObject obj = JsonParser.parseString(jsonText).getAsJsonObject();

            StructureType type = parseEnum(StructureType.class, str(obj, "type"), base.type());
            ArchitecturalStyle style = parseEnum(ArchitecturalStyle.class, str(obj, "style"), base.style());
            int w = oddClamp(num(obj, "width", base.width()), 11, 75);
            int l = oddClamp(num(obj, "length", base.length()), 11, 75);
            int floors = Math.max(1, Math.min(24, num(obj, "floors", base.floors())));
            int fh = Math.max(4, Math.min(14, num(obj, "floorHeight", base.floorHeight())));

            String primary = safeBlock(str(obj, "primaryBlock"), base.primaryBlock());
            String secondary = safeBlock(str(obj, "secondaryBlock"), base.secondaryBlock());
            String trim = safeBlock(str(obj, "trimBlock"), base.trimBlock());
            String roof = safeBlock(str(obj, "roofBlock"), base.roofBlock());
            String glass = safeBlock(str(obj, "glassBlock"), base.glassBlock());
            String light = safeBlock(str(obj, "lightBlock"), base.lightBlock());

            boolean courtyard = bool(obj, "courtyard", base.courtyard());
            boolean spires = bool(obj, "spires", base.minaretsOrSpires());
            boolean colonnade = bool(obj, "colonnade", base.colonnade());

            return new ArchitectureSpec(
                    type, style, base.title(), w, l, floors, fh,
                    primary, secondary, trim, roof, glass, light,
                    courtyard, spires, colonnade
            );
        } catch (Exception ex) {
            plugin.getLogger().fine("OpenAI architecture spec fallback to local parser: " + ex.getMessage());
            return base;
        }
    }

    public String analyzeServerHealth(String summaryText) throws IOException {
        String system = "أنت RONAN الحارس الأمني الذكي لسيرفر Minecraft Paper 26.3 Java+Bedrock. حلّل الملخص بثلاث نقاط عربية دقيقة وقصيرة دون إصدار أحكام تلقائية.";
        return sendCompletionWithFailover(system, summaryText, 240);
    }

    private String sendCompletionWithFailover(String systemPrompt, String userPrompt, int maxTokens) throws IOException {
        int preferred = config.activeKeyIndex();
        int fallback = preferred == 1 ? 2 : 1;
        String firstKey = getKeyByIndex(preferred);
        String secondKey = config.autoKeyFailover() ? getKeyByIndex(fallback) : "";

        IOException lastError = null;
        if (!firstKey.isBlank()) {
            try {
                return callOpenAi(firstKey, systemPrompt, userPrompt, maxTokens);
            } catch (IOException ex) {
                lastError = ex;
                plugin.getLogger().warning("Primary OpenAI key #" + preferred + " failed: " + ex.getMessage());
            }
        }
        if (!secondKey.isBlank()) {
            try {
                String result = callOpenAi(secondKey, systemPrompt, userPrompt, maxTokens);
                plugin.getLogger().info("OpenAI failover succeeded using key #" + fallback);
                return result;
            } catch (IOException ex) {
                lastError = ex;
            }
        }
        throw lastError != null ? lastError : new IOException("لا يوجد مفتاح OpenAI مضبوط في متغيرات البيئة.");
    }

    private String callOpenAi(String apiKey, String systemPrompt, String userPrompt, int maxTokens) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("model", config.aiModel());
        body.addProperty("max_completion_tokens", maxTokens);

        JsonArray messages = new JsonArray();
        JsonObject sys = new JsonObject();
        sys.addProperty("role", "system");
        sys.addProperty("content", systemPrompt);
        messages.add(sys);

        JsonObject usr = new JsonObject();
        usr.addProperty("role", "user");
        usr.addProperty("content", userPrompt);
        messages.add(usr);
        body.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder(OPENAI_CHAT_URI)
                .timeout(Duration.ofSeconds(22))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("OpenAI HTTP " + response.statusCode());
            }
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonArray choices = json.getAsJsonArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IOException("Empty OpenAI choices");
            }
            return choices.get(0).getAsJsonObject()
                    .getAsJsonObject("message")
                    .get("content").getAsString().trim();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("OpenAI call interrupted", ex);
        }
    }

    private static String fallbackTranslateQuery(String prompt) {
        return prompt.toLowerCase(Locale.ROOT)
                .replace("ناطحة سحاب", "skyscraper")
                .replace("برج", "tower")
                .replace("قصر", "palace")
                .replace("قلعة", "castle")
                .replace("مسجد", "mosque")
                .replace("قبة", "dome")
                .replace("جسر", "bridge")
                .replace("ملعب", "stadium")
                .replace("هرم", "pyramid")
                .replace("سوق", "market")
                .replace("فيلا", "modern villa")
                .replace("حديث", "modern")
                .replace("ملكي", "royal");
    }

    private static String extractJsonObject(String raw) {
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return raw.substring(start, end + 1);
        }
        return raw;
    }

    private static String safeBlock(String id, String fallback) {
        if (id == null || id.isBlank()) return fallback;
        String clean = id.trim().toLowerCase(Locale.ROOT);
        if (!clean.startsWith("minecraft:")) clean = "minecraft:" + clean;
        String keyPart = clean.substring("minecraft:".length());
        int bracket = keyPart.indexOf('[');
        if (bracket >= 0) keyPart = keyPart.substring(0, bracket);
        Material mat = Material.matchMaterial(keyPart);
        if (mat == null || !mat.isBlock() || mat.isAir()) return fallback;
        return clean;
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> enumType, String raw, E fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private static String str(JsonObject obj, String key) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsString() : "";
    }

    private static int num(JsonObject obj, String key, int fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsInt() : fallback;
    }

    private static boolean bool(JsonObject obj, String key, boolean fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsBoolean() : fallback;
    }

    private static int oddClamp(int v, int min, int max) {
        int clamped = Math.max(min, Math.min(max, v));
        return clamped % 2 == 0 ? clamped + 1 : clamped;
    }
}
