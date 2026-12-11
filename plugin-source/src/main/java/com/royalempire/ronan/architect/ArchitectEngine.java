package com.royalempire.ronan.architect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.royalempire.ronan.architect.BuildModels.ArchitectureSpec;
import com.royalempire.ronan.architect.BuildModels.BlueprintData;
import com.royalempire.ronan.architect.BuildModels.BuildOrigin;
import com.royalempire.ronan.architect.BuildModels.BuildStage;
import com.royalempire.ronan.architect.BuildModels.CompiledBlueprint;
import com.royalempire.ronan.architect.BuildModels.LocalVoxel;
import com.royalempire.ronan.architect.BuildModels.PendingPreview;
import com.royalempire.ronan.architect.BuildModels.PreparedStilt;
import com.royalempire.ronan.architect.BuildModels.SpatialOptions;
import com.royalempire.ronan.core.RonanConfig;
import com.royalempire.ronan.security.SecurityGuard;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * RONAN v18.0 Master Architect Engine:
 * - Java 25 Virtual Threads for OpenAI planning, online search, download, NBT/VarInt parsing & spatial compile
 * - Supports Sponge Schematic v2/v3 (.schem), Litematica (.litematic), and Multi-Layer Procedural AI Architecture
 * - Automatic player-yaw Rotation/Mirroring, Terrain Ground-Snapping & Downward Pillars
 * - 3D Particle Wireframe Preview (/ronan confirm | --now)
 * - 4-Stage Chunk-Sorted Placement with Async Chunk Lookahead, Dynamic TPS/MSPT Budget, BossBar Telemetry & GZIP .rundo Undo
 */
public final class ArchitectEngine {

    private record PendingBuild(
            UUID ownerId,
            String ownerName,
            String worldName,
            int originX,
            int originY,
            int originZ,
            int rotationDegrees,
            boolean mirrorX,
            boolean replaceExisting,
            boolean turboMode,
            CompiledBlueprint blueprint,
            List<PreparedStilt> stilts
    ) {}

    private static final class BuildJob {
        final PendingBuild pending;
        final World world;
        final BlockData[] palette;
        final List<StiltCell> stiltCells;
        final Path undoFile;
        final DataOutputStream undo;
        int stiltIndex;
        int index;
        boolean warnedSlow;
        boolean chunkRequestPending;
        int ticketedChunkX = Integer.MIN_VALUE;
        int ticketedChunkZ = Integer.MIN_VALUE;
        int prefetchedChunkX = Integer.MIN_VALUE;
        int prefetchedChunkZ = Integer.MIN_VALUE;
        byte lastStageOrder = 0;

        BuildJob(PendingBuild pending, World world, BlockData[] palette, List<StiltCell> stiltCells,
                 Path undoFile, DataOutputStream undo, int index, int stiltIndex) {
            this.pending = pending;
            this.world = world;
            this.palette = palette;
            this.stiltCells = stiltCells;
            this.undoFile = undoFile;
            this.undo = undo;
            this.index = index;
            this.stiltIndex = stiltIndex;
        }
    }

    private record StiltCell(int x, int y, int z, BlockData data) {}

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final SecurityGuard security;
    private final ExecutorService virtualExecutor;
    private final HttpClient http;
    private final OpenAiDirector openAiDirector;
    private final PreviewSession previewSession;

    private final Path schematicsDir;
    private final Path undoDir;
    private final Path stateFile;
    private final Deque<PendingBuild> queue = new ArrayDeque<>();
    private final AtomicInteger outstandingLoads = new AtomicInteger();

    private BuildJob activeJob;
    private BukkitTask buildTask;
    private BossBar bossBar;
    private boolean turboEnabled;
    private volatile boolean closed;
    private String pausedDescription = "";

    public ArchitectEngine(
            JavaPlugin plugin,
            RonanConfig config,
            SecurityGuard security,
            ExecutorService virtualExecutor
    ) {
        this.plugin = plugin;
        this.config = config;
        this.security = security;
        this.virtualExecutor = virtualExecutor;
        this.http = HttpClient.newBuilder()
                .executor(virtualExecutor)
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        this.openAiDirector = new OpenAiDirector(plugin, config, http);
        this.previewSession = new PreviewSession(plugin);
        this.turboEnabled = config.turboModeDefault();

        Path root = plugin.getDataFolder().toPath();
        this.schematicsDir = root.resolve("schematics");
        this.undoDir = root.resolve("undo");
        this.stateFile = root.resolve("active-build.properties");
        try {
            Files.createDirectories(schematicsDir);
            Files.createDirectories(undoDir);
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not initialize architect folders: " + ex.getMessage());
        }
    }

    public OpenAiDirector openAiDirector() {
        return openAiDirector;
    }

    public PreviewSession previewSession() {
        return previewSession;
    }

    public boolean isBuildBusy() {
        return activeJob != null || !queue.isEmpty() || outstandingLoads.get() > 0;
    }

    public boolean toggleTurbo() {
        turboEnabled = !turboEnabled;
        return turboEnabled;
    }

    public void enable() {
        previewSession.startRenderer();
        if (!config.isArchitectEnabled()) return;
        Bukkit.getScheduler().runTaskLater(plugin, this::tryResumeSavedBuild, 40L);
    }

    public void shutdown() {
        closed = true;
        previewSession.shutdown();
        if (buildTask != null) {
            buildTask.cancel();
            buildTask = null;
        }
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
        if (activeJob != null) {
            flushAndClose(activeJob);
            releaseBuildChunkTicket(activeJob);
            saveActiveState(activeJob);
            plugin.getLogger().warning("Paused active build " + activeJob.pending.blueprint().displayName()
                    + " at block " + activeJob.index + " for safe resume.");
            activeJob = null;
        }
    }

    // =========================================================================
    // 1. Bilingual AI & Procedural Building + 3D Particle Preview Gate
    // =========================================================================
    public void startAiOrProceduralBuild(Player player, String prompt, boolean useOpenAi, SpatialOptions options) {
        if (!config.isArchitectEnabled()) {
            player.sendMessage("§cنظام البناء المعماري معطّل في config.yml.");
            return;
        }
        String clean = prompt == null ? "" : prompt.trim();
        if (clean.length() < 2 || clean.length() > 160) {
            player.sendMessage("§cأدخل وصفاً معمارياً بين 2 و160 حرفاً.");
            return;
        }
        if (queue.size() + outstandingLoads.get() + (activeJob == null ? 0 : 1) >= config.maxQueue()) {
            player.sendMessage("§cطابور البناء ممتلئ حالياً. انتظر انتهاء المشروع الحالي.");
            return;
        }

        int rotDeg = options.autoRotateToPlayer()
                ? SpatialTransform.snapYawToRotationDegrees(player.getLocation().getYaw())
                : SpatialTransform.normalizeDeg(options.rotationDegrees());
        Location anchorLoc = player.getLocation().clone();
        String worldName = player.getWorld().getName();
        UUID ownerId = player.getUniqueId();
        String ownerName = player.getName();

        outstandingLoads.incrementAndGet();
        player.sendMessage(useOpenAi
                ? "§d§l[RONAN AI] §eجاري هندسة المخطط متعدد الطبقات عبر الذكاء الاصطناعي والخيوط الافتراضية..."
                : "§d§l[المهندس المعماري] §eجاري تركيب التصميم المعماري متعدد الطبقات...");

        virtualExecutor.execute(() -> {
            try {
                ArchitectureSpec spec = useOpenAi
                        ? openAiDirector.planArchitecture(clean)
                        : SemanticPromptParser.parse(clean);

                boolean swapAxes = (rotDeg == 90 || rotDeg == 270);
                int rotW = swapAxes ? spec.length() : spec.width();
                int rotL = swapAxes ? spec.width() : spec.length();
                int[] originXZ = SpatialTransform.computeAnchorOrigin(anchorLoc, rotW, rotL);

                SpatialOptions effectiveOpts = new SpatialOptions(
                        rotDeg, false, options.mirrorX(),
                        options.snapToTerrain(), options.buildFoundationPillars(),
                        options.replaceExisting(), options.skipPreview(), options.turboRequested()
                );

                CompiledBlueprint compiled = ArchitecturalComposer.compose(
                        spec, clean, effectiveOpts, originXZ[0], originXZ[2]);

                Bukkit.getScheduler().runTask(plugin, () -> {
                    outstandingLoads.decrementAndGet();
                    Player online = Bukkit.getPlayer(ownerId);
                    if (online == null || !online.isOnline() || closed) return;
                    stageCompiledBuildForPlayer(online, worldName, originXZ[0], originXZ[1], originXZ[2], effectiveOpts, compiled);
                });
            } catch (Exception ex) {
                outstandingLoads.decrementAndGet();
                sendAsync(ownerId, "§cفشل توليد التصميم المعماري: " + safeMessage(ex));
            }
        });
    }

    public void buildSelectionShape(Player player, Location pos1, Location pos2, String shape, Material mat, boolean hollow) {
        if (pos1 == null || pos2 == null || !pos1.getWorld().equals(pos2.getWorld())) {
            player.sendMessage("§cحدد Pos1 وPos2 داخل العالم نفسه أولاً.");
            return;
        }
        if (!security.isSafeProceduralMaterial(mat)) {
            player.sendMessage("§cهذه المادة محظورة أو خطرة للبناء التلقائي.");
            return;
        }
        int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
        int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
        int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
        int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
        int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());

        int w = (maxX - minX) + 1;
        int h = (maxY - minY) + 1;
        int l = (maxZ - minZ) + 1;
        if (w > 128 || h > 128 || l > 128 || (long) w * h * l > 250_000L) {
            player.sendMessage("§cحجم التحديد يتجاوز الحد الآمن (128×128×128).");
            return;
        }

        double cx = (w - 1) / 2.0, cy = (h - 1) / 2.0, cz = (l - 1) / 2.0;
        double rx = Math.max(0.5, cx), ry = Math.max(0.5, cy), rz = Math.max(0.5, cz);
        String blockState = "minecraft:" + mat.name().toLowerCase(Locale.ROOT);
        List<LocalVoxel> voxels = new ArrayList<>();

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < l; z++) {
                    double nx = (x - cx) / rx, ny = (y - cy) / ry, nz = (z - cz) / rz;
                    double radial = Math.hypot(nx, nz);
                    boolean wall = x == 0 || x == w - 1 || z == 0 || z == l - 1;
                    boolean outer = wall || y == 0 || y == h - 1;
                    boolean place = switch (shape) {
                        case "set" -> true;
                        case "walls" -> wall;
                        case "hollow" -> outer;
                        case "floor" -> y == 0;
                        case "sphere" -> {
                            double d = nx * nx + ny * ny + nz * nz;
                            yield d <= 1.0 && (!hollow || d >= 0.68);
                        }
                        case "dome" -> {
                            double hRatio = y / (double) Math.max(1, h - 1);
                            double d = radial * radial + hRatio * hRatio;
                            yield d <= 1.0 && (!hollow || d >= 0.68);
                        }
                        case "cylinder" -> radial <= 1.0 && (!hollow || radial >= 0.72);
                        case "pyramid" -> {
                            double hRatio = y / (double) Math.max(1, h - 1);
                            double r = Math.max(0.0, 1.0 - hRatio);
                            double box = Math.max(Math.abs(nx), Math.abs(nz));
                            yield box <= r && (!hollow || box >= r - 0.25);
                        }
                        case "stairs" -> y == Math.min(h - 1, x);
                        default -> false;
                    };
                    if (place) {
                        BuildStage stage = y == 0 ? BuildStage.FOUNDATION
                                : (y > (h * 2) / 3 ? BuildStage.ROOF_AND_ARCHES : BuildStage.STRUCTURE);
                        voxels.add(new LocalVoxel(x, y, z, 0, stage));
                    }
                }
            }
        }
        if (voxels.isEmpty()) {
            player.sendMessage("§eالتحديد لم ينتج أي بلوكات.");
            return;
        }
        ArchitectureSpec dummySpec = SemanticPromptParser.parse(shape);
        SpatialOptions directOpts = new SpatialOptions(0, false, false, false, false, false, true, turboEnabled);
        CompiledBlueprint compiled = SpatialTransform.compileProcedural(
                "3D-" + shape, new BuildOrigin.ProceduralOrigin(dummySpec, shape),
                w, h, l, voxels, new String[]{blockState}, directOpts, minX, minZ, blockState
        );
        PendingBuild pending = new PendingBuild(
                player.getUniqueId(), player.getName(), pos1.getWorld().getName(),
                minX, minY, minZ, 0, false, false, turboEnabled, compiled, List.of()
        );
        queue.addLast(pending);
        startNextBuild();
    }

    // =========================================================================
    // 2. Online Search & Verified Schematic Importer (.schem + .litematic + ZIP)
    // =========================================================================
    public void searchOnline(Player player, String query) {
        if (!config.isOnlineSearchEnabled()) {
            player.sendMessage("§cالبحث عبر الإنترنت معطّل في config.yml.");
            return;
        }
        String clean = query == null ? "" : query.trim();
        if (clean.length() < 2 || clean.length() > 100) {
            player.sendMessage("§cاكتب عبارة بحث من 2 إلى 100 حرف.");
            return;
        }
        UUID ownerId = player.getUniqueId();
        player.sendMessage("§b[RONAN Architect] §eيبحث عبر Virtual Threads في Modrinth وGitHub عن: §f" + clean);
        virtualExecutor.execute(() -> {
            try {
                String normalized = openAiDirector.normalizeSearchQuery(clean);
                String modrinthUrl = "https://api.modrinth.com/v2/search?query="
                        + URLEncoder.encode(normalized, StandardCharsets.UTF_8)
                        + "&facets=%5B%5B%22project_type%3Aworld%22%5D%5D&limit=6";
                JsonObject modJson = getJson(security.validateAndResolveRemoteUri(modrinthUrl), "application/json");
                JsonArray hits = modJson.has("hits") && modJson.get("hits").isJsonArray()
                        ? modJson.getAsJsonArray("hits") : new JsonArray();

                List<String> lines = new ArrayList<>();
                for (int i = 0; i < Math.min(5, hits.size()); i++) {
                    JsonObject hit = hits.get(i).getAsJsonObject();
                    String id = stringValue(hit, "project_id", "");
                    String title = stringValue(hit, "title", "مشروع");
                    if (!id.isBlank()) {
                        lines.add("§e[Modrinth] §f" + title + " §7[" + id + "] §8-> /ronan fetch " + id);
                    }
                }
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player online = Bukkit.getPlayer(ownerId);
                    if (online == null || !online.isOnline()) return;
                    if (lines.isEmpty()) {
                        online.sendMessage("§eلم تظهر مشاريع مطابقة في Modrinth؛ جرّب /ronan autobuild " + normalized + " أو كلمات مثل castle, palace, mosque.");
                        return;
                    }
                    online.sendMessage("§6§l[نتائج RONAN لـ: " + normalized + "]");
                    lines.forEach(online::sendMessage);
                });
            } catch (Exception ex) {
                sendAsync(ownerId, "§cفشل البحث: " + safeMessage(ex));
            }
        });
    }

    public void autoBuildFromInternet(Player player, String prompt, SpatialOptions options) {
        String clean = prompt == null ? "" : prompt.trim();
        if (clean.length() < 2 || clean.length() > 120) {
            player.sendMessage("§cاكتب وصفاً بين 2 و120 حرفاً.");
            return;
        }
        if (queue.size() + outstandingLoads.get() + (activeJob == null ? 0 : 1) >= config.maxQueue()) {
            player.sendMessage("§cطابور البناء ممتلئ حالياً.");
            return;
        }

        int rotDeg = options.autoRotateToPlayer()
                ? SpatialTransform.snapYawToRotationDegrees(player.getLocation().getYaw())
                : SpatialTransform.normalizeDeg(options.rotationDegrees());
        Location anchorLoc = player.getLocation().clone();
        String worldName = player.getWorld().getName();
        UUID ownerId = player.getUniqueId();

        outstandingLoads.incrementAndGet();
        player.sendMessage("§b[RONAN AI Architect] §eيترجم وصفك ويبحث في الإنترنت عن مخطط (.schem أو .litematic) ويتحقق من سلامته...");

        virtualExecutor.execute(() -> {
            try {
                String query = openAiDirector.normalizeSearchQuery(clean);
                String url = "https://api.modrinth.com/v2/search?query="
                        + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&limit=12";
                JsonObject search = getJson(security.validateAndResolveRemoteUri(url), "application/json");
                JsonArray hits = search.has("hits") && search.get("hits").isJsonArray()
                        ? search.getAsJsonArray("hits") : new JsonArray();

                BlueprintData selected = null;
                String savedFileName = null;
                String sourceUrl = "";

                outer:
                for (int i = 0; i < Math.min(10, hits.size()); i++) {
                    JsonObject hit = hits.get(i).getAsJsonObject();
                    String projectId = stringValue(hit, "project_id", "");
                    if (!projectId.matches("[A-Za-z0-9_-]{3,64}")) continue;
                    JsonArray versions;
                    try {
                        versions = getJsonArray(security.validateAndResolveRemoteUri(
                                "https://api.modrinth.com/v2/project/" + projectId + "/version"));
                    } catch (Exception ignored) {
                        continue;
                    }
                    for (int vi = 0; vi < Math.min(4, versions.size()); vi++) {
                        JsonObject version = versions.get(vi).getAsJsonObject();
                        if (!version.has("files") || !version.get("files").isJsonArray()) continue;
                        for (JsonElement item : version.getAsJsonArray("files")) {
                            if (!item.isJsonObject()) continue;
                            JsonObject file = item.getAsJsonObject();
                            String fname = stringValue(file, "filename", "");
                            String lower = fname.toLowerCase(Locale.ROOT);
                            if (!lower.endsWith(".schem") && !lower.endsWith(".litematic") && !lower.endsWith(".zip")) {
                                continue;
                            }
                            String fUrl = stringValue(file, "url", "");
                            if (fUrl.isBlank()) continue;
                            try {
                                URI validatedUri = security.validateAndResolveRemoteUri(fUrl);
                                byte[] downloaded = download(validatedUri, config.maxDownloadBytes(), 0);
                                ExtractedSchematic extracted = extractSchematic(downloaded, fname);
                                BlueprintData bp = decodeBlueprint(extracted.fileName(), extracted.bytes());
                                String saved = saveValidatedSchematic(
                                        security.sanitizeFileName(stringValue(hit, "title", projectId)) + "-" + projectId,
                                        extracted.bytes(), extracted.isLitematic());
                                String attribution = "Project ID: " + projectId
                                        + "\nURL: https://modrinth.com/project/" + projectId
                                        + "\nQuery: " + query
                                        + "\nOriginal prompt: " + clean;
                                Files.writeString(schematicsDir.resolve(saved + ".source.txt"), attribution, StandardCharsets.UTF_8);
                                selected = bp;
                                savedFileName = saved;
                                sourceUrl = fUrl;
                                break outer;
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }

                if (selected == null || savedFileName == null) {
                    throw new IOException("لم يُعثر على ملف .schem أو .litematic جاهز في نتائج Modrinth؛ يمكنك استخدام /ronan ai أو /ronan import <URL>.");
                }

                boolean swapAxes = (rotDeg == 90 || rotDeg == 270);
                int rotW = swapAxes ? selected.length() : selected.width();
                int rotL = swapAxes ? selected.width() : selected.length();
                int[] originXZ = SpatialTransform.computeAnchorOrigin(anchorLoc, rotW, rotL);
                SpatialOptions effectiveOpts = new SpatialOptions(
                        rotDeg, false, options.mirrorX(), options.snapToTerrain(),
                        options.buildFoundationPillars(), options.replaceExisting(),
                        options.skipPreview(), options.turboRequested()
                );
                CompiledBlueprint compiled = SpatialTransform.compileSchematic(
                        selected, new BuildOrigin.OnlineImportOrigin(sourceUrl, savedFileName),
                        effectiveOpts, originXZ[0], originXZ[2]
                );

                Bukkit.getScheduler().runTask(plugin, () -> {
                    outstandingLoads.decrementAndGet();
                    Player online = Bukkit.getPlayer(ownerId);
                    if (online == null || !online.isOnline() || closed) return;
                    stageCompiledBuildForPlayer(online, worldName, originXZ[0], originXZ[1], originXZ[2], effectiveOpts, compiled);
                });
            } catch (Exception ex) {
                outstandingLoads.decrementAndGet();
                sendAsync(ownerId, "§cتعذر إكمال البناء من الإنترنت: " + safeMessage(ex));
            }
        });
    }

    public void fetchModrinthProject(Player player, String projectId) {
        String id = projectId == null ? "" : projectId.trim();
        if (!id.matches("[A-Za-z0-9_-]{3,64}")) {
            player.sendMessage("§cمعرّف Modrinth غير صالح.");
            return;
        }
        UUID ownerId = player.getUniqueId();
        player.sendMessage("§b[RONAN Architect] §eيفحص ملفات مشروع Modrinth: §f" + id);
        virtualExecutor.execute(() -> {
            try {
                JsonArray versions = getJsonArray(security.validateAndResolveRemoteUri(
                        "https://api.modrinth.com/v2/project/" + id + "/version"));
                for (JsonElement versionEl : versions) {
                    if (!versionEl.isJsonObject()) continue;
                    JsonObject version = versionEl.getAsJsonObject();
                    if (!version.has("files") || !version.get("files").isJsonArray()) continue;
                    for (JsonElement fileEl : version.getAsJsonArray("files")) {
                        if (!fileEl.isJsonObject()) continue;
                        JsonObject file = fileEl.getAsJsonObject();
                        String fname = stringValue(file, "filename", "");
                        String lower = fname.toLowerCase(Locale.ROOT);
                        if (!lower.endsWith(".schem") && !lower.endsWith(".litematic") && !lower.endsWith(".zip")) continue;
                        String fUrl = stringValue(file, "url", "");
                        if (fUrl.isBlank()) continue;
                        try {
                            URI uri = security.validateAndResolveRemoteUri(fUrl);
                            byte[] downloaded = download(uri, config.maxDownloadBytes(), 0);
                            ExtractedSchematic extracted = extractSchematic(downloaded, fname);
                            decodeBlueprint(extracted.fileName(), extracted.bytes());
                            String saved = saveValidatedSchematic(fname, extracted.bytes(), extracted.isLitematic());
                            sendAsync(ownerId, "§a✔ تم تنزيل وفحص المخطط: §f" + saved + " §7— شغّله بـ §e/ronan buildfile " + saved);
                            return;
                        } catch (Exception ignored) {
                        }
                    }
                }
                sendAsync(ownerId, "§eلم يحتوِ المشروع على ملف .schem أو .litematic صالح.");
            } catch (Exception ex) {
                sendAsync(ownerId, "§cفشل الجلب: " + safeMessage(ex));
            }
        });
    }

    public void importDirectUrl(Player player, String rawUrl) {
        UUID ownerId = player.getUniqueId();
        player.sendMessage("§b[RONAN Architect] §eيتحقق من صحة الرابط وDNS (حماية SSRF) ثم ينزّل المخطط...");
        virtualExecutor.execute(() -> {
            try {
                URI uri = security.validateAndResolveRemoteUri(rawUrl);
                byte[] downloaded = download(uri, config.maxDownloadBytes(), 0);
                ExtractedSchematic extracted = extractSchematic(downloaded, rawUrl);
                decodeBlueprint(extracted.fileName(), extracted.bytes());
                String saved = saveValidatedSchematic("imported-" + System.currentTimeMillis(),
                        extracted.bytes(), extracted.isLitematic());
                sendAsync(ownerId, "§a✔ تم الاستيراد والفحص بأمان: §f" + saved + " §7— نفّذ §e/ronan buildfile " + saved);
            } catch (Exception ex) {
                sendAsync(ownerId, "§cرفض الاستيراد: " + safeMessage(ex));
            }
        });
    }

    public void listSchematics(Player player) {
        try {
            List<String> files;
            try (var stream = Files.list(schematicsDir)) {
                files = stream
                        .filter(p -> {
                            String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                            return n.endsWith(".schem") || n.endsWith(".litematic");
                        })
                        .map(p -> p.getFileName().toString())
                        .sorted()
                        .limit(35)
                        .toList();
            }
            player.sendMessage("§6§l[مكتبة مخططات RONAN v18] §7الملفات: §b" + files.size());
            if (files.isEmpty()) {
                player.sendMessage("§7لا توجد مخططات بعد. جرّب §e/ronan ai قصر ملكي 25 §7أو §e/ronan search castle");
            } else {
                files.forEach(f -> player.sendMessage("§e• §f" + f));
            }
        } catch (IOException ex) {
            player.sendMessage("§cتعذر قراءة مجلد schematics: " + safeMessage(ex));
        }
    }

    public void enqueueFileBuild(Player player, String rawFileName, SpatialOptions options) {
        String clean = security.sanitizeFileName(rawFileName);
        if (clean.isBlank()) {
            player.sendMessage("§cاسم المخطط غير صالح.");
            return;
        }
        Path candidate = schematicsDir.resolve(clean).normalize();
        if (!Files.isRegularFile(candidate)) {
            candidate = schematicsDir.resolve(clean + ".schem").normalize();
        }
        if (!Files.isRegularFile(candidate)) {
            candidate = schematicsDir.resolve(clean + ".litematic").normalize();
        }
        if (!candidate.startsWith(schematicsDir) || !Files.isRegularFile(candidate)) {
            player.sendMessage("§cلم أجد الملف. استخدم /ronan schematics لعرض المكتبة.");
            return;
        }
        if (options.replaceExisting() && !config.allowReplaceMode()) {
            player.sendMessage("§cوضع الاستبدال معطّل في config.yml لحماية التضاريس.");
            return;
        }
        if (queue.size() + outstandingLoads.get() + (activeJob == null ? 0 : 1) >= config.maxQueue()) {
            player.sendMessage("§cطابور البناء ممتلئ حالياً.");
            return;
        }

        int rotDeg = options.autoRotateToPlayer()
                ? SpatialTransform.snapYawToRotationDegrees(player.getLocation().getYaw())
                : SpatialTransform.normalizeDeg(options.rotationDegrees());
        Location anchorLoc = player.getLocation().clone();
        String worldName = player.getWorld().getName();
        UUID ownerId = player.getUniqueId();
        Path finalFile = candidate;

        outstandingLoads.incrementAndGet();
        player.sendMessage("§b[RONAN Architect] §eيفك المخطط على Virtual Thread ويحسب المحاذاة والأعمدة...");

        virtualExecutor.execute(() -> {
            try {
                byte[] raw = Files.readAllBytes(finalFile);
                String fname = finalFile.getFileName().toString();
                BlueprintData bp = decodeBlueprint(fname, raw);

                boolean swapAxes = (rotDeg == 90 || rotDeg == 270);
                int rotW = swapAxes ? bp.length() : bp.width();
                int rotL = swapAxes ? bp.width() : bp.length();
                int[] originXZ = SpatialTransform.computeAnchorOrigin(anchorLoc, rotW, rotL);

                SpatialOptions effectiveOpts = new SpatialOptions(
                        rotDeg, false, options.mirrorX(), options.snapToTerrain(),
                        options.buildFoundationPillars(), options.replaceExisting(),
                        options.skipPreview(), options.turboRequested()
                );

                CompiledBlueprint compiled = SpatialTransform.compileSchematic(
                        bp, new BuildOrigin.SchematicFileOrigin(fname),
                        effectiveOpts, originXZ[0], originXZ[2]
                );

                Bukkit.getScheduler().runTask(plugin, () -> {
                    outstandingLoads.decrementAndGet();
                    Player online = Bukkit.getPlayer(ownerId);
                    if (online == null || !online.isOnline() || closed) return;
                    stageCompiledBuildForPlayer(online, worldName, originXZ[0], originXZ[1], originXZ[2], effectiveOpts, compiled);
                });
            } catch (Exception ex) {
                outstandingLoads.decrementAndGet();
                sendAsync(ownerId, "§cرفض المخطط بعد الفحص: " + safeMessage(ex));
            }
        });
    }

    public boolean confirmPreview(Player player) {
        PendingPreview preview = previewSession.consumePreview(player.getUniqueId());
        if (preview == null) {
            player.sendMessage("§eلا توجد معاينة نشطة أو انتهت صلاحيتها. ابدأ بـ /ronan ai أو /ronan buildfile.");
            return false;
        }
        PendingBuild pending = new PendingBuild(
                preview.ownerId(), preview.ownerName(), preview.worldName(),
                preview.originX(), preview.originY(), preview.originZ(),
                preview.rotationDegrees(), preview.mirrorX(), preview.replaceExisting(),
                preview.turboMode() || turboEnabled,
                preview.blueprint(), preview.stilts()
        );
        queue.addLast(pending);
        player.sendMessage("§a✔ تم تأكيد المخطط وإدخاله إلى مسار التنفيذ ذي الـ 4 مراحل.");
        startNextBuild();
        return true;
    }

    public void showPreviewDetails(Player player) {
        PendingPreview p = previewSession.peekPreview(player.getUniqueId());
        if (p == null) {
            player.sendMessage("§eلا توجد معاينة 3D نشطة لديك حالياً.");
            return;
        }
        player.sendMessage("§b[معاينة نشطة] §f" + p.blueprint().displayName()
                + " §7| §e" + p.blueprint().width() + "×" + p.blueprint().height() + "×" + p.blueprint().length()
                + " §7| بلوكات: §b" + p.blueprint().count() + " §7| اكتب §a/ronan confirm");
    }

    private void stageCompiledBuildForPlayer(
            Player player,
            String worldName,
            int originX, int playerY, int originZ,
            SpatialOptions options,
            CompiledBlueprint compiled
    ) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        List<PreparedStilt> stilts = new ArrayList<>();
        int snappedY = SpatialTransform.snapGroundYAndPlanStilts(
                world, originX, playerY, originZ, compiled, options, config.maxPillarDepth(), stilts);

        boolean previewRequired = config.defaultPreviewBeforeBuild() && !options.skipPreview();
        if (previewRequired) {
            PendingPreview preview = new PendingPreview(
                    player.getUniqueId(), player.getName(), worldName,
                    originX, snappedY, originZ,
                    originX, snappedY, originZ,
                    originX + compiled.width() - 1,
                    snappedY + compiled.height() - 1,
                    originZ + compiled.length() - 1,
                    options.rotationDegrees(), options.mirrorX(),
                    options.turboRequested(), options.replaceExisting(),
                    compiled, stilts,
                    System.currentTimeMillis() + config.previewDurationSeconds() * 1000L
            );
            previewSession.setPreview(player, preview);
        } else {
            PendingBuild pending = new PendingBuild(
                    player.getUniqueId(), player.getName(), worldName,
                    originX, snappedY, originZ,
                    options.rotationDegrees(), options.mirrorX(),
                    options.replaceExisting(),
                    options.turboRequested() || turboEnabled,
                    compiled, stilts
            );
            queue.addLast(pending);
            startNextBuild();
        }
    }

    // =========================================================================
    // 3. Staged Chunk-Batched Execution + BossBar + GZIP Binary Undo
    // =========================================================================
    public void showBuildStatus(Player player) {
        if (activeJob == null) {
            player.sendMessage("§eلا يوجد بناء نشط حالياً. §7في الطابور: §b" + queue.size()
                    + " §7| وضع التوربو: " + (turboEnabled ? "§aمفعّل" : "§7عادي"));
        } else {
            int total = activeJob.pending.blueprint().count();
            double pct = total == 0 ? 100.0 : activeJob.index * 100.0 / total;
            BuildStage st = BuildStage.values()[Math.max(0, Math.min(3, activeJob.lastStageOrder - 1))];
            player.sendMessage(String.format(Locale.ROOT,
                    "§6[RONAN Architect] §f%s §7| %s §7| §b%.1f%% §7(%d/%d) §7| الطابور: %d",
                    activeJob.pending.blueprint().displayName(), st.labelAr(), pct, activeJob.index, total, queue.size()));
        }
        if (!pausedDescription.isBlank()) {
            player.sendMessage("§eآخر مشروع متوقف للاستئناف: §f" + pausedDescription + " §7— نفّذ §a/ronan resumebuild");
        }
    }

    public void pauseBuild(Player player) {
        if (activeJob == null) {
            player.sendMessage("§eلا يوجد مشروع نشط لإيقافه.");
            return;
        }
        pauseCurrentJob();
        player.sendMessage("§eتم إيقاف البناء وحفظ حالته بدقة. نفّذ §a/ronan resumebuild §eللاستكمال.");
    }

    public void resumeBuild(Player player) {
        if (activeJob != null) {
            player.sendMessage("§eيوجد مشروع بناء قيد التنفيذ بالفعل.");
            return;
        }
        if (!Files.isRegularFile(stateFile)) {
            player.sendMessage("§cلا يوجد مشروع محفوظ للاستئناف.");
            return;
        }
        player.sendMessage("§b[RONAN Architect] §eجاري استعادة المخطط ونقطة التوقف عبر Virtual Thread...");
        resumeStateAsync(player.getUniqueId());
    }

    public void undoLastBuild(Player player) {
        if (activeJob != null) {
            player.sendMessage("§cأوقف البناء النشط أولاً (/ronan pausebuild) قبل التراجع.");
            return;
        }
        try {
            List<Path> candidates;
            try (var stream = Files.list(undoDir)) {
                candidates = stream
                        .filter(p -> p.getFileName().toString().startsWith(player.getUniqueId() + "-"))
                        .filter(p -> p.getFileName().toString().endsWith(".rundo"))
                        .sorted(Comparator.comparingLong(this::lastModified).reversed())
                        .toList();
            }
            if (candidates.isEmpty()) {
                player.sendMessage("§eلا يوجد سجل تراجع (.rundo) محفوظ لهذا اللاعب.");
                return;
            }
            Path log = candidates.get(0);
            InputStream raw = new BufferedInputStream(Files.newInputStream(log), 64 * 1024);
            // Support GZIP-compressed .rundo files
            raw.mark(4);
            int b0 = raw.read(), b1 = raw.read();
            raw.reset();
            DataInputStream input = (b0 == 0x1F && b1 == 0x8B)
                    ? new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw), 64 * 1024))
                    : new DataInputStream(raw);

            String worldName = input.readUTF();
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                input.close();
                player.sendMessage("§cعالم المشروع غير محمّل: " + worldName);
                return;
            }

            player.sendMessage("§eبدأ التراجع الآمن عن آخر مشروع. يتم تنفيذ الاستعادة بتحميل Chunks غير متزامن...");
            new BukkitRunnable() {
                int restored;
                int skipped;
                final Set<Long> seen = new HashSet<>();
                Integer px, py, pz;
                String pData;
                boolean chunkPending;
                boolean chunkFailed;
                int tx = Integer.MIN_VALUE, tz = Integer.MIN_VALUE;

                @Override
                public void run() {
                    if (chunkFailed) {
                        finish();
                        player.sendMessage("§cتوقف التراجع لأن تحميل Chunk فشل.");
                        return;
                    }
                    int budget = adaptiveBudget(turboEnabled);
                    for (int i = 0; i < budget; i++) {
                        try {
                            if (px == null) {
                                px = input.readInt();
                                py = input.readInt();
                                pz = input.readInt();
                                pData = input.readUTF();
                                if (py < world.getMinHeight() || py >= world.getMaxHeight()) {
                                    skipped++;
                                    clear();
                                    continue;
                                }
                                long posKey = (((long) px & 0x3FFFFFFL) << 38)
                                        | (((long) pz & 0x3FFFFFFL) << 12) | (py & 0xFFFL);
                                if (!seen.add(posKey)) {
                                    skipped++;
                                    clear();
                                    continue;
                                }
                            }
                            int cx = px >> 4, cz = pz >> 4;
                            if (tx != cx || tz != cz || !world.isChunkLoaded(cx, cz)) {
                                if (!world.isChunkLoaded(cx, cz)) {
                                    if (!chunkPending) {
                                        chunkPending = true;
                                        world.getChunkAtAsync(cx, cz, true).whenComplete((chunk, fail) -> {
                                            chunkPending = false;
                                            if (fail != null || chunk == null) chunkFailed = true;
                                            else switchTicket(cx, cz);
                                        });
                                    }
                                    return;
                                }
                                switchTicket(cx, cz);
                            }
                            Block target = world.getBlockAt(px, py, pz);
                            if (security.isProtectedWorldBlock(target)) {
                                skipped++;
                            } else {
                                try {
                                    target.setBlockData(Bukkit.createBlockData(pData), false);
                                    restored++;
                                } catch (IllegalArgumentException ex) {
                                    skipped++;
                                }
                            }
                            clear();
                        } catch (EOFException eof) {
                            finish();
                            return;
                        } catch (IOException ex) {
                            finish();
                            player.sendMessage("§cانتهى/توقف التراجع: " + safeMessage(ex));
                            return;
                        }
                    }
                }

                private void switchTicket(int cx, int cz) {
                    if (tx != Integer.MIN_VALUE) world.removePluginChunkTicket(tx, tz, plugin);
                    world.addPluginChunkTicket(cx, cz, plugin);
                    tx = cx;
                    tz = cz;
                }

                private void clear() { px = py = pz = null; pData = null; }

                private void finish() {
                    cancel();
                    if (tx != Integer.MIN_VALUE) world.removePluginChunkTicket(tx, tz, plugin);
                    try { input.close(); } catch (IOException ignored) {}
                    if (player.isOnline()) {
                        player.sendMessage("§a✔ اكتمل التراجع: استعادة §b" + restored + " §aبلوكة وحماية §e" + skipped + " §aخلية محمية.");
                    }
                }
            }.runTaskTimer(plugin, 1L, 1L);
        } catch (Exception ex) {
            player.sendMessage("§cتعذر بدء التراجع: " + safeMessage(ex));
        }
    }

    private void startNextBuild() {
        if (closed || activeJob != null || queue.isEmpty()) return;
        PendingBuild pending = queue.removeFirst();
        World world = Bukkit.getWorld(pending.worldName());
        if (world == null) {
            sendAsync(pending.ownerId(), "§cتعذر بدء البناء لأن العالم غير موجود: " + pending.worldName());
            startNextBuild();
            return;
        }

        BlockData[] palette = SpatialTransform.transformPaletteOnMainThread(
                pending.blueprint().palette(), pending.rotationDegrees(), pending.mirrorX(), security);

        List<StiltCell> stiltCells = expandStiltsOnMainThread(pending.stilts());
        String undoName = pending.ownerId() + "-" + System.currentTimeMillis() + ".rundo";
        Path undoFile = undoDir.resolve(undoName);

        try {
            DataOutputStream out = new DataOutputStream(
                    new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(undoFile)), 64 * 1024));
            out.writeUTF(world.getName());
            activeJob = new BuildJob(pending, world, palette, stiltCells, undoFile, out, 0, 0);
            saveActiveState(activeJob);
            setupBossBar(pending);
            startBuildTask();
            notifyOwner(activeJob, "§a✔ بدأ البناء المعماري: §f" + pending.blueprint().displayName()
                    + " §7| مراحل: §e4 §7| التدوير: §b" + pending.rotationDegrees() + "°");
        } catch (IOException ex) {
            activeJob = null;
            sendAsync(pending.ownerId(), "§cتعذر إنشاء سجل التراجع المضغوط: " + safeMessage(ex));
        }
    }

    private List<StiltCell> expandStiltsOnMainThread(List<PreparedStilt> stilts) {
        List<StiltCell> cells = new ArrayList<>();
        for (PreparedStilt s : stilts) {
            try {
                BlockData data = Bukkit.createBlockData(s.blockData());
                if (security.isUnsafeSchematicMaterial(data.getMaterial())) continue;
                for (int y = s.startY(); y >= s.bottomY(); y--) {
                    cells.add(new StiltCell(s.x(), y, s.z(), data));
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        return cells;
    }

    private void startBuildTask() {
        if (activeJob == null || buildTask != null) return;
        buildTask = new BukkitRunnable() {
            int sinceSave;
            int sinceFlushTicks;

            @Override
            public void run() {
                BuildJob job = activeJob;
                if (job == null) {
                    cancel();
                    buildTask = null;
                    return;
                }

                double[] tpsArr = Bukkit.getTPS();
                double tps1m = tpsArr.length == 0 ? 20.0 : tpsArr[0];
                double mspt = Bukkit.getAverageTickTime();
                if (tps1m < config.pauseTpsBelow() || mspt > config.pauseAverageTickMsAbove()) {
                    if (!job.warnedSlow) {
                        notifyOwner(job, "§eتم إبطاء/تعليق البناء لحظياً لحماية 20 TPS (MSPT="
                                + String.format(Locale.ROOT, "%.1f", mspt) + ").");
                        job.warnedSlow = true;
                    }
                    updateBossBar(job, tps1m, mspt);
                    return;
                }
                if (job.warnedSlow) {
                    notifyOwner(job, "§aاستقر أداء السيرفر؛ استؤنف البناء بأقصى سرعة.");
                    job.warnedSlow = false;
                }

                int budget = adaptiveBudget(job.pending.turboMode() || turboEnabled);
                int processed = 0;

                try {
                    // Phase 0: Downward Terrain Foundation Pillars first
                    while (processed < budget && job.stiltIndex < job.stiltCells.size()) {
                        StiltCell cell = job.stiltCells.get(job.stiltIndex);
                        int cx = cell.x() >> 4, cz = cell.z() >> 4;
                        if (!ensureBuildChunkReady(job, cx, cz)) return;
                        Block existing = job.world.getBlockAt(cell.x(), cell.y(), cell.z());
                        if (!security.isProtectedWorldBlock(existing) && existing.getType().isAir()) {
                            job.undo.writeInt(cell.x());
                            job.undo.writeInt(cell.y());
                            job.undo.writeInt(cell.z());
                            job.undo.writeUTF(existing.getBlockData().getAsString());
                            existing.setBlockData(cell.data().clone(), false);
                        }
                        job.stiltIndex++;
                        processed++;
                    }

                    // Phases 1..4: Chunk-Sorted Blueprint Cells
                    CompiledBlueprint bp = job.pending.blueprint();
                    int total = bp.count();
                    while (processed < budget && job.index < total) {
                        int i = job.index;
                        byte stageOrd = bp.stageOrders()[i];
                        if (stageOrd != job.lastStageOrder) {
                            job.lastStageOrder = stageOrd;
                            BuildStage stage = BuildStage.values()[Math.max(0, Math.min(3, stageOrd - 1))];
                            notifyOwner(job, "§6[تقدم البناء] §e" + stage.labelAr());
                        }

                        int palIdx = bp.paletteIndices()[i];
                        BlockData desired = (palIdx >= 0 && palIdx < job.palette.length) ? job.palette[palIdx] : null;
                        if (desired == null || (desired.getMaterial().isAir() && !config.placeAir())) {
                            job.index++;
                            processed++;
                            continue;
                        }

                        long wxLong = (long) job.pending.originX() + bp.worldOffsetsX()[i];
                        long wyLong = (long) job.pending.originY() + bp.worldOffsetsY()[i];
                        long wzLong = (long) job.pending.originZ() + bp.worldOffsetsZ()[i];
                        if (wxLong < -29_999_984L || wxLong > 29_999_984L
                                || wzLong < -29_999_984L || wzLong > 29_999_984L
                                || wyLong < job.world.getMinHeight() || wyLong >= job.world.getMaxHeight()) {
                            job.index++;
                            processed++;
                            continue;
                        }

                        int wx = (int) wxLong;
                        int wy = (int) wyLong;
                        int wz = (int) wzLong;

                        WorldBorder border = job.world.getWorldBorder();
                        Location bc = border.getCenter();
                        double half = border.getSize() / 2.0;
                        if (Math.abs((wx + 0.5) - bc.getX()) > half || Math.abs((wz + 0.5) - bc.getZ()) > half) {
                            job.index++;
                            processed++;
                            continue;
                        }

                        int cx = wx >> 4;
                        int cz = wz >> 4;
                        if (!ensureBuildChunkReady(job, cx, cz)) return;
                        prefetchNextChunkIfNeeded(job, i, bp);

                        Block target = job.world.getBlockAt(wx, wy, wz);
                        if (security.isProtectedWorldBlock(target)) {
                            job.index++;
                            processed++;
                            continue;
                        }
                        if (!job.pending.replaceExisting() && !target.getType().isAir() && !target.isPassable()) {
                            job.index++;
                            processed++;
                            continue;
                        }

                        job.undo.writeInt(wx);
                        job.undo.writeInt(wy);
                        job.undo.writeInt(wz);
                        job.undo.writeUTF(target.getBlockData().getAsString());
                        target.setBlockData(desired.clone(), false);

                        job.index++;
                        processed++;
                    }

                    sinceSave += processed;
                    if (processed > 0) sinceFlushTicks++;
                    if (sinceFlushTicks >= 10 || sinceSave >= 5000 || job.index >= total) {
                        job.undo.flush();
                        sinceFlushTicks = 0;
                    }
                    if (sinceSave >= 5000) {
                        saveActiveState(job);
                        sinceSave = 0;
                    }

                    updateBossBar(job, tps1m, mspt);
                    if (job.index >= total) {
                        completeJob(job);
                    }
                } catch (Exception ex) {
                    notifyOwner(job, "§cتوقف البناء بأمان عند الخلية " + job.index + ": " + safeMessage(ex));
                    pauseCurrentJob();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void prefetchNextChunkIfNeeded(BuildJob job, int currentIdx, CompiledBlueprint bp) {
        int lookAhead = currentIdx + 96;
        if (lookAhead >= bp.count()) return;
        int nx = (job.pending.originX() + bp.worldOffsetsX()[lookAhead]) >> 4;
        int nz = (job.pending.originZ() + bp.worldOffsetsZ()[lookAhead]) >> 4;
        if ((nx != job.ticketedChunkX || nz != job.ticketedChunkZ)
                && (nx != job.prefetchedChunkX || nz != job.prefetchedChunkZ)
                && !job.world.isChunkLoaded(nx, nz)) {
            job.prefetchedChunkX = nx;
            job.prefetchedChunkZ = nz;
            job.world.getChunkAtAsync(nx, nz, true);
        }
    }

    private boolean ensureBuildChunkReady(BuildJob job, int cx, int cz) {
        if (job.ticketedChunkX == cx && job.ticketedChunkZ == cz && job.world.isChunkLoaded(cx, cz)) {
            return true;
        }
        if (job.chunkRequestPending) return false;
        if (job.world.isChunkLoaded(cx, cz)) {
            switchBuildChunkTicket(job, cx, cz);
            return true;
        }
        job.chunkRequestPending = true;
        job.world.getChunkAtAsync(cx, cz, true).whenComplete((chunk, fail) -> {
            if (activeJob != job || closed) return;
            job.chunkRequestPending = false;
            if (fail != null || chunk == null) {
                notifyOwner(job, "§cتعذر تحميل Chunk (" + cx + "," + cz + "). أُوقف البناء بأمان.");
                pauseCurrentJob();
                return;
            }
            switchBuildChunkTicket(job, cx, cz);
        });
        return false;
    }

    private void switchBuildChunkTicket(BuildJob job, int cx, int cz) {
        if (job.ticketedChunkX == cx && job.ticketedChunkZ == cz) return;
        releaseBuildChunkTicket(job);
        job.world.addPluginChunkTicket(cx, cz, plugin);
        job.ticketedChunkX = cx;
        job.ticketedChunkZ = cz;
    }

    private void releaseBuildChunkTicket(BuildJob job) {
        if (job.ticketedChunkX == Integer.MIN_VALUE) return;
        try {
            job.world.removePluginChunkTicket(job.ticketedChunkX, job.ticketedChunkZ, plugin);
        } catch (RuntimeException ignored) {
        }
        job.ticketedChunkX = Integer.MIN_VALUE;
        job.ticketedChunkZ = Integer.MIN_VALUE;
    }

    private int adaptiveBudget(boolean turbo) {
        int base = turbo ? config.turboBlocksPerTick() : config.blocksPerTick();
        double[] tps = Bukkit.getTPS();
        double oneMin = tps.length == 0 ? 20.0 : tps[0];
        double ms = Bukkit.getAverageTickTime();
        if (oneMin < 17.8 || ms > 40.0) return Math.max(20, base / 8);
        if (oneMin < 18.7 || ms > 30.0) return Math.max(30, base / 4);
        if (oneMin < 19.4 || ms > 22.0) return Math.max(40, base / 2);
        return base;
    }

    private void setupBossBar(PendingBuild pending) {
        if (bossBar != null) bossBar.removeAll();
        bossBar = Bukkit.createBossBar("§6§lRONAN §f" + pending.blueprint().displayName(), BarColor.BLUE, BarStyle.SEGMENTED_10);
        bossBar.setProgress(0.0);
        Player owner = Bukkit.getPlayer(pending.ownerId());
        if (owner != null) bossBar.addPlayer(owner);
    }

    private void updateBossBar(BuildJob job, double tps, double mspt) {
        if (bossBar == null) return;
        int total = Math.max(1, job.pending.blueprint().count());
        double progress = Math.max(0.0, Math.min(1.0, job.index / (double) total));
        BuildStage st = BuildStage.values()[Math.max(0, Math.min(3, job.lastStageOrder - 1))];
        bossBar.setColor(st.barColor());
        bossBar.setProgress(progress);
        bossBar.setTitle(String.format(Locale.ROOT,
                "§6§lRONAN §f%s §7| %s §7| §b%.1f%% §7| TPS %.1f (%.1fms)",
                job.pending.blueprint().displayName(), st.labelAr(), progress * 100.0, tps, mspt));
        Player owner = Bukkit.getPlayer(job.pending.ownerId());
        if (owner != null && !bossBar.getPlayers().contains(owner)) {
            bossBar.addPlayer(owner);
        }
    }

    private void completeJob(BuildJob job) {
        if (buildTask != null) {
            buildTask.cancel();
            buildTask = null;
        }
        flushAndClose(job);
        releaseBuildChunkTicket(job);
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
        clearActiveState();
        activeJob = null;
        notifyOwner(job, "§a§l✔ اكتمل البناء المعماري بنجاح! §7تم وضع §b" + job.pending.blueprint().count()
                + " §7بلوكة عبر 4 مراحل. للتراجع اكتب §e/ronan undo");
        startNextBuild();
    }

    private void pauseCurrentJob() {
        if (buildTask != null) {
            buildTask.cancel();
            buildTask = null;
        }
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
        if (activeJob != null) {
            flushAndClose(activeJob);
            releaseBuildChunkTicket(activeJob);
            saveActiveState(activeJob);
            pausedDescription = activeJob.pending.blueprint().displayName() + " (خلية " + activeJob.index + ")";
            activeJob = null;
        }
    }

    // =========================================================================
    // 4. Pause/Resume Checkpoint Persistence (Supports Both Procedural & File)
    // =========================================================================
    private void saveActiveState(BuildJob job) {
        Properties p = new Properties();
        p.setProperty("owner", job.pending.ownerId().toString());
        p.setProperty("ownerName", job.pending.ownerName());
        p.setProperty("world", job.pending.worldName());
        p.setProperty("x", Integer.toString(job.pending.originX()));
        p.setProperty("y", Integer.toString(job.pending.originY()));
        p.setProperty("z", Integer.toString(job.pending.originZ()));
        p.setProperty("rot", Integer.toString(job.pending.rotationDegrees()));
        p.setProperty("mirror", Boolean.toString(job.pending.mirrorX()));
        p.setProperty("replace", Boolean.toString(job.pending.replaceExisting()));
        p.setProperty("turbo", Boolean.toString(job.pending.turboMode()));
        p.setProperty("index", Integer.toString(job.index));
        p.setProperty("stiltIndex", Integer.toString(job.stiltIndex));
        p.setProperty("undo", job.undoFile.getFileName().toString());

        switch (job.pending.blueprint().origin()) {
            case BuildOrigin.ProceduralOrigin po -> {
                p.setProperty("kind", "PROCEDURAL");
                p.setProperty("prompt", po.originalPrompt());
            }
            case BuildOrigin.SchematicFileOrigin sfo -> {
                p.setProperty("kind", "FILE");
                p.setProperty("file", sfo.fileName());
            }
            case BuildOrigin.OnlineImportOrigin oio -> {
                p.setProperty("kind", "FILE");
                p.setProperty("file", oio.savedFileName());
            }
        }

        Path tmp = stateFile.resolveSibling(stateFile.getFileName() + ".tmp");
        try {
            try (var out = Files.newOutputStream(tmp)) {
                p.store(out, "RONAN v18 active architect checkpoint");
            }
            try {
                Files.move(tmp, stateFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tmp, stateFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not write active-build.properties: " + ex.getMessage());
        }
    }

    private void tryResumeSavedBuild() {
        if (!Files.isRegularFile(stateFile) || closed) return;
        resumeStateAsync(null);
    }

    private void resumeStateAsync(UUID requesterId) {
        virtualExecutor.execute(() -> {
            try {
                Properties p = new Properties();
                try (var in = Files.newInputStream(stateFile)) {
                    p.load(in);
                }
                UUID ownerId = UUID.fromString(p.getProperty("owner"));
                String ownerName = p.getProperty("ownerName", "RONAN");
                String worldName = p.getProperty("world", "world");
                int ox = Integer.parseInt(p.getProperty("x"));
                int oy = Integer.parseInt(p.getProperty("y"));
                int oz = Integer.parseInt(p.getProperty("z"));
                int rot = Integer.parseInt(p.getProperty("rot", "0"));
                boolean mirror = Boolean.parseBoolean(p.getProperty("mirror", "false"));
                boolean replace = Boolean.parseBoolean(p.getProperty("replace", "false"));
                boolean turbo = Boolean.parseBoolean(p.getProperty("turbo", "false"));
                int index = Integer.parseInt(p.getProperty("index", "0"));
                int stiltIdx = Integer.parseInt(p.getProperty("stiltIndex", "0"));
                String kind = p.getProperty("kind", "FILE");

                SpatialOptions opts = new SpatialOptions(rot, false, mirror, false, false, replace, true, turbo);
                CompiledBlueprint compiled;
                if ("PROCEDURAL".equals(kind)) {
                    String prompt = p.getProperty("prompt", "palace");
                    ArchitectureSpec spec = SemanticPromptParser.parse(prompt);
                    compiled = ArchitecturalComposer.compose(spec, prompt, opts, ox, oz);
                } else {
                    String fileName = p.getProperty("file", "");
                    Path file = schematicsDir.resolve(fileName).normalize();
                    if (!file.startsWith(schematicsDir) || !Files.isRegularFile(file)) {
                        throw new IOException("المخطط المحفوظ غير موجود.");
                    }
                    BlueprintData bp = decodeBlueprint(fileName, Files.readAllBytes(file));
                    compiled = SpatialTransform.compileSchematic(
                            bp, new BuildOrigin.SchematicFileOrigin(fileName), opts, ox, oz);
                }

                Path newUndoSegment = undoDir.resolve(ownerId + "-" + System.currentTimeMillis() + "-resumed.rundo");
                int safeIdx = Math.max(0, Math.min(compiled.count(), index));

                Bukkit.getScheduler().runTask(plugin, () -> {
                    World world = Bukkit.getWorld(worldName);
                    if (world == null || activeJob != null) {
                        if (requesterId != null) sendAsync(requesterId, "§cتعذر الاستئناف حالياً.");
                        return;
                    }
                    BlockData[] palette = SpatialTransform.transformPaletteOnMainThread(
                            compiled.palette(), rot, mirror, security);
                    try {
                        DataOutputStream out = new DataOutputStream(
                                new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(newUndoSegment)), 64 * 1024));
                        out.writeUTF(world.getName());
                        PendingBuild pb = new PendingBuild(ownerId, ownerName, worldName, ox, oy, oz,
                                rot, mirror, replace, turbo, compiled, List.of());
                        activeJob = new BuildJob(pb, world, palette, List.of(), newUndoSegment, out, safeIdx, stiltIdx);
                        pausedDescription = "";
                        setupBossBar(pb);
                        startBuildTask();
                        notifyOwner(activeJob, "§a✔ تم استئناف المشروع المحفوظ من البلوكة " + safeIdx + ".");
                    } catch (IOException ex) {
                        if (requesterId != null) sendAsync(requesterId, "§cفشل إنشاء سجل الاستكمال: " + safeMessage(ex));
                    }
                });
            } catch (Exception ex) {
                if (requesterId != null) sendAsync(requesterId, "§cتعذّر استئناف المشروع: " + safeMessage(ex));
            }
        });
    }

    // =========================================================================
    // 5. Hardened Remote Download, ZIP-Slip Extraction & Codec Dispatch
    // =========================================================================
    private record ExtractedSchematic(String fileName, byte[] bytes, boolean isLitematic) {}

    private ExtractedSchematic extractSchematic(byte[] bytes, String nameHint) throws IOException {
        boolean isZip = bytes.length >= 4 && bytes[0] == 'P' && bytes[1] == 'K';
        if (!isZip) {
            boolean isLite = nameHint.toLowerCase(Locale.ROOT).contains(".litematic");
            return new ExtractedSchematic(nameHint, bytes, isLite);
        }
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            int entriesChecked = 0;
            while ((entry = zip.getNextEntry()) != null && ++entriesChecked <= 512) {
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                if (!security.isSafeZipEntryPath(name)) {
                    throw new IOException("تم رفض مسار مشبوه داخل الأرشيف المضغوط (Zip-Slip Guard).");
                }
                String lower = name.toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".schem") && !lower.endsWith(".litematic")) continue;
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int read;
                while ((read = zip.read(buf)) != -1) {
                    if (out.size() + read > config.maxDownloadBytes()) {
                        throw new IOException("الملف داخل ZIP يتجاوز الحد الأقصى للتنزيل.");
                    }
                    out.write(buf, 0, read);
                }
                return new ExtractedSchematic(name, out.toByteArray(), lower.endsWith(".litematic"));
            }
        }
        throw new IOException("لم أجد أي ملف .schem أو .litematic صالح داخل الأرشيف المضغوط.");
    }

    private BlueprintData decodeBlueprint(String filename, byte[] bytes) throws IOException {
        boolean isLite = filename.toLowerCase(Locale.ROOT).endsWith(".litematic");
        if (isLite) {
            if (!config.supportsLitematic()) throw new IOException("استيراد .litematic معطّل في الإعدادات.");
            return LitematicParser.parse(filename, bytes, config.maxDownloadBytes(),
                    config.maxBlocksPerBuild(), config.maxDimension());
        }
        if (!config.supportsSchem()) throw new IOException("استيراد .schem معطّل في الإعدادات.");
        try {
            return SchematicCodec.parseSpongeSchematic(filename, bytes, config.maxDownloadBytes(),
                    config.maxBlocksPerBuild(), config.maxDimension());
        } catch (IOException schemErr) {
            // Auto-detect Litematica structure if extension was missing in direct URL
            if (config.supportsLitematic()) {
                try {
                    return LitematicParser.parse(filename, bytes, config.maxDownloadBytes(),
                            config.maxBlocksPerBuild(), config.maxDimension());
                } catch (IOException ignored) {
                }
            }
            throw schemErr;
        }
    }

    private String saveValidatedSchematic(String suggestedName, byte[] data, boolean isLitematic) throws IOException {
        String base = security.sanitizeFileName(suggestedName.replaceFirst("(?i)\\.(schem|litematic|zip)$", ""));
        if (base.isBlank()) base = "blueprint-" + System.currentTimeMillis();
        String ext = isLitematic ? ".litematic" : ".schem";
        String fileName = base.toLowerCase(Locale.ROOT).endsWith(ext) ? base : base + ext;
        Path target = schematicsDir.resolve(fileName).normalize();
        if (!target.startsWith(schematicsDir)) throw new IOException("مسار حفظ المخطط مرفوض.");
        Files.write(target, data);
        return target.getFileName().toString();
    }

    private byte[] download(URI uri, long maxBytes, int redirectDepth) throws Exception {
        if (redirectDepth > 4) throw new IOException("تجاوز عدد التحويلات (Redirects) المسموح.");
        HttpRequest req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(25))
                .header("User-Agent", "RoyalEmpireRONAN/18.0 (Java25-Paper26.3)")
                .GET().build();
        HttpResponse<InputStream> resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
        if (resp.statusCode() >= 300 && resp.statusCode() < 400) {
            resp.body().close();
            String location = resp.headers().firstValue("Location")
                    .orElseThrow(() -> new IOException("Redirect without Location header"));
            URI redirected = security.validateAndResolveRemoteUri(uri.resolve(location).toString());
            return download(redirected, maxBytes, redirectDepth + 1);
        }
        if (resp.statusCode() != 200) {
            resp.body().close();
            throw new IOException("HTTP " + resp.statusCode());
        }
        long declared = resp.headers().firstValueAsLong("Content-Length").orElse(-1L);
        if (declared > maxBytes) {
            resp.body().close();
            throw new IOException("حجم الملف المعلن يتجاوز الحد المسموح.");
        }
        try (InputStream in = resp.body(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > maxBytes) throw new IOException("حجم الملف تجاوز الحد المسموح أثناء التحميل.");
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    private JsonObject getJson(URI uri, String accept) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(18))
                .header("Accept", accept).header("User-Agent", "RoyalEmpireRONAN/18.0")
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) throw new IOException("HTTP " + resp.statusCode());
        return JsonParser.parseString(resp.body()).getAsJsonObject();
    }

    private JsonArray getJsonArray(URI uri) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(18))
                .header("Accept", "application/json").header("User-Agent", "RoyalEmpireRONAN/18.0")
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) throw new IOException("HTTP " + resp.statusCode());
        return JsonParser.parseString(resp.body()).getAsJsonArray();
    }

    private void clearActiveState() {
        try { Files.deleteIfExists(stateFile); } catch (IOException ignored) {}
        pausedDescription = "";
    }

    private void flushAndClose(BuildJob job) {
        try { job.undo.flush(); job.undo.close(); } catch (IOException ignored) {}
    }

    private long lastModified(Path path) {
        try { return Files.getLastModifiedTime(path).toMillis(); } catch (IOException e) { return 0L; }
    }

    private void notifyOwner(BuildJob job, String msg) {
        sendAsync(job.pending.ownerId(), msg);
    }

    private void sendAsync(UUID playerId, String msg) {
        if (playerId == null || closed || !plugin.isEnabled()) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (closed || !plugin.isEnabled()) return;
            Player p = Bukkit.getPlayer(playerId);
            if (p != null && p.isOnline()) p.sendMessage(msg);
        });
    }

    private static String stringValue(JsonObject obj, String key, String fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        JsonElement el = obj.get(key);
        return el.isJsonPrimitive() ? el.getAsString() : fallback;
    }

    private static String safeMessage(Exception e) {
        String m = e.getMessage();
        if (m == null || m.isBlank()) return e.getClass().getSimpleName();
        String scrubbed = m.replaceAll("https?://\\S+", "[remote-url]").replaceAll("[\\r\\n]+", " ");
        return scrubbed.length() <= 160 ? scrubbed : scrubbed.substring(0, 159) + "…";
    }
}
