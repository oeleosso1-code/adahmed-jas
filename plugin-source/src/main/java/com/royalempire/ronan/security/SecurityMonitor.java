package com.royalempire.ronan.security;

import com.royalempire.ronan.architect.ArchitectEngine;
import com.royalempire.ronan.architect.BuildModels.SpatialOptions;
import com.royalempire.ronan.core.RonanConfig;
import com.royalempire.ronan.gui.CompassMenuManager;
import com.royalempire.ronan.justice.JusticeManager;
import com.royalempire.ronan.justice.JusticeManager.FrozenState;
import com.royalempire.ronan.justice.RankManager;
import com.royalempire.ronan.npc.RonanNpcManager;
import com.royalempire.ronan.storage.PersistentStorage.EscrowEntry;
import com.royalempire.ronan.storage.PersistentStorage.Sentence;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime World Security Monitor & Radar Loop:
 * - Enforces Jail/Exile containment, freeze lock, banned item scanner, and movement-exempt speed radar
 * - Protects RONAN NPC and Safe Spawn PvP zone
 * - Routes compass interactions, Pos1/Pos2 selection axe, and AI chat input
 */
public final class SecurityMonitor implements Listener {

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final SecurityGuard security;
    private final RankManager rankManager;
    private final JusticeManager justice;
    private final RonanNpcManager npcManager;
    private final ArchitectEngine architect;
    private final CompassMenuManager menus;

    private final Map<String, List<Long>> recentActionTicks = new ConcurrentHashMap<>();
    private final Map<String, Long> lastDamageOrPearlTick = new ConcurrentHashMap<>();
    private final Map<String, Integer> highSpeedStreak = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSneakTick = new ConcurrentHashMap<>();

    private long tickCounter = 0L;

    public SecurityMonitor(
            JavaPlugin plugin,
            RonanConfig config,
            SecurityGuard security,
            RankManager rankManager,
            JusticeManager justice,
            RonanNpcManager npcManager,
            ArchitectEngine architect,
            CompassMenuManager menus
    ) {
        this.plugin = plugin;
        this.config = config;
        this.security = security;
        this.rankManager = rankManager;
        this.justice = justice;
        this.npcManager = npcManager;
        this.architect = architect;
        this.menus = menus;
    }

    public void initializePlayer(Player player, boolean announce) {
        rankManager.updatePlayerDisplayName(player);
        menus.ensurePlayerCompass(player);
        if (announce) {
            if (security.isAdmin(player)) {
                player.sendMessage("§6§l[Royal Empire RONAN v18.0] §aتم تفعيل نظام الإدارة والمهندس المعماري AI. استخدم §bالبوصلة §aأو §e/ronan ai§a.");
            } else {
                player.sendMessage("§6§l[مرحباً بك] §eافتح §bالبوصلة §eلعرض رتبتك وحالة الحارس والعدالة!");
            }
        }
    }

    public void startRadarLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tickCounter += 10L;
                long nowSec = JusticeManager.nowSec();

                if (tickCounter % 600L == 0L) {
                    justice.saveAsync();
                }
                if (tickCounter % 100L == 0L) {
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        rankManager.updatePlayerDisplayName(online);
                    }
                }

                for (Map.Entry<String, EscrowEntry> e : new ArrayList<>(justice.playerEscrowVault().entrySet())) {
                    if (nowSec >= e.getValue().untilSec()) {
                        Player p = Bukkit.getPlayerExact(e.getKey());
                        if (p != null) {
                            justice.restoreFromEscrow(p);
                        }
                    }
                }

                for (Player player : Bukkit.getOnlinePlayers()) {
                    Location loc = player.getLocation();

                    Sentence s = justice.activeSentences().get(player.getName());
                    if (s != null && !security.isAdmin(player)) {
                        if (nowSec >= s.untilSec()) {
                            justice.releasePlayer(player.getName(), null);
                            continue;
                        }
                        long rem = s.untilSec() - nowSec;
                        if ("JAIL".equals(s.type())) {
                            Location jail = config.jailLocation(player.getWorld());
                            if (Math.hypot(loc.getX() - jail.getX(), loc.getZ() - jail.getZ()) > config.jailRadius()) {
                                player.teleport(jail);
                            }
                            player.sendActionBar("§4§l[سجن RONAN] §eمتبقي: §c" + rem + " ثانية");
                        } else if ("EXILE".equals(s.type())) {
                            Location exile = config.exileLocation(player.getWorld());
                            if (loc.distanceSquared(exile) > 100.0) {
                                player.teleport(exile);
                            }
                            player.sendActionBar("§4§l[إبعاد RONAN] §eمتبقي: §c" + rem + " ثانية");
                        }
                        continue;
                    }

                    FrozenState f = justice.frozenPlayers().get(player.getName());
                    if (f != null && !security.isAdmin(player)) {
                        if (nowSec >= f.untilSec()) {
                            justice.frozenPlayers().remove(player.getName());
                            player.sendMessage("§a✔ انتهت مدة التجميد المؤقت.");
                        } else {
                            player.teleport(f.loc());
                            player.sendActionBar("§c§l[مجمد بأمر RONAN] §eمتبقي " + (f.untilSec() - nowSec) + " ثانية");
                            continue;
                        }
                    }

                    if (config.itemScannerEnabled() && tickCounter % 20L == 0L) {
                        PlayerInventory inv = player.getInventory();
                        for (int i = 0; i < inv.getSize(); i++) {
                            ItemStack it = inv.getItem(i);
                            if (it != null && SecurityGuard.BANNED_PLAYER_ITEMS.contains(it.getType())) {
                                String badName = it.getType().name().toLowerCase(Locale.ROOT);
                                justice.recordSecurityEvent(player.getName(), "BANNED_ITEM", "مادة محظورة: " + badName, loc);
                                if (security.isAdmin(player)) {
                                    justice.alertAdmins("§e[رادار RONAN] §cمادة محظورة لدى الأدمن " + player.getName() + ": " + badName);
                                } else {
                                    inv.setItem(i, null);
                                    player.sendMessage("§c§l[رادار RONAN] §eتم سحب مادة محظورة: §b" + badName);
                                    justice.applyGraduatedDiscipline(player, "حيازة مادة محظورة (" + badName + ")", loc);
                                }
                            }
                        }
                    }

                    if (config.speedRadarEnabled()) {
                        boolean recentHit = Bukkit.getCurrentTick() - lastDamageOrPearlTick.getOrDefault(player.getName(), -200L) <= 60;
                        if (!recentHit && !isMovementExempt(player)) {
                            double horizSpeed = Math.hypot(player.getVelocity().getX(), player.getVelocity().getZ());
                            if (horizSpeed > 1.55) {
                                int streak = highSpeedStreak.getOrDefault(player.getName(), 0) + 1;
                                highSpeedStreak.put(player.getName(), streak);
                                if (streak >= 3) {
                                    highSpeedStreak.put(player.getName(), 0);
                                    String detail = String.format(Locale.ROOT, "سرعة حركة غير طبيعية (%.2f)", horizSpeed);
                                    if (security.isAdmin(player)) {
                                        justice.recordSecurityEvent(player.getName(), "SPEED_REVIEW", detail, loc);
                                    } else {
                                        justice.applyGraduatedDiscipline(player, detail, loc);
                                    }
                                }
                            } else {
                                highSpeedStreak.put(player.getName(), 0);
                            }
                        } else {
                            highSpeedStreak.put(player.getName(), 0);
                        }
                    }
                }

                if (config.isRonanEnabled()) {
                    npcManager.tickAi();
                }
            }
        }.runTaskTimer(plugin, 20L, 10L);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!joined.isOnline()) return;
            initializePlayer(joined, true);
            Sentence sentence = justice.activeSentences().get(joined.getName());
            long now = JusticeManager.nowSec();
            if (sentence != null && sentence.untilSec() > now && !security.isAdmin(joined)) {
                joined.teleport(config.jailLocation(joined.getWorld()));
                joined.sendMessage("§cلا تزال عقوبتك سارية. المتبقي: " + (sentence.untilSec() - now) + " ثانية.");
            } else if (sentence == null && justice.playerEscrowVault().containsKey(joined.getName())) {
                justice.restoreFromEscrow(joined);
            }
        }, 20L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        security.cleanupPlayer(uuid);
        menus.cleanupPlayer(uuid);
        lastSneakTick.remove(uuid);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null) return;

        if (item.getType() == Material.COMPASS
                && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            menus.triggerCompassMenu(player);
            return;
        }

        if (security.isAdmin(player) && item.getType() == Material.WOODEN_AXE && event.getClickedBlock() != null) {
            event.setCancelled(true);
            CompassMenuManager.BuilderSelection sel = menus.getSelection(player);
            Location loc = event.getClickedBlock().getLocation();
            if (event.getAction() == Action.LEFT_CLICK_BLOCK || sel.pos1 == null) {
                sel.pos1 = loc;
                player.sendMessage("§d§l[محرر 3D] §aPos1: §b(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
            } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                sel.pos2 = loc;
                player.sendMessage("§d§l[محرر 3D] §aPos2: §b(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
            }
        }
    }

    @EventHandler
    public void onPlayerSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player player = event.getPlayer();
        long nowT = Bukkit.getCurrentTick();
        long prev = lastSneakTick.getOrDefault(player.getUniqueId(), -100L);
        lastSneakTick.put(player.getUniqueId(), nowT);
        if (nowT - prev <= 20) {
            menus.ensurePlayerCompass(player);
            menus.triggerCompassMenu(player);
        }
    }

    @EventHandler
    public void onAsyncChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String mode = menus.consumePendingChatMode(player.getUniqueId());
        if ("SMART_BUILD".equals(mode)) {
            event.setCancelled(true);
            String prompt = event.getMessage();
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!security.isAdmin(player)) return;
                SpatialOptions opts = SpatialOptions.defaults(config.autoRotateToPlayer(), false, false, false);
                architect.startAiOrProceduralBuild(player, prompt, true, opts);
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();
        Material mat = event.getBlock().getType();

        if (!security.isAdmin(player)) {
            if (justice.activeSentences().containsKey(player.getName())
                    || justice.breakLockedPlayers().getOrDefault(player.getName(), 0L) > JusticeManager.nowSec()) {
                event.setCancelled(true);
                player.sendMessage("§c§l[RONAN] §eالتكسير معطّل لديك حالياً بسبب عقوبة نشطة!");
                return;
            }
        }

        justice.recordBlockAudit(player.getName(), "BREAK", mat, loc);
        rankManager.awardXp(player, 1);

        if (!security.isAdmin(player)) {
            long nowT = Bukkit.getCurrentTick();
            List<Long> list = recentActionTicks.computeIfAbsent(player.getName(), k -> new ArrayList<>());
            list.removeIf(t -> nowT - t > 200L);
            list.add(nowT);
            int limit = config.suspiciousActionsPer10s();
            if (list.size() >= limit) {
                list.clear();
                justice.applyGraduatedDiscipline(player, "كثافة تكسير غير طبيعية (" + limit + " بلوكة / 10ث)", loc);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();
        Material mat = event.getBlock().getType();

        if (!security.isAdmin(player)) {
            if (justice.activeSentences().containsKey(player.getName())
                    || justice.breakLockedPlayers().getOrDefault(player.getName(), 0L) > JusticeManager.nowSec()) {
                event.setCancelled(true);
                player.sendMessage("§c§l[RONAN] §eالبناء معطّل لديك حالياً بسبب عقوبة نشطة!");
                return;
            }
        }

        justice.recordBlockAudit(player.getName(), "PLACE", mat, loc);
        rankManager.awardXp(player, 2);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player victim) {
            lastDamageOrPearlTick.put(victim.getName(), (long) Bukkit.getCurrentTick());
        }
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) return;
        if (!(byEntity.getDamager() instanceof Player attacker)) return;

        Entity victim = event.getEntity();
        if (npcManager.entity() != null && victim.getUniqueId().equals(npcManager.entity().getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage("§c§l[RONAN] §eممنوع الاعتداء على الحارس RONAN!");
            justice.applyGraduatedDiscipline(attacker, "اعتداء على الحارس RONAN", victim.getLocation());
            return;
        }
        if (victim instanceof Player vp) {
            justice.recordSecurityEvent(attacker.getName(), "COMBAT", "هجوم PvP على " + vp.getName(), vp.getLocation());
            if (config.safeSpawnPvp() && !security.isAdmin(attacker)) {
                Location spawn = vp.getWorld().getSpawnLocation();
                double r = config.safeSpawnRadius();
                if (vp.getLocation().distanceSquared(spawn) <= r * r) {
                    event.setCancelled(true);
                    attacker.sendMessage("§e§l[منطقة آمنة] §fالقتال ممنوع قرب نقطة ظهور العالم.");
                    justice.applyGraduatedDiscipline(attacker, "محاولة اعتداء PvP في منطقة الحماية", attacker.getLocation());
                }
            }
            return;
        }

        if (config.npcProtectionEnabled() && !security.isAdmin(attacker)
                && victim.getScoreboardTags().contains("royal_sentinel")) {
            event.setCancelled(true);
            attacker.sendMessage("§c§l[RONAN] §eممنوع الاعتداء على الحارس RONAN!");
            justice.applyGraduatedDiscipline(attacker, "اعتداء على حارس أو مواطن", victim.getLocation());
        }
    }

    private static boolean isMovementExempt(Player player) {
        if (player.isFlying() || player.isGliding() || player.isInsideVehicle() || player.isSwimming()) {
            return true;
        }
        return player.getActivePotionEffects().stream().anyMatch(effect -> {
            String key = effect.getType().getKey().getKey();
            return key.equals("speed") || key.equals("dolphins_grace") || key.equals("levitation");
        });
    }
}
