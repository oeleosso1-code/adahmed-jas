package com.royalempire.ronan.gui;

import com.royalempire.ronan.architect.ArchitectEngine;
import com.royalempire.ronan.core.RonanConfig;
import com.royalempire.ronan.gui.RonanMenuHolder.MenuType;
import com.royalempire.ronan.justice.JusticeManager;
import com.royalempire.ronan.justice.JusticeManager.InvestigationCase;
import com.royalempire.ronan.justice.RankManager;
import com.royalempire.ronan.npc.RonanNpcManager;
import com.royalempire.ronan.security.SecurityGuard;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

/**
 * Unified Compass GUI for both Java Edition and Geyser/Floodgate Bedrock.
 * Every inventory uses an immutable RonanMenuHolder bound to the viewer UUID so
 * menu spoofing via renamed chests/plugins is structurally impossible.
 */
public final class CompassMenuManager implements Listener {

    public static final class BuilderSelection {
        public Location pos1;
        public Location pos2;
    }

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final SecurityGuard security;
    private final RankManager rankManager;
    private final JusticeManager justice;
    private final RonanNpcManager npcManager;
    private final ArchitectEngine architect;
    private final ExecutorService virtualExecutor;

    private final Map<UUID, Long> lastMenuOpenTick = new ConcurrentHashMap<>();
    private final Map<UUID, String> pendingChatMode = new ConcurrentHashMap<>();
    private final Map<UUID, String> selectedTargetAdmin = new ConcurrentHashMap<>();
    private final Map<UUID, BuilderSelection> builderSelections = new ConcurrentHashMap<>();
    private volatile String lastBrainReport = "لم يُجرَ تحليل عقل مدبر بعد. شغّل /ronan brain.";

    public CompassMenuManager(
            JavaPlugin plugin,
            RonanConfig config,
            SecurityGuard security,
            RankManager rankManager,
            JusticeManager justice,
            RonanNpcManager npcManager,
            ArchitectEngine architect,
            ExecutorService virtualExecutor
    ) {
        this.plugin = plugin;
        this.config = config;
        this.security = security;
        this.rankManager = rankManager;
        this.justice = justice;
        this.npcManager = npcManager;
        this.architect = architect;
        this.virtualExecutor = virtualExecutor;
    }

    public BuilderSelection getSelection(Player player) {
        return builderSelections.computeIfAbsent(player.getUniqueId(), k -> new BuilderSelection());
    }

    public String consumePendingChatMode(UUID uuid) {
        return pendingChatMode.remove(uuid);
    }

    public void cleanupPlayer(UUID uuid) {
        lastMenuOpenTick.remove(uuid);
        pendingChatMode.remove(uuid);
        selectedTargetAdmin.remove(uuid);
    }

    public void ensurePlayerCompass(Player player) {
        PlayerInventory inv = player.getInventory();
        if (!inv.contains(Material.COMPASS)) {
            inv.addItem(guiItem(Material.COMPASS, "§6§lبوصلة RONAN §7(v18)",
                    "§eاضغط كليك يمين لفتح القائمة", "§bمتوافقة مع Java & Bedrock"));
        }
        if (security.isAdmin(player) && !inv.contains(Material.WOODEN_AXE)) {
            inv.addItem(guiItem(Material.WOODEN_AXE, "§d§lفأس التحديد 3D §7(Pos1 / Pos2)"));
        }
    }

    public void triggerCompassMenu(Player player) {
        long nowT = Bukkit.getCurrentTick();
        long prevT = lastMenuOpenTick.getOrDefault(player.getUniqueId(), -100L);
        if (nowT - prevT < 10) return;
        lastMenuOpenTick.put(player.getUniqueId(), nowT);

        if (security.isAdmin(player)) {
            openSupremeAdminHub(player);
        } else {
            openCitizenPortalMenu(player);
        }
    }

    private Inventory createBoundInventory(Player viewer, MenuType type, int size, String title, String targetPlayer) {
        RonanMenuHolder holder = new RonanMenuHolder(type, viewer.getUniqueId(), targetPlayer);
        Inventory inv = Bukkit.createInventory(holder, size, title);
        holder.bindInventory(inv);
        return inv;
    }

    public void openCitizenPortalMenu(Player player) {
        Inventory inv = createBoundInventory(player, MenuType.CITIZEN_PORTAL, 27, "§6§lبوابة المواطن — RONAN v18", null);
        inv.setItem(10, guiItem(Material.ENDER_PEARL, "§b§lالعودة إلى نقطة العالم", "§7انتقال آمن إلى نقطة ظهور العالم"));
        inv.setItem(13, guiItem(Material.NETHER_STAR, "§e§lبطاقتك",
                "§7الرتبة: " + rankManager.getPlayerRankTitle(player),
                "§7الخبرة: §b" + rankManager.getXp(player) + " XP",
                "§7مرات القبض: §6" + justice.getHunterCaptureCount(player.getUniqueId())));
        inv.setItem(16, guiItem(Material.COMPASS, "§6§lحالة الحارس RONAN",
                "§7الوضع: " + (config.isRonanEnabled() ? "§aمراقبة نشطة" : "§cمتوقف"),
                "§7المتصلون: §e" + Bukkit.getOnlinePlayers().size(),
                "§7المطلوبون: §c" + justice.wantedPlayers().size()));
        player.openInventory(inv);
    }

    public void openSupremeAdminHub(Player player) {
        Inventory inv = createBoundInventory(player, MenuType.SUPREME_ADMIN_HUB, 27, "§6§lمركز قيادة RONAN v18", null);
        inv.setItem(1, guiItem(Material.NETHER_STAR, "§d§l1. المهندس المعماري AI (متعدد الطبقات)",
                "§7انقر واكتب وصف المبنى (قصر، مسجد، قلعة، ناطحة سحاب...)"));
        inv.setItem(3, guiItem(Material.ENDER_EYE, "§5§l2. عقل RONAN المدبر ومفاتيح OpenAI",
                "§7المفتاح النشط: §b" + architect.openAiDirector().activeKeyLabel(),
                "§7تحليل حالة السيرفر بأمان عبر Virtual Threads"));
        inv.setItem(5, guiItem(Material.COMPASS, "§b§l3. رادار اللاعبين والعدالة",
                "§7إدارة المتصلين (Java & Bedrock): سجن / نفي / إفراج"));
        inv.setItem(7, guiItem(Material.WRITABLE_BOOK, "§c§l4. محرك التحقيق الجنائي",
                "§7فحص سجل التكسير والقتال وحساب درجة الاشتباه"));
        inv.setItem(10, guiItem(Material.CLOCK, "§e§l5. التراجع الآمن (Guarded Rollback)",
                "§7استرجاع آخر 30 دقيقة حولك مع حماية الصناديق"));
        inv.setItem(12, guiItem(Material.WOODEN_AXE, "§2§l6. محرر البناء الحر 3D",
                "§7Pos1 / Pos2، بناء كرة/قبة/هرم، وتراجع Undo"));
        inv.setItem(14, guiItem(Material.CROSSBOW, "§4§l7. مركز المطاردة والمطلوبين",
                "§7قائمة المطلوبين ومكافآت صائدي المجرمين"));
        inv.setItem(16, guiItem(Material.IRON_CHESTPLATE, "§9§l8. وضع مرافقة الحارس RONAN",
                "§7الحالة: " + (config.followNearestPlayer() ? "§aمرافقة أقرب لاعب" : "§eدورية عامة")));
        inv.setItem(19, guiItem(Material.LIME_DYE, "§a§lتأكيد معاينة البناء (/ronan confirm)",
                "§7بدء بناء المخطط المعروض بالجسيمات فوراً"));
        inv.setItem(22, guiItem(Material.BEACON, "§3§l9. التحكم بالسيرفر والتنقل",
                "§7صباح، طقس صحو، تنظيف الوحوش، وحالة NPC"));
        inv.setItem(25, guiItem(Material.FIREWORK_ROCKET, "§b§lتبديل وضع التوربو (/ronan turbo)",
                "§7تحسين سرعة البناء التكيفي مع حماية 20 TPS"));
        player.openInventory(inv);
    }

    public void openPlayersJusticeGui(Player admin) {
        Inventory inv = createBoundInventory(admin, MenuType.PLAYERS_JUSTICE, 27, "§b§lرادار اللاعبين والعدالة", null);
        int slot = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (slot >= 27) break;
            String tag = security.isBedrockPlayer(p) ? "§a[Bedrock]" : "§b[Java]";
            inv.setItem(slot++, guiItem(Material.PLAYER_HEAD, "§e" + p.getName() + " " + tag,
                    "§7الموقع: §f" + p.getLocation().getBlockX() + ", " + p.getLocation().getBlockY() + ", " + p.getLocation().getBlockZ(),
                    "§eاضغط لإدارة اللاعب"));
        }
        admin.openInventory(inv);
    }

    public void openWantedPlayersGui(Player admin) {
        Inventory inv = createBoundInventory(admin, MenuType.WANTED_PLAYERS, 54, "§4§lقائمة المطلوبين", null);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (slot >= 54) break;
            if (!justice.isWanted(target.getName())) continue;
            String key = target.getName().toLowerCase(Locale.ROOT);
            inv.setItem(slot++, guiItem(Material.PLAYER_HEAD, "§c" + target.getName(),
                    "§7قيمة المطاردة: §e" + justice.wantedBounties().getOrDefault(key, 1),
                    "§7الموقع: §f" + target.getLocation().getBlockX() + ", " + target.getLocation().getBlockY() + ", " + target.getLocation().getBlockZ(),
                    "§eاستخدم /ronan capture " + target.getName()));
        }
        if (slot == 0) inv.setItem(22, guiItem(Material.BARRIER, "§aلا يوجد مطلوبون حالياً"));
        admin.openInventory(inv);
    }

    public void openSinglePlayerActionsGui(Player admin, String targetName) {
        selectedTargetAdmin.put(admin.getUniqueId(), targetName);
        Inventory inv = createBoundInventory(admin, MenuType.SINGLE_PLAYER_ACTIONS, 27, "§eإدارة اللاعب: " + targetName, targetName);
        inv.setItem(10, guiItem(Material.ENDER_PEARL, "§aالانتقال إلى اللاعب فوراً"));
        inv.setItem(11, guiItem(Material.IRON_BARS, "§cسجن مؤقت في الزنزانة (10 دقائق)"));
        inv.setItem(12, guiItem(Material.BARRIER, "§4إبعاد مؤقت عن موقع اللعب (10 دقائق)"));
        inv.setItem(14, guiItem(Material.TOTEM_OF_UNDYING, "§2إفراج فوري وإعادة أغراض العهدة"));
        inv.setItem(15, guiItem(Material.IRON_GOLEM_SPAWN_EGG, "§6إرسال RONAN لمراقبة اللاعب"));
        inv.setItem(16, guiItem(Material.WRITABLE_BOOK, "§eفتح ملف تحقيق جنائي فوري"));
        admin.openInventory(inv);
    }

    public void openFree3DEditorGui(Player admin) {
        BuilderSelection sel = getSelection(admin);
        String p1 = sel.pos1 != null ? sel.pos1.getBlockX() + "," + sel.pos1.getBlockY() + "," + sel.pos1.getBlockZ() : "غير محددة";
        String p2 = sel.pos2 != null ? sel.pos2.getBlockX() + "," + sel.pos2.getBlockY() + "," + sel.pos2.getBlockZ() : "غير محددة";
        Inventory inv = createBoundInventory(admin, MenuType.FREE_3D_EDITOR, 27, "§2§lمحرر البناء الحر 3D", null);
        inv.setItem(10, guiItem(Material.LIME_WOOL, "§aتعيين Pos1 عند موقعك", "§7الحالية: §b" + p1));
        inv.setItem(11, guiItem(Material.LIGHT_BLUE_WOOL, "§bتعيين Pos2 عند موقعك", "§7الحالية: §b" + p2));
        inv.setItem(12, guiItem(Material.SMOOTH_QUARTZ, "§dبناء كرة كوارتز داخل التحديد"));
        inv.setItem(13, guiItem(Material.GLASS, "§bبناء قبة زجاجية مفرغة داخل التحديد"));
        inv.setItem(14, guiItem(Material.GOLD_BLOCK, "§6بناء هرم ذهبي داخل التحديد"));
        inv.setItem(15, guiItem(Material.STONE_BRICKS, "§7بناء جدران حجرية حول التحديد"));
        inv.setItem(16, guiItem(Material.ARROW, "§eالتراجع عن آخر بناء (Undo)"));
        admin.openInventory(inv);
    }

    public void openServerControlGui(Player admin) {
        Inventory inv = createBoundInventory(admin, MenuType.SERVER_CONTROL, 27, "§3§lالتحكم بالسيرفر والتنقل", null);
        inv.setItem(10, guiItem(Material.GOLD_BLOCK, "§6الانتقال إلى نقطة ظهور العالم"));
        inv.setItem(11, guiItem(Material.DIAMOND_BLOCK, "§eالانتقال إلى موقع RONAN"));
        inv.setItem(12, guiItem(Material.DIAMOND_SWORD, "§dمعلومات العالم المفتوح"));
        inv.setItem(14, guiItem(Material.IRON_GOLEM_SPAWN_EGG, "§aحالة شخصية RONAN Player-NPC"));
        inv.setItem(15, guiItem(Material.SUNFLOWER, "§eضبط الوقت نهاراً + طقس صحو"));
        inv.setItem(16, guiItem(Material.REDSTONE, "§cتنظيف الوحوش المعادية من السيرفر"));
        admin.openInventory(inv);
    }

    public void runSmartBrainAnalysis(Player requester) {
        int playersCount = Bukkit.getOnlinePlayers().size();
        long violations = justice.securityEvents().stream().filter(e -> "DISCIPLINE".equals(e.category())).count();
        long highRisk = justice.investigationCases().stream().filter(c -> c.riskScore() >= 70).count();
        String localReport = "المتصلون=" + playersCount
                + " | سجل البلوكات=" + justice.blockAuditLog().size()
                + " | المخالفات=" + violations
                + " | القضايا عالية الخطورة=" + highRisk;

        if (!architect.openAiDirector().isKeyConfigured(1) && !architect.openAiDirector().isKeyConfigured(2)) {
            lastBrainReport = "التحليل المحلي: " + localReport + " | أضف RONAN_OPENAI_PRIMARY_KEY في بيئة السيرفر.";
            requester.sendMessage("§e[عقل RONAN] §f" + lastBrainReport);
            return;
        }

        UUID reqId = requester.getUniqueId();
        requester.sendMessage("§5§l[عقل RONAN المدبر] §eيرسل الملخص غير الحساس عبر §b"
                + architect.openAiDirector().activeKeyLabel() + " §e(Virtual Thread)...");

        virtualExecutor.execute(() -> {
            String result;
            try {
                result = architect.openAiDirector().analyzeServerHealth(localReport);
            } catch (Exception ex) {
                result = "تعذر الاتصال بـ OpenAI؛ التحليل المحلي: " + localReport;
            }
            lastBrainReport = result;
            Bukkit.getScheduler().runTask(plugin, () -> {
                Player p = Bukkit.getPlayer(reqId);
                if (p != null && p.isOnline()) {
                    p.sendMessage("§6§l[تقرير عقل RONAN المدبر]\n§f" + result);
                }
            });
        });
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof RonanMenuHolder holder)) return;

        event.setCancelled(true);
        if (!holder.viewerId().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        if (holder.menuType() != MenuType.CITIZEN_PORTAL && !security.isAdmin(player)) {
            player.closeInventory();
            player.sendMessage("§cلا تملك صلاحية استخدام لوحة إدارة RONAN.");
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        switch (holder.menuType()) {
            case CITIZEN_PORTAL -> {
                player.closeInventory();
                if (slot == 10) {
                    player.teleport(player.getWorld().getSpawnLocation());
                    player.sendMessage("§a✔ تم نقلك إلى نقطة ظهور العالم.");
                } else if (slot == 16) {
                    player.sendMessage("§6§l[RONAN] §eالمراقبة: §aنشطة §7| المطلوبون: §c"
                            + justice.wantedPlayers().size() + " §7| المتصلون: §a" + Bukkit.getOnlinePlayers().size());
                }
            }
            case WANTED_PLAYERS -> {
                player.closeInventory();
                if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
                    String targetName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                    Player target = Bukkit.getPlayerExact(targetName);
                    if (target != null) {
                        player.sendMessage("§eالمطلوب: §c" + targetName + " §7| استخدم §f/ronan capture " + targetName);
                        if (security.isAdmin(player)) player.teleport(target.getLocation());
                    }
                }
            }
            case SUPREME_ADMIN_HUB -> {
                player.closeInventory();
                switch (slot) {
                    case 1 -> {
                        pendingChatMode.put(player.getUniqueId(), "SMART_BUILD");
                        player.sendMessage("§d§l[المهندس AI v18] §eاكتب الآن في الدردشة وصف المبنى (مثال: §bقصر ملكي رخام 29 §eأو §bمسجد إسلامي 3 طوابق §eأو §bناطحة سحاب 12 طابق§e):");
                    }
                    case 3 -> runSmartBrainAnalysis(player);
                    case 5 -> openPlayersJusticeGui(player);
                    case 7 -> {
                        InvestigationCase c = justice.generateInvestigationCase(player.getName());
                        player.sendMessage("§6§l[" + c.id() + "] تقرير: §e" + c.targetName() + " §7| اشتباه: §c" + c.riskScore() + "% §7| " + c.verdict());
                    }
                    case 10 -> {
                        int[] r = justice.executeRollback("", 30, 40, player.getLocation());
                        player.sendMessage("§a✔ اكتمل Rollback: استعادة §b" + r[0] + " §aبلوكة وحماية §e" + r[1] + " §aخلية محمية.");
                    }
                    case 12 -> openFree3DEditorGui(player);
                    case 14 -> openWantedPlayersGui(player);
                    case 16 -> {
                        boolean next = !config.followNearestPlayer();
                        config.setFollowNearestPlayer(next);
                        player.sendMessage("§9§l[RONAN] §eوضع المرافقة التلقائية: " + (next ? "§aمفعّل" : "§cدورية مفتوحة"));
                    }
                    case 19 -> architect.confirmPreview(player);
                    case 22 -> openServerControlGui(player);
                    case 25 -> {
                        boolean turbo = architect.toggleTurbo();
                        player.sendMessage("§b[RONAN Turbo] §eالوضع السريع: " + (turbo ? "§aمفعّل (تكيفي 20 TPS)" : "§7عادي"));
                    }
                }
            }
            case PLAYERS_JUSTICE -> {
                if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
                    String raw = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                    String targetName = raw.split("\\s+")[0];
                    openSinglePlayerActionsGui(player, targetName);
                }
            }
            case SINGLE_PLAYER_ACTIONS -> {
                player.closeInventory();
                String targetName = holder.targetPlayerName() != null
                        ? holder.targetPlayerName() : selectedTargetAdmin.get(player.getUniqueId());
                if (targetName == null) return;
                Player target = Bukkit.getPlayerExact(targetName);
                switch (slot) {
                    case 10 -> { if (target != null) player.teleport(target.getLocation()); }
                    case 11 -> { if (target != null) justice.sentencePlayer(target, "JAIL", 10, "سجن إداري"); }
                    case 12 -> { if (target != null) justice.sentencePlayer(target, "EXILE", 10, "نفي إداري"); }
                    case 14 -> justice.releasePlayer(targetName, player);
                    case 15 -> {
                        if (target != null) {
                            npcManager.navigateTo(target);
                            player.sendMessage("§6✔ تم توجيه RONAN لمراقبة " + target.getName());
                        }
                    }
                    case 16 -> {
                        InvestigationCase c = justice.generateInvestigationCase(targetName);
                        player.sendMessage("§6§l[" + c.id() + "] §e" + c.targetName() + " §7| اشتباه: §c" + c.riskScore() + "% §7| " + c.verdict());
                    }
                }
            }
            case FREE_3D_EDITOR -> {
                player.closeInventory();
                BuilderSelection sel = getSelection(player);
                Location loc = player.getLocation().getBlock().getLocation();
                switch (slot) {
                    case 10 -> {
                        sel.pos1 = loc;
                        player.sendMessage("§a✔ تم تعيين Pos1 عند (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
                    }
                    case 11 -> {
                        sel.pos2 = loc;
                        player.sendMessage("§b✔ تم تعيين Pos2 عند (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
                    }
                    case 12 -> architect.buildSelectionShape(player, sel.pos1, sel.pos2, "sphere", Material.SMOOTH_QUARTZ, false);
                    case 13 -> architect.buildSelectionShape(player, sel.pos1, sel.pos2, "dome", Material.GLASS, true);
                    case 14 -> architect.buildSelectionShape(player, sel.pos1, sel.pos2, "pyramid", Material.GOLD_BLOCK, false);
                    case 15 -> architect.buildSelectionShape(player, sel.pos1, sel.pos2, "walls", Material.STONE_BRICKS, false);
                    case 16 -> architect.undoLastBuild(player);
                }
            }
            case SERVER_CONTROL -> {
                player.closeInventory();
                World w = player.getWorld();
                switch (slot) {
                    case 10 -> player.teleport(w.getSpawnLocation());
                    case 11 -> player.teleport(npcManager.isNpcActive() ? npcManager.entity().getLocation() : w.getSpawnLocation());
                    case 12 -> player.sendMessage("§eالعالم مفتوح بالكامل مع حماية ذكية ودعم .schem / .litematic.");
                    case 14 -> player.sendMessage(npcManager.isNpcActive() ? "§aRONAN NPC نشط ويتحرك." : "§cRONAN NPC غير متاح؛ تحقق من Citizens.");
                    case 15 -> {
                        w.setTime(1000L);
                        w.setStorm(false);
                        player.sendMessage("§a✔ تم ضبط الوقت نهاراً والطقس صحو.");
                    }
                    case 16 -> {
                        int removed = 0;
                        for (Entity e : w.getEntities()) {
                            if (e instanceof Monster) {
                                e.remove();
                                removed++;
                            }
                        }
                        player.sendMessage("§a✔ تم تنظيف " + removed + " من الوحوش المعادية.");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof RonanMenuHolder) {
            event.setCancelled(true);
        }
    }

    public static ItemStack guiItem(Material mat, String name, String... lore) {
        ItemStack is = new ItemStack(mat);
        ItemMeta meta = is.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore.length > 0) meta.setLore(Arrays.asList(lore));
            is.setItemMeta(meta);
        }
        return is;
    }

    public String lastBrainReport() {
        return lastBrainReport;
    }
}
