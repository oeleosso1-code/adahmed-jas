package com.royalempire.ronan.justice;

import com.royalempire.ronan.core.RonanConfig;
import com.royalempire.ronan.security.SecurityGuard;
import com.royalempire.ronan.storage.PersistentStorage;
import com.royalempire.ronan.storage.PersistentStorage.EscrowEntry;
import com.royalempire.ronan.storage.PersistentStorage.SavedItem;
import com.royalempire.ronan.storage.PersistentStorage.Sentence;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Manages open-world justice: 4-strike progressive discipline, full ItemStack
 * Escrow vault, Jail/Exile sentences, criminal bounties & Hunter captures,
 * forensic investigation cases, and guarded block rollback.
 */
public final class JusticeManager {

    public record BlockAudit(long timeSec, String player, String action, Material mat, int x, int y, int z, String world) {}

    public record SecurityEvent(long timeSec, String player, String category, String detail, int x, int y, int z) {}

    public record FrozenState(Location loc, long untilSec) {}

    public record RollbackChange(int x, int y, int z, Material mat) {}

    public record InvestigationCase(
            String id, String targetName, long createdAtSec,
            int breaks, int places, int valBreaks, int containerTouches,
            int combatEvents, int securityFlags, int riskScore, String verdict, List<String> samples
    ) {}

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final SecurityGuard security;
    private final RankManager rankManager;
    private final PersistentStorage storage;

    private final Map<String, Long> wantedPlayers = new ConcurrentHashMap<>();
    private final Map<String, Integer> wantedBounties = new ConcurrentHashMap<>();
    private final Map<String, Integer> hunterCaptures = new ConcurrentHashMap<>();
    private final Map<UUID, Long> hunterCaptureCooldowns = new ConcurrentHashMap<>();

    private final Map<String, Integer> playerStrikes = new ConcurrentHashMap<>();
    private final Map<String, FrozenState> frozenPlayers = new ConcurrentHashMap<>();
    private final Map<String, Long> breakLockedPlayers = new ConcurrentHashMap<>();
    private final Map<String, EscrowEntry> playerEscrowVault = new ConcurrentHashMap<>();
    private final Map<String, Sentence> activeSentences = new ConcurrentHashMap<>();

    private final Deque<BlockAudit> blockAuditLog = new ArrayDeque<>();
    private final Deque<SecurityEvent> securityEvents = new ArrayDeque<>();
    private final List<InvestigationCase> investigationCases = new ArrayList<>();

    public JusticeManager(
            JavaPlugin plugin,
            RonanConfig config,
            SecurityGuard security,
            RankManager rankManager,
            PersistentStorage storage
    ) {
        this.plugin = plugin;
        this.config = config;
        this.security = security;
        this.rankManager = rankManager;
        this.storage = storage;
    }

    public static long nowSec() {
        return System.currentTimeMillis() / 1000L;
    }

    public void loadState() {
        storage.loadAll(playerStrikes, wantedPlayers, wantedBounties, hunterCaptures, activeSentences, playerEscrowVault);
    }

    public void saveAsync() {
        storage.saveAsync(playerStrikes, wantedPlayers, wantedBounties, hunterCaptures, activeSentences, playerEscrowVault);
    }

    public void saveBlocking() {
        storage.saveBlocking(playerStrikes, wantedPlayers, wantedBounties, hunterCaptures, activeSentences, playerEscrowVault);
    }

    public Map<String, Long> wantedPlayers() { return wantedPlayers; }
    public Map<String, Integer> wantedBounties() { return wantedBounties; }
    public Map<String, Integer> hunterCaptures() { return hunterCaptures; }
    public Map<String, Sentence> activeSentences() { return activeSentences; }
    public Map<String, FrozenState> frozenPlayers() { return frozenPlayers; }
    public Map<String, Long> breakLockedPlayers() { return breakLockedPlayers; }
    public Map<String, EscrowEntry> playerEscrowVault() { return playerEscrowVault; }
    public Deque<BlockAudit> blockAuditLog() { return blockAuditLog; }
    public Deque<SecurityEvent> securityEvents() { return securityEvents; }
    public List<InvestigationCase> investigationCases() { return investigationCases; }

    public int getHunterCaptureCount(UUID uuid) {
        return hunterCaptures.getOrDefault(uuid.toString(), 0);
    }

    public void alertAdmins(String message) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (security.isAdmin(p)) {
                p.sendMessage(message);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            }
        }
    }

    public void recordSecurityEvent(String playerName, String category, String detail, Location loc) {
        securityEvents.addFirst(new SecurityEvent(
                nowSec(), playerName, category, detail,
                loc != null ? loc.getBlockX() : 0,
                loc != null ? loc.getBlockY() : 65,
                loc != null ? loc.getBlockZ() : 0
        ));
        while (securityEvents.size() > 500) {
            securityEvents.removeLast();
        }
    }

    public void recordBlockAudit(String playerName, String action, Material mat, Location loc) {
        blockAuditLog.addFirst(new BlockAudit(
                nowSec(), playerName, action, mat,
                loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(),
                loc.getWorld() != null ? loc.getWorld().getName() : "world"
        ));
        while (blockAuditLog.size() > 4000) {
            blockAuditLog.removeLast();
        }
    }

    public void cleanupExpiredWanted() {
        long now = nowSec();
        boolean changed = false;
        for (Map.Entry<String, Long> entry : new ArrayList<>(wantedPlayers.entrySet())) {
            if (entry.getValue() <= now) {
                wantedPlayers.remove(entry.getKey());
                wantedBounties.remove(entry.getKey());
                changed = true;
            }
        }
        if (changed) saveAsync();
    }

    public boolean isWanted(String playerName) {
        if (playerName == null) return false;
        String key = playerName.toLowerCase(Locale.ROOT);
        Long until = wantedPlayers.get(key);
        if (until == null) return false;
        if (until <= nowSec()) {
            wantedPlayers.remove(key);
            wantedBounties.remove(key);
            saveAsync();
            return false;
        }
        return true;
    }

    public void sendWantedList(Player player) {
        cleanupExpiredWanted();
        player.sendMessage("§4§l[المطلوبون] §7عدد المطلوبين: §c" + wantedPlayers.size());
        if (wantedPlayers.isEmpty()) {
            player.sendMessage("§7لا يوجد مطلوبون في العالم المفتوح حالياً.");
            return;
        }
        for (Map.Entry<String, Long> entry : wantedPlayers.entrySet()) {
            String wantedName = entry.getKey();
            if (entry.getValue() <= nowSec()) continue;
            boolean online = Bukkit.getPlayerExact(wantedName) != null;
            player.sendMessage("§c- " + wantedName + " §7| قيمة المطاردة: §e"
                    + wantedBounties.getOrDefault(wantedName, 1)
                    + (online ? " §a[متصل]" : " §8[غير متصل]"));
        }
    }

    public void markWanted(Player target, String reason) {
        String key = target.getName().toLowerCase(Locale.ROOT);
        wantedPlayers.put(key, nowSec() + config.wantedDurationSeconds());
        wantedBounties.merge(key, 1, Integer::sum);
        saveAsync();
        target.sendMessage("§4§l[RONAN • مطلوب] §cتم إدراجك في قائمة المطلوبين بسبب: §f" + reason);
        alertAdmins("§4§l[مطاردة RONAN] §e" + target.getName() + " §cأصبح مطلوباً. قيمة المطاردة: " + wantedBounties.get(key));
    }

    public void captureWantedPlayer(Player hunter, Player target) {
        if (!security.isHunter(hunter)) {
            hunter.sendMessage("§cرتبة صائد المجرمين مطلوبة لهذا الإجراء.");
            return;
        }
        if (!isWanted(target.getName())) {
            hunter.sendMessage("§eهذا اللاعب ليس مطلوباً حالياً.");
            return;
        }
        if (hunter.getUniqueId().equals(target.getUniqueId())) {
            hunter.sendMessage("§cلا يمكنك القبض على نفسك.");
            return;
        }
        if (security.isAdmin(target)) {
            hunter.sendMessage("§cلا يمكن القبض على حساب إداري محمي عبر نظام المكافآت.");
            return;
        }
        long nowTick = Bukkit.getCurrentTick();
        long cooldownUntil = hunterCaptureCooldowns.getOrDefault(hunter.getUniqueId(), 0L);
        if (nowTick < cooldownUntil) {
            hunter.sendMessage("§eانتظر " + Math.max(1, (cooldownUntil - nowTick + 19) / 20) + " ثانية قبل محاولة قبض أخرى.");
            return;
        }
        double captureDistance = config.captureDistanceBlocks();
        if (!hunter.getWorld().equals(target.getWorld())
                || hunter.getLocation().distanceSquared(target.getLocation()) > captureDistance * captureDistance) {
            hunter.sendMessage("§cاقترب من المطلوب إلى مسافة " + captureDistance + " بلوكات لإتمام القبض.");
            return;
        }
        if (config.requireLineOfSight() && !hunter.hasLineOfSight(target)) {
            hunter.sendMessage("§cيجب أن تكون لديك رؤية مباشرة للمطلوب لإتمام القبض.");
            return;
        }
        String key = target.getName().toLowerCase(Locale.ROOT);
        int bounty = wantedBounties.getOrDefault(key, 1);
        wantedPlayers.remove(key);
        wantedBounties.remove(key);
        hunterCaptureCooldowns.put(hunter.getUniqueId(), nowTick + config.captureCooldownSeconds() * 20L);
        hunterCaptures.merge(hunter.getUniqueId().toString(), 1, Integer::sum);

        int jailMinutes = config.captureJailMinutes();
        sentencePlayer(target, "JAIL", jailMinutes, "تم القبض بواسطة صائد المجرمين " + hunter.getName());
        saveAsync();

        rankManager.awardXp(hunter, config.hunterXpBase() + bounty * 25);
        giveRandomHunterReward(hunter);

        target.sendMessage("§aتم القبض عليك بواسطة صائد المجرمين " + hunter.getName() + "، وتم نقلك إلى السجن لمدة " + jailMinutes + " دقائق.");
        hunter.sendMessage("§6§l[مكافأة صائد المجرمين] §aنجحت المطاردة وحصلت على جائزة عشوائية نادرة!");
        alertAdmins("§6[العدالة] §e" + hunter.getName() + " §aقبض على المطلوب §c" + target.getName());
    }

    private void giveRandomHunterReward(Player hunter) {
        List<ItemStack> rewards = new ArrayList<>();
        rewards.add(new ItemStack(Material.DIAMOND_BLOCK, 3 + ThreadLocalRandom.current().nextInt(3)));
        rewards.add(new ItemStack(Material.NETHERITE_INGOT, 1 + ThreadLocalRandom.current().nextInt(2)));
        rewards.add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1 + ThreadLocalRandom.current().nextInt(2)));
        rewards.add(new ItemStack(Material.TOTEM_OF_UNDYING, 1));

        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        addEnchantmentByKey(sword, "sharpness", 5);
        addEnchantmentByKey(sword, "unbreaking", 3);
        addEnchantmentByKey(sword, "looting", 3);
        rewards.add(sword);

        ItemStack mace = new ItemStack(Material.MACE);
        addEnchantmentByKey(mace, "density", 5);
        addEnchantmentByKey(mace, "unbreaking", 3);
        rewards.add(mace);

        ItemStack trident = new ItemStack(Material.TRIDENT);
        addEnchantmentByKey(trident, "loyalty", 3);
        addEnchantmentByKey(trident, "impaling", 5);
        rewards.add(trident);

        ItemStack armor = new ItemStack(Material.NETHERITE_CHESTPLATE);
        addEnchantmentByKey(armor, "protection", 4);
        addEnchantmentByKey(armor, "unbreaking", 3);
        rewards.add(armor);

        ItemStack prize = rewards.get(ThreadLocalRandom.current().nextInt(rewards.size()));
        Map<Integer, ItemStack> overflow = hunter.getInventory().addItem(prize);
        overflow.values().forEach(item -> hunter.getWorld().dropItemNaturally(hunter.getLocation(), item));
    }

    public static void addEnchantmentByKey(ItemStack item, String key, int level) {
        Enchantment enchantment = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(key));
        if (enchantment != null) {
            item.addUnsafeEnchantment(enchantment, level);
        }
    }

    public int confiscateToEscrow(Player player, int durationSec) {
        PlayerInventory inv = player.getInventory();
        List<SavedItem> saved = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack != null && stack.getType() != Material.AIR && stack.getType() != Material.COMPASS) {
                saved.add(new SavedItem(stack.clone()));
                inv.setItem(i, null);
            }
        }
        if (!saved.isEmpty()) {
            EscrowEntry existing = playerEscrowVault.get(player.getName());
            List<SavedItem> merged = new ArrayList<>();
            if (existing != null) {
                merged.addAll(existing.items());
            }
            merged.addAll(saved);
            playerEscrowVault.put(player.getName(), new EscrowEntry(merged, nowSec() + durationSec));
        }
        return saved.size();
    }

    public boolean restoreFromEscrow(Player player) {
        EscrowEntry entry = playerEscrowVault.remove(player.getName());
        if (entry == null) return false;
        for (SavedItem item : entry.items()) {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(item.stack().clone());
            overflow.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
        }
        saveAsync();
        player.sendMessage("§a§l[عهدة RONAN] §eتمت إعادة جميع أغراضك المحفوظة مع خصائصها وسحرها (" + entry.items().size() + " صنف).");
        return true;
    }

    public void applyGraduatedDiscipline(Player player, String reason, Location loc) {
        if (!config.progressiveDiscipline() || security.isAdmin(player)) return;

        int strikes = playerStrikes.getOrDefault(player.getName(), 0) + 1;
        playerStrikes.put(player.getName(), strikes);
        saveAsync();

        recordSecurityEvent(player.getName(), "DISCIPLINE", reason + " (مخالفة #" + strikes + ")", loc);
        alertAdmins("§c§l[رادار RONAN] §e" + player.getName() + " §7(مخالفة #" + strikes + ") §f» §c" + reason);

        if (strikes == 1) {
            player.sendMessage("§e§l[RONAN - تحذير 1/4] §fرُصد نشاط مخالف! هذا إنذار أول، التزم بقوانين السيرفر.");
        } else if (strikes == 2) {
            frozenPlayers.put(player.getName(), new FrozenState(player.getLocation().clone(), nowSec() + 15));
            player.sendMessage("§6§l[RONAN - تجميد 2/4] §eتم تجميد حركتك لمدة 15 ثانية بسبب تكرار المخالفة!");
        } else if (strikes == 3) {
            breakLockedPlayers.put(player.getName(), nowSec() + 60);
            player.sendMessage("§c§l[RONAN - حظر تفاعل 3/4] §eتم منعك من التكسير والبناء لمدة 60 ثانية!");
            markWanted(player, reason);
        } else {
            markWanted(player, reason);
            int count = confiscateToEscrow(player, 180);
            sentencePlayer(player, "JAIL", 5, "تكرار المخالفات (" + reason + ")");
            player.sendMessage("§4§l[RONAN - عهدة وسجن 4/4] §eتم حفظ أغراضك (" + count + " صنف) في العهدة الآمنة وإيداعك الزنزانة 5 دقائق!");
        }

        if (config.isRonanEnabled() && config.autoRespondToAlerts()) {
            alertAdmins("§4[RONAN AI] §eتم توجيه الحارس لمراقبة المنطقة التي سُجلت فيها المخالفة.");
        }
    }

    public void sentencePlayer(Player target, String type, int minutes, String reason) {
        World w = target.getWorld();
        Location returnLoc = target.getLocation().clone();
        long untilSec = nowSec() + Math.max(1, minutes) * 60L;
        activeSentences.put(target.getName(), new Sentence(type, untilSec, reason, returnLoc));
        saveAsync();

        if ("JAIL".equals(type)) {
            target.teleport(config.jailLocation(w));
            target.sendMessage("§4§l[قضاء RONAN] §eتم سجنك مؤقتاً لمدة §c" + minutes + " دقيقة §eالسبب: §f" + reason);
            alertAdmins("§6§l[قضاء RONAN] §cتم سجن §e" + target.getName() + " §cلمدة " + minutes + " دقيقة.");
        } else if ("EXILE".equals(type)) {
            target.teleport(config.exileLocation(w));
            target.sendMessage("§4§l[قضاء RONAN] §eتم إبعادك عن منطقة اللعب لمدة §c" + minutes + " دقيقة §eالسبب: §f" + reason);
            alertAdmins("§6§l[قضاء RONAN] §cتم نفي §e" + target.getName() + " §cإلى مسافة 12,000 بلوكة لمدة " + minutes + " دقيقة.");
        }
    }

    public boolean releasePlayer(String targetName, Player adminPlayer) {
        Sentence s = activeSentences.remove(targetName);
        frozenPlayers.remove(targetName);
        breakLockedPlayers.remove(targetName);

        Player target = Bukkit.getPlayerExact(targetName);
        if (target != null) {
            restoreFromEscrow(target);
            Location returnLoc = s != null && s.returnLoc() != null ? s.returnLoc() : target.getWorld().getSpawnLocation();
            target.teleport(returnLoc);
            target.sendMessage("§a§l[قضاء RONAN] §eصدر أمر الإفراج عنك وأُعيدت أغراضك بالكامل!");
        }
        saveAsync();
        if (adminPlayer != null) {
            adminPlayer.sendMessage("§a✔ تم الإفراج عن §e" + targetName + " §aوإعادة أغراضه من العهدة إذا كان متصلاً.");
        }
        return s != null;
    }

    public InvestigationCase generateInvestigationCase(String targetName) {
        long tSec = nowSec();
        long cutoff = tSec - 1800;
        int breaks = 0, places = 0, valBreaks = 0;
        List<String> samples = new ArrayList<>();

        for (BlockAudit rec : blockAuditLog) {
            if (rec.timeSec() < cutoff) break;
            if (rec.player().equalsIgnoreCase(targetName)) {
                if ("BREAK".equals(rec.action())) {
                    breaks++;
                    String n = rec.mat().name();
                    if (n.contains("DIAMOND") || n.contains("GOLD") || n.contains("EMERALD") || n.contains("BEACON")) {
                        valBreaks++;
                    }
                } else {
                    places++;
                }
                if (samples.size() < 8) {
                    samples.add(rec.action() + ": " + rec.mat().name().toLowerCase(Locale.ROOT)
                            + " (" + rec.x() + "," + rec.y() + "," + rec.z() + ")");
                }
            }
        }

        int containerTouches = 0, combatEvents = 0, securityFlags = 0;
        for (SecurityEvent ev : securityEvents) {
            if (ev.timeSec() < cutoff) break;
            if (ev.player().equalsIgnoreCase(targetName)) {
                switch (ev.category()) {
                    case "CONTAINER" -> containerTouches++;
                    case "COMBAT" -> combatEvents++;
                    default -> securityFlags++;
                }
            }
        }

        int strikes = playerStrikes.getOrDefault(targetName, 0);
        int riskScore = Math.min(100, valBreaks * 15 + securityFlags * 20 + strikes * 18 + (breaks / 15) * 5);

        String verdict = "سلوك طبيعي — لا توجد مؤشرات تخريب مؤكدة.";
        if (riskScore >= 70) {
            verdict = "اشتباه مرتفع جداً — يُوصى بالمراجعة الفورية أو Rollback.";
        } else if (riskScore >= 35) {
            verdict = "نشاط متوسط يستحق المراقبة — يُنصح بإرسال RONAN لمرافقة اللاعب.";
        }

        InvestigationCase c = new InvestigationCase(
                "CASE-" + (1000 + investigationCases.size() + 1),
                targetName, tSec, breaks, places, valBreaks,
                containerTouches, combatEvents, securityFlags, riskScore, verdict, samples
        );
        investigationCases.add(0, c);
        if (investigationCases.size() > 30) {
            investigationCases.remove(investigationCases.size() - 1);
        }
        return c;
    }

    /**
     * Guarded non-destructive rollback: restores broken blocks only if the block is
     * currently air, and clears placed blocks only if the cell still holds the
     * exact audited material. Never modifies chests, tile entities, or bedrock/portals.
     */
    public int[] executeRollback(String targetName, int minutes, double radius, Location centerLoc) {
        long cutoff = nowSec() - minutes * 60L;
        World world = centerLoc != null && centerLoc.getWorld() != null ? centerLoc.getWorld() : Bukkit.getWorlds().get(0);
        int restored = 0;
        int skippedProtected = 0;

        for (BlockAudit rec : blockAuditLog) {
            if (rec.timeSec() < cutoff) break;
            if (!rec.world().equals(world.getName())) continue;
            if (targetName != null && !targetName.isEmpty() && !rec.player().equalsIgnoreCase(targetName)) continue;

            if (radius > 0 && centerLoc != null) {
                double d = Math.hypot(rec.x() - centerLoc.getX(), rec.z() - centerLoc.getZ());
                if (d > radius) continue;
            }

            if (SecurityGuard.NEVER_PLACE.contains(rec.mat()) || SecurityGuard.PROTECTED_TILE_BLOCKS.contains(rec.mat())) {
                skippedProtected++;
                continue;
            }

            int cx = rec.x() >> 4;
            int cz = rec.z() >> 4;
            if (!world.isChunkLoaded(cx, cz)) {
                skippedProtected++;
                continue;
            }

            Block current = world.getBlockAt(rec.x(), rec.y(), rec.z());
            if (current.getState() instanceof TileState || security.isProtectedWorldBlock(current)) {
                skippedProtected++;
                continue;
            }

            if ("BREAK".equals(rec.action())) {
                if (current.getType().isAir() && security.isSafeProceduralMaterial(rec.mat())) {
                    current.setType(rec.mat(), false);
                    restored++;
                } else {
                    skippedProtected++;
                }
            } else if ("PLACE".equals(rec.action())) {
                if (current.getType() == rec.mat()) {
                    current.setType(Material.AIR, false);
                    restored++;
                } else {
                    skippedProtected++;
                }
            }
        }
        return new int[]{restored, skippedProtected};
    }
}
