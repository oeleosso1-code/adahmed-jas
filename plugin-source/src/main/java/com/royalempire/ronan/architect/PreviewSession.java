package com.royalempire.ronan.architect;

import com.royalempire.ronan.architect.BuildModels.PendingPreview;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ghost / Particle Bounding Box Preview Manager.
 * Displays an outline wireframe, corner beacons, and forward orientation vector
 * strictly visible to the requesting architect before any block is altered.
 */
public final class PreviewSession {

    private final JavaPlugin plugin;
    private final Map<UUID, PendingPreview> activePreviews = new ConcurrentHashMap<>();
    private BukkitTask particleTask;

    public PreviewSession(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void startRenderer() {
        if (particleTask != null) return;
        particleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::renderTick, 10L, 10L);
    }

    public void shutdown() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        activePreviews.clear();
    }

    public void setPreview(Player player, PendingPreview preview) {
        activePreviews.put(player.getUniqueId(), preview);
        int w = preview.maxX() - preview.minX() + 1;
        int h = preview.maxY() - preview.minY() + 1;
        int l = preview.maxZ() - preview.minZ() + 1;
        player.sendMessage("§b§l[معاينة RONAN 3D] §f" + preview.blueprint().displayName());
        player.sendMessage("§7الأبعاد: §e" + w + "×" + h + "×" + l
                + " §7| البلوكات: §b" + preview.blueprint().count()
                + " §7| التدوير: §a" + preview.rotationDegrees() + "°"
                + (preview.mirrorX() ? " §d[معكوس]" : ""));
        if (!preview.stilts().isEmpty()) {
            player.sendMessage("§7أساسات دعم التضاريس: §a" + preview.stilts().size() + " عمود تثبيت أرضي لمنع الطفو.");
        }
        player.sendMessage("§eنفّذ §a/ronan confirm §eلبدء البناء على 4 مراحل، أو §c/ronan cancelpreview §eللإلغاء.");
    }

    public PendingPreview consumePreview(UUID playerId) {
        PendingPreview p = activePreviews.remove(playerId);
        if (p == null) return null;
        if (System.currentTimeMillis() > p.expiresAtMillis()) return null;
        return p;
    }

    public PendingPreview peekPreview(UUID playerId) {
        PendingPreview p = activePreviews.get(playerId);
        if (p != null && System.currentTimeMillis() > p.expiresAtMillis()) {
            activePreviews.remove(playerId);
            return null;
        }
        return p;
    }

    public boolean cancelPreview(UUID playerId) {
        return activePreviews.remove(playerId) != null;
    }

    private void renderTick() {
        if (activePreviews.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, PendingPreview> entry : activePreviews.entrySet()) {
            PendingPreview p = entry.getValue();
            if (now > p.expiresAtMillis()) {
                activePreviews.remove(entry.getKey());
                continue;
            }
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) continue;
            World world = player.getWorld();
            if (!world.getName().equals(p.worldName())) continue;

            drawWireframeBox(player, world, p.minX(), p.minY(), p.minZ(), p.maxX() + 1.0, p.maxY() + 1.0, p.maxZ() + 1.0);
            player.sendActionBar("§b§l[معاينة: " + p.blueprint().displayName() + "] §eاكتب §a/ronan confirm §eأو §c/ronan cancelpreview");
        }
    }

    private static void drawWireframeBox(Player viewer, World world,
                                         double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        double step = Math.max(1.0, Math.min(2.5, Math.max(maxX - minX, maxZ - minZ) / 14.0));
        for (double x = minX; x <= maxX; x += step) {
            spawnEdge(viewer, world, x, minY, minZ);
            spawnEdge(viewer, world, x, minY, maxZ);
            spawnEdge(viewer, world, x, maxY, minZ);
            spawnEdge(viewer, world, x, maxY, maxZ);
        }
        for (double z = minZ; z <= maxZ; z += step) {
            spawnEdge(viewer, world, minX, minY, z);
            spawnEdge(viewer, world, maxX, minY, z);
            spawnEdge(viewer, world, minX, maxY, z);
            spawnEdge(viewer, world, maxX, maxY, z);
        }
        double yStep = Math.max(1.0, (maxY - minY) / 8.0);
        for (double y = minY; y <= maxY; y += yStep) {
            spawnCorner(viewer, world, minX, y, minZ);
            spawnCorner(viewer, world, maxX, y, minZ);
            spawnCorner(viewer, world, minX, y, maxZ);
            spawnCorner(viewer, world, maxX, y, maxZ);
        }
    }

    private static void spawnEdge(Player viewer, World world, double x, double y, double z) {
        viewer.spawnParticle(Particle.END_ROD, new Location(world, x, y, z), 1, 0, 0, 0, 0);
    }

    private static void spawnCorner(Player viewer, World world, double x, double y, double z) {
        viewer.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, x, y, z), 1, 0, 0, 0, 0);
    }
}
