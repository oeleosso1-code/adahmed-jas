package com.royalempire.ronan.core;

import com.royalempire.ronan.architect.ArchitectEngine;
import com.royalempire.ronan.architect.BuildModels.SpatialOptions;
import com.royalempire.ronan.architect.SpatialTransform;
import com.royalempire.ronan.gui.CompassMenuManager;
import com.royalempire.ronan.justice.JusticeManager;
import com.royalempire.ronan.justice.JusticeManager.InvestigationCase;
import com.royalempire.ronan.justice.RankManager;
import com.royalempire.ronan.security.SecurityGuard;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Clean modular command router and smart tab-completer for /ronan.
 * Enforces sliding cooldowns, permission boundaries, and spatial flag parsing
 * (--now, --rotate <0|90|180|270|auto>, --mirror, --replace CONFIRM).
 */
public final class CommandRouter implements CommandExecutor, TabCompleter {

    private static final List<String> PUBLIC_SUBS = List.of("open", "uuid", "rank", "ranks", "wanted", "capture");
    private static final List<String> ADMIN_SUBS = List.of(
            "open", "uuid", "rank", "ranks", "wanted", "capture",
            "ai", "build", "autobuild", "preview", "confirm", "cancelpreview",
            "search", "fetch", "import", "schematics", "buildfile",
            "buildstatus", "pausebuild", "resumebuild", "turbo", "undo",
            "brain", "keys", "switchkey", "investigate", "rollback", "admin"
    );

    private final RonanConfig config;
    private final SecurityGuard security;
    private final RankManager rankManager;
    private final JusticeManager justice;
    private final ArchitectEngine architect;
    private final CompassMenuManager menus;

    public CommandRouter(
            RonanConfig config,
            SecurityGuard security,
            RankManager rankManager,
            JusticeManager justice,
            ArchitectEngine architect,
            CompassMenuManager menus
    ) {
        this.config = config;
        this.security = security;
        this.rankManager = rankManager;
        this.justice = justice;
        this.architect = architect;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Use /ronan in-game.");
            return true;
        }
        if (!security.allowCommand(player)) {
            player.sendMessage("§eمهلاً، انتظر لحظة قبل إعادة تنفيذ الأمر.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("open") || args[0].equalsIgnoreCase("menu")) {
            menus.ensurePlayerCompass(player);
            menus.triggerCompassMenu(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "uuid" -> {
                player.sendMessage("§7UUID: §f" + player.getUniqueId());
                return true;
            }
            case "rank" -> {
                rankManager.sendRankInfo(player, justice.getHunterCaptureCount(player.getUniqueId()));
                return true;
            }
            case "ranks" -> {
                rankManager.sendAllRanksDirectory(player);
                return true;
            }
            case "wanted" -> {
                justice.sendWantedList(player);
                return true;
            }
            case "capture" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan capture <اسم اللاعب>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage("§cاللاعب غير متصل.");
                    return true;
                }
                justice.captureWantedPlayer(player, target);
                return true;
            }
        }

        if (!security.isAdmin(player)) {
            player.sendMessage("§cهذا الأمر مخصص للإدارة أو الإمبراطور فقط.");
            return true;
        }

        switch (sub) {
            case "admin" -> {
                menus.ensurePlayerCompass(player);
                menus.triggerCompassMenu(player);
            }
            case "ai", "build" -> {
                if (args.length < 2) {
                    player.sendMessage("§eمثال: §f/ronan " + sub + " قصر ملكي رخام 29 [--now] [--rotate 90] [--mirror]");
                    return true;
                }
                long wait = security.remainingArchitectCooldownSeconds(player);
                if (wait > 0) {
                    player.sendMessage("§eانتظر " + wait + " ثانية قبل إرسال طلب معماري جديد.");
                    return true;
                }
                ParsedFlags parsed = parseFlagsAndPrompt(args, 1, player);
                if (parsed.prompt().isBlank()) {
                    player.sendMessage("§cأدخل وصف المبنى المطلوب.");
                    return true;
                }
                architect.startAiOrProceduralBuild(player, parsed.prompt(), sub.equals("ai"), parsed.options());
            }
            case "autobuild" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan autobuild <اسم المشروع> [--now] [--rotate auto]");
                    return true;
                }
                long wait = security.remainingArchitectCooldownSeconds(player);
                if (wait > 0) {
                    player.sendMessage("§eانتظر " + wait + " ثانية قبل البحث من الإنترنت.");
                    return true;
                }
                ParsedFlags parsed = parseFlagsAndPrompt(args, 1, player);
                architect.autoBuildFromInternet(player, parsed.prompt(), parsed.options());
            }
            case "preview" -> architect.showPreviewDetails(player);
            case "confirm" -> architect.confirmPreview(player);
            case "cancelpreview" -> {
                boolean cancelled = architect.previewSession().cancelPreview(player.getUniqueId());
                player.sendMessage(cancelled ? "§eتم إلغاء المعاينة." : "§7لا توجد معاينة نشطة.");
            }
            case "search" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan search <عبارة البحث>");
                    return true;
                }
                architect.searchOnline(player, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
            }
            case "fetch" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan fetch <ModrinthProjectID>");
                    return true;
                }
                architect.fetchModrinthProject(player, args[1]);
            }
            case "import" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan import <رابط HTTPS مباشر (.schem | .litematic | .zip)>");
                    return true;
                }
                architect.importDirectUrl(player, args[1]);
            }
            case "schematics" -> architect.listSchematics(player);
            case "buildfile" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan buildfile <filename> [--rotate 90] [--mirror] [--now] [--replace CONFIRM]");
                    return true;
                }
                ParsedFlags parsed = parseFlagsAndPrompt(args, 2, player);
                if (parsed.replaceRequested() && !parsed.confirmedToken()) {
                    player.sendMessage("§cوضع الاستبدال يتطلب إضافة CONFIRM في آخر الأمر.");
                    return true;
                }
                architect.enqueueFileBuild(player, args[1], parsed.options());
            }
            case "buildstatus" -> architect.showBuildStatus(player);
            case "pausebuild" -> architect.pauseBuild(player);
            case "resumebuild" -> architect.resumeBuild(player);
            case "turbo" -> {
                boolean on = architect.toggleTurbo();
                player.sendMessage("§b[RONAN Turbo] §eالسرعة القصوى: " + (on ? "§aمفعّلة (تكيفي 20 TPS)" : "§7قياسية"));
            }
            case "undo" -> architect.undoLastBuild(player);
            case "brain" -> menus.runSmartBrainAnalysis(player);
            case "keys" -> {
                player.sendMessage("§6§l[مفاتيح OpenAI في RONAN v18.0]");
                player.sendMessage("§eالمفتاح الأول: §a" + architect.openAiDirector().maskKey("RONAN_OPENAI_PRIMARY_KEY"));
                player.sendMessage("§eالمفتاح الثاني: §a" + architect.openAiDirector().maskKey("RONAN_OPENAI_SECONDARY_KEY"));
                player.sendMessage("§eالنشط حالياً: §b" + architect.openAiDirector().activeKeyLabel());
            }
            case "switchkey" -> {
                int cur = config.activeKeyIndex();
                int next = cur == 1 ? 2 : 1;
                if (!architect.openAiDirector().isKeyConfigured(next)) {
                    player.sendMessage("§cالمفتاح البديل غير مضبوط في متغير البيئة.");
                    return true;
                }
                config.setActiveKeyIndex(next);
                player.sendMessage("§a✔ تم التبديل إلى: §6" + architect.openAiDirector().activeKeyLabel());
            }
            case "investigate" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan investigate <PlayerName>");
                    return true;
                }
                InvestigationCase c = justice.generateInvestigationCase(args[1]);
                player.sendMessage("§6§l[" + c.id() + "] §e" + c.targetName() + " §7| اشتباه: §c" + c.riskScore() + "% §7| " + c.verdict());
            }
            case "rollback" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan rollback <PlayerName> [الدقائق 1-10080]");
                    return true;
                }
                int mins = 30;
                if (args.length >= 3) {
                    try {
                        mins = Math.max(1, Math.min(10_080, Integer.parseInt(args[2])));
                    } catch (NumberFormatException ex) {
                        player.sendMessage("§cقيمة الدقائق غير صالحة.");
                        return true;
                    }
                }
                int[] r = justice.executeRollback(args[1], mins, 0, player.getLocation());
                player.sendMessage("§a✔ Rollback: استعادة §b" + r[0] + " §aبلوكة وحماية §e" + r[1] + " §aخلية محمية.");
            }
            default -> player.sendMessage("§eالأوامر: §f/ronan open | rank | ranks | wanted | capture | ai | build | autobuild | confirm | search | fetch | import | schematics | buildfile | buildstatus | pausebuild | resumebuild | turbo | undo | brain | keys | switchkey | investigate | rollback");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player p)) return List.of();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> pool = security.isAdmin(p) ? ADMIN_SUBS : PUBLIC_SUBS;
            return pool.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length >= 2 && security.isAdmin(p)) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("ai") || sub.equals("build") || sub.equals("autobuild") || sub.equals("buildfile")) {
                String last = args[args.length - 1].toLowerCase(Locale.ROOT);
                return List.of("--now", "--rotate", "--mirror", "--replace", "CONFIRM")
                        .stream().filter(f -> f.toLowerCase(Locale.ROOT).startsWith(last)).toList();
            }
        }
        return List.of();
    }

    private record ParsedFlags(String prompt, SpatialOptions options, boolean replaceRequested, boolean confirmedToken) {}

    private ParsedFlags parseFlagsAndPrompt(String[] args, int startIdx, Player player) {
        List<String> words = new ArrayList<>();
        boolean autoRotate = config.autoRotateToPlayer();
        int rotDeg = SpatialTransform.snapYawToRotationDegrees(player.getLocation().getYaw());
        boolean mirror = false;
        boolean skipPreview = false;
        boolean turbo = false;
        boolean replace = false;
        boolean confirmed = false;

        for (int i = startIdx; i < args.length; i++) {
            String token = args[i];
            if (token.equalsIgnoreCase("--now")) {
                skipPreview = true;
            } else if (token.equalsIgnoreCase("--mirror")) {
                mirror = true;
            } else if (token.equalsIgnoreCase("--turbo")) {
                turbo = true;
            } else if (token.equalsIgnoreCase("--replace")) {
                replace = true;
            } else if (token.equals("CONFIRM")) {
                confirmed = true;
            } else if (token.equalsIgnoreCase("--rotate") && i + 1 < args.length) {
                String next = args[++i];
                if (next.equalsIgnoreCase("auto")) {
                    autoRotate = true;
                } else {
                    try {
                        rotDeg = SpatialTransform.normalizeDeg(Integer.parseInt(next));
                        autoRotate = false;
                    } catch (NumberFormatException ignored) {
                    }
                }
            } else {
                words.add(token);
            }
        }

        SpatialOptions opts = new SpatialOptions(
                rotDeg, autoRotate, mirror,
                true, config.terrainSnapPillars(),
                replace && config.allowReplaceMode() && confirmed,
                skipPreview, turbo
        );
        return new ParsedFlags(String.join(" ", words), opts, replace, confirmed);
    }
}
