package com.royalempire.ronan.npc;

import com.royalempire.ronan.core.RonanConfig;
import com.royalempire.ronan.justice.JusticeManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Manages the optional Citizens-backed RONAN Player-NPC:
 * 1) Pursues wanted criminals in the active world
 * 2) Intercepts hostile monsters targeting nearby players
 * 3) Escorts nearest player or patrols around world spawn
 */
public final class RonanNpcManager {

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final JusticeManager justice;

    private Object ronanNpc;
    private Object ronanNavigator;
    private Entity ronanEntity;
    private long lastNpcRetargetTick = 0L;
    private long lastNpcAttackTick = 0L;
    private Location patrolTarget;

    public RonanNpcManager(JavaPlugin plugin, RonanConfig config, JusticeManager justice) {
        this.plugin = plugin;
        this.config = config;
        this.justice = justice;
    }

    public Entity entity() {
        return ronanEntity;
    }

    public boolean isNpcActive() {
        return ronanEntity != null && ronanEntity.isValid();
    }

    public void createNpc() {
        if (Bukkit.getPluginManager().getPlugin("Citizens") == null || Bukkit.getWorlds().isEmpty()) {
            plugin.getLogger().warning("Citizens is not installed. RONAN Player-NPC field patrol is skipped.");
            return;
        }
        try {
            Class<?> api = Class.forName("net.citizensnpcs.api.CitizensAPI");
            Object registry = api.getMethod("getNPCRegistry").invoke(null);
            Class<?> registryType = Class.forName("net.citizensnpcs.api.npc.NPCRegistry");
            Method create = registryType.getMethod("createNPC", EntityType.class, String.class);
            ronanNpc = create.invoke(registry, EntityType.PLAYER, "RONAN");

            Class<?> npcType = Class.forName("net.citizensnpcs.api.npc.NPC");
            npcType.getMethod("setProtected", boolean.class).invoke(ronanNpc, true);
            Location spawn = Bukkit.getWorlds().get(0).getSpawnLocation().clone().add(2, 0, 2);
            npcType.getMethod("spawn", Location.class).invoke(ronanNpc, spawn);
            ronanNavigator = npcType.getMethod("getNavigator").invoke(ronanNpc);
            ronanEntity = (Entity) npcType.getMethod("getEntity").invoke(ronanNpc);

            if (ronanEntity != null) {
                ronanEntity.setCustomName("§6§lRONAN §a[حارس العالم]");
                ronanEntity.setCustomNameVisible(true);
                ronanEntity.addScoreboardTag("royal_sentinel");
                if (ronanEntity instanceof Player npcPlayer) {
                    ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
                    JusticeManager.addEnchantmentByKey(sword, "sharpness", 5);
                    JusticeManager.addEnchantmentByKey(sword, "unbreaking", 3);
                    npcPlayer.getInventory().setItemInMainHand(sword);
                    npcPlayer.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));

                    ItemStack boots = new ItemStack(Material.NETHERITE_BOOTS);
                    ItemStack legs = new ItemStack(Material.NETHERITE_LEGGINGS);
                    ItemStack chest = new ItemStack(Material.NETHERITE_CHESTPLATE);
                    ItemStack helmet = new ItemStack(Material.NETHERITE_HELMET);
                    for (ItemStack armor : List.of(boots, legs, chest, helmet)) {
                        JusticeManager.addEnchantmentByKey(armor, "protection", 4);
                        JusticeManager.addEnchantmentByKey(armor, "unbreaking", 3);
                    }
                    npcPlayer.getInventory().setArmorContents(new ItemStack[]{boots, legs, chest, helmet});
                }
            }
            plugin.getLogger().info("RONAN Player-NPC initialized via Citizens navigation.");
        } catch (ReflectiveOperationException | LinkageError ex) {
            plugin.getLogger().warning("Could not create Citizens Player-NPC: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    public void destroyNpc() {
        if (ronanNpc != null) {
            try {
                Class<?> npcType = Class.forName("net.citizensnpcs.api.npc.NPC");
                npcType.getMethod("destroy").invoke(ronanNpc);
            } catch (ReflectiveOperationException ignored) {
            }
            ronanNpc = null;
            ronanNavigator = null;
            ronanEntity = null;
        }
    }

    public void navigateTo(Entity target) {
        if (ronanNavigator == null || target == null) return;
        try {
            Class<?> navigatorType = Class.forName("net.citizensnpcs.api.ai.Navigator");
            for (Method method : navigatorType.getMethods()) {
                if (!method.getName().equals("setTarget") || method.getParameterCount() != 1) continue;
                if (method.getParameterTypes()[0].isInstance(target)) {
                    method.invoke(ronanNavigator, target);
                    return;
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public void navigateTo(Location target) {
        if (ronanNavigator == null || target == null) return;
        try {
            Class<?> navigatorType = Class.forName("net.citizensnpcs.api.ai.Navigator");
            for (Method method : navigatorType.getMethods()) {
                if (method.getName().equals("setTarget") && method.getParameterCount() == 1
                        && method.getParameterTypes()[0].isAssignableFrom(Location.class)) {
                    method.invoke(ronanNavigator, target);
                    return;
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public void tickAi() {
        if (ronanEntity == null || !ronanEntity.isValid() || ronanNavigator == null) return;
        long tick = Bukkit.getCurrentTick();
        if (tick - lastNpcRetargetTick < config.npcRetargetIntervalTicks()) return;
        lastNpcRetargetTick = tick;

        justice.cleanupExpiredWanted();

        // Priority 1: Wanted criminals in the NPC's active world
        Player wanted = null;
        int topBounty = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.getWorld().equals(ronanEntity.getWorld()) || !justice.isWanted(online.getName())) continue;
            String key = online.getName().toLowerCase(Locale.ROOT);
            int bounty = justice.wantedBounties().getOrDefault(key, 1);
            double score = bounty * 1000.0 - online.getLocation().distanceSquared(ronanEntity.getLocation());
            if (score > bestScore) {
                bestScore = score;
                topBounty = bounty;
                wanted = online;
            }
        }
        if (wanted != null) {
            patrolTarget = null;
            ronanEntity.setCustomName("§4§lRONAN §c[مطاردة: " + wanted.getName() + " • " + topBounty + "]");
            navigateTo(wanted);
            return;
        }

        // Priority 2: Hostile monsters targeting players within configured radius
        Monster threat = null;
        Player threatened = null;
        double nearestThreat = Double.MAX_VALUE;
        double radius = config.npcProtectRadius();
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (!target.getWorld().equals(ronanEntity.getWorld())) continue;
            for (Entity entity : target.getNearbyEntities(radius, 8.0, radius)) {
                if (!(entity instanceof Monster monster) || monster.getTarget() == null
                        || !monster.getTarget().getUniqueId().equals(target.getUniqueId())) continue;
                double dist = monster.getLocation().distanceSquared(ronanEntity.getLocation());
                if (dist < nearestThreat) {
                    nearestThreat = dist;
                    threat = monster;
                    threatened = target;
                }
            }
        }
        if (threat != null) {
            patrolTarget = null;
            ronanEntity.setCustomName("§6§lRONAN §e[حماية: " + (threatened != null ? threatened.getName() : "اللاعب") + "]");
            navigateTo(threat);
            if (nearestThreat <= 9.0 && tick - lastNpcAttackTick >= config.npcAttackCooldownTicks()
                    && ronanEntity instanceof Player npcPlayer) {
                lastNpcAttackTick = tick;
                npcPlayer.swingMainHand();
                threat.damage(8.0, npcPlayer);
            }
            return;
        }

        // Priority 3: Follow nearest player in same world
        if (config.followNearestPlayer()) {
            Player nearest = Bukkit.getOnlinePlayers().stream()
                    .filter(p -> p.getWorld().equals(ronanEntity.getWorld()))
                    .min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(ronanEntity.getLocation())))
                    .orElse(null);
            if (nearest != null) {
                patrolTarget = null;
                ronanEntity.setCustomName("§6§lRONAN §b[مرافقة: " + nearest.getName() + "]");
                navigateTo(nearest);
                return;
            }
        }

        // Priority 4: Patrol around world spawn
        ronanEntity.setCustomName("§6§lRONAN §a[دورية العالم المفتوح]");
        if (patrolTarget == null || !patrolTarget.getWorld().equals(ronanEntity.getWorld())
                || patrolTarget.distanceSquared(ronanEntity.getLocation()) <= 9.0) {
            Location center = ronanEntity.getWorld().getSpawnLocation();
            int dx = ThreadLocalRandom.current().nextInt(-24, 25);
            int dz = ThreadLocalRandom.current().nextInt(-24, 25);
            patrolTarget = center.clone().add(dx, 0, dz);
        }
        navigateTo(patrolTarget);
    }
}
