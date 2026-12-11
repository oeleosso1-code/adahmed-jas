package com.royalempire.ronan.security;

import com.royalempire.ronan.core.RonanConfig;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central security gate for Royal Empire RONAN v18.0:
 * - UUID-only Emperor verification (no tag/scoreboard privilege escalation)
 * - Per-player sliding command and architect cooldowns
 * - DNS-resolved SSRF protection against private, loopback, link-local, and CGNAT IPs
 * - ZIP-slip path canonicalization and dangerous block/tile protection
 */
public final class SecurityGuard {

    public static final Set<String> ALLOWED_REMOTE_HOSTS = Set.of(
            "cdn.modrinth.com", "modrinth.com", "www.modrinth.com", "api.modrinth.com",
            "github.com", "raw.githubusercontent.com", "githubusercontent.com",
            "objects.githubusercontent.com", "codeload.github.com",
            "www.planetminecraft.com", "planetminecraft.com"
    );

    public static final Set<Material> NEVER_PLACE = Set.of(
            Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.JIGSAW, Material.BARRIER, Material.BEDROCK,
            Material.END_PORTAL_FRAME, Material.SPAWNER, Material.TRIAL_SPAWNER,
            Material.VAULT, Material.END_PORTAL, Material.NETHER_PORTAL,
            Material.END_GATEWAY, Material.MOVING_PISTON, Material.PISTON_HEAD,
            Material.TNT, Material.FIRE, Material.SOUL_FIRE, Material.LAVA
    );

    public static final Set<Material> PROTECTED_TILE_BLOCKS = Set.of(
            Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST, Material.BARREL,
            Material.SHULKER_BOX, Material.FURNACE, Material.BLAST_FURNACE, Material.SMOKER,
            Material.HOPPER, Material.DROPPER, Material.DISPENSER, Material.BREWING_STAND,
            Material.BEACON, Material.ENCHANTING_TABLE, Material.SPAWNER, Material.TRIAL_SPAWNER,
            Material.JUKEBOX, Material.NOTE_BLOCK, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.BEEHIVE, Material.BEE_NEST, Material.LECTERN, Material.COMMAND_BLOCK,
            Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK, Material.JIGSAW,
            Material.STRUCTURE_BLOCK, Material.END_PORTAL_FRAME, Material.DECORATED_POT
    );

    public static final Set<Material> BANNED_PLAYER_ITEMS = Set.of(
            Material.TNT, Material.TNT_MINECART, Material.LAVA_BUCKET,
            Material.END_CRYSTAL, Material.RESPAWN_ANCHOR, Material.COMMAND_BLOCK,
            Material.REPEATING_COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.BARRIER, Material.BEDROCK
    );

    private final JavaPlugin plugin;
    private final RonanConfig config;
    private final Map<UUID, Long> lastCommandMs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastArchitectMs = new ConcurrentHashMap<>();

    public SecurityGuard(JavaPlugin plugin, RonanConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public boolean isEmperor(Player player) {
        if (player == null) return false;
        String emperorUuid = config.emperorUuid();
        return !emperorUuid.isEmpty() && emperorUuid.equalsIgnoreCase(player.getUniqueId().toString());
    }

    public boolean isAdmin(Player player) {
        if (player == null) return false;
        return isEmperor(player) || player.isOp() || player.hasPermission("ronan.admin");
    }

    public boolean isHunter(Player player) {
        if (player == null) return false;
        return isAdmin(player) || player.hasPermission("ronan.hunter");
    }

    public boolean isBedrockPlayer(Player player) {
        if (player == null || plugin.getServer().getPluginManager().getPlugin("floodgate") == null) {
            return false;
        }
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Method method = apiClass.getMethod("isFloodgatePlayer", UUID.class);
            return Boolean.TRUE.equals(method.invoke(api, player.getUniqueId()));
        } catch (ReflectiveOperationException | LinkageError ex) {
            return false;
        }
    }

    public boolean allowCommand(Player player) {
        long now = System.currentTimeMillis();
        long cooldown = config.commandCooldownMs();
        Long prev = lastCommandMs.get(player.getUniqueId());
        if (prev != null && (now - prev) < cooldown) {
            return false;
        }
        lastCommandMs.put(player.getUniqueId(), now);
        return true;
    }

    public long remainingArchitectCooldownSeconds(Player player) {
        long now = System.currentTimeMillis();
        long cooldown = config.architectCooldownMs();
        Long prev = lastArchitectMs.get(player.getUniqueId());
        if (prev != null && (now - prev) < cooldown) {
            return Math.max(1L, (cooldown - (now - prev) + 999L) / 1000L);
        }
        lastArchitectMs.put(player.getUniqueId(), now);
        return 0L;
    }

    /**
     * Validates remote schematic/API URI: HTTPS only, port 443/-1 only, no credentials,
     * host allowlisted, and resolved DNS addresses must be public routable IPs (blocks SSRF).
     */
    public URI validateAndResolveRemoteUri(String rawUrl) throws IOException {
        if (rawUrl == null || rawUrl.isBlank() || rawUrl.length() > 1500) {
            throw new IOException("الرابط فارغ أو أطول من الحد المسموح.");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new IOException("صيغة الرابط غير صالحة.");
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(scheme) || host == null) {
            throw new IOException("يُسمح بروابط HTTPS المشفّرة فقط.");
        }
        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (!ALLOWED_REMOTE_HOSTS.contains(lowerHost)) {
            throw new IOException("المصدر غير مسموح (" + lowerHost + "). يُسمح بـ Modrinth وGitHub وPlanetMinecraft فقط.");
        }
        if (uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)) {
            throw new IOException("صيغة المنفذ أو بيانات الاعتماد في الرابط مرفوضة أمنياً.");
        }
        if (config.strictDnsSsrfCheck()) {
            verifyPublicDnsAddresses(lowerHost);
        }
        return uri;
    }

    private void verifyPublicDnsAddresses(String host) throws IOException {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException ex) {
            throw new IOException("تعذر تحليل نطاق الخادم البعيد (DNS): " + host);
        }
        if (addresses.length == 0) {
            throw new IOException("لم يُرجع DNS أي عنوان IP صالح للنطاق: " + host);
        }
        for (InetAddress addr : addresses) {
            if (isDisallowedAddress(addr)) {
                throw new IOException("حظر SSRF: عنوان الشبكة المستهدف داخلي أو محجوز.");
            }
        }
    }

    public static boolean isDisallowedAddress(InetAddress addr) {
        if (addr == null || addr.isAnyLocalAddress() || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress() || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] raw = addr.getAddress();
        if (raw.length == 4) {
            int b0 = raw[0] & 0xFF;
            int b1 = raw[1] & 0xFF;
            // 0.0.0.0/8 ("this network"), 100.64.0.0/10 (CGNAT), 169.254.0.0/16, 198.18.0.0/15
            if (b0 == 0 || b0 == 127 || b0 == 10) return true;
            if (b0 == 100 && (b1 & 0xC0) == 64) return true;
            if (b0 == 169 && b1 == 254) return true;
            if (b0 == 172 && b1 >= 16 && b1 <= 31) return true;
            if (b0 == 192 && b1 == 168) return true;
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return true;
            return b0 >= 224;
        }
        if (raw.length == 16) {
            int firstByte = raw[0] & 0xFF;
            // fc00::/7 Unique Local IPv6
            return (firstByte & 0xFE) == 0xFC;
        }
        return true;
    }

    public String sanitizeFileName(String raw) {
        if (raw == null) return "";
        String clean = raw.trim().replaceAll("[^A-Za-z0-9._-]", "-");
        clean = clean.replaceAll("\\.{2,}", ".");
        if (clean.length() > 72) {
            clean = clean.substring(0, 72);
        }
        return clean.replaceAll("^[-.]+|[-.]+$", "");
    }

    public boolean isSafeZipEntryPath(String entryName) {
        if (entryName == null || entryName.isBlank()) return false;
        String normalized = entryName.replace('\\', '/');
        if (normalized.startsWith("/") || normalized.contains("../") || normalized.contains(":")) {
            return false;
        }
        return !normalized.startsWith("..");
    }

    public boolean isUnsafeSchematicMaterial(Material material) {
        if (material == null || !material.isBlock()) return true;
        if (NEVER_PLACE.contains(material) || PROTECTED_TILE_BLOCKS.contains(material)) return true;
        String name = material.name();
        return name.endsWith("_SIGN") || name.endsWith("_HANGING_SIGN")
                || name.endsWith("_WALL_SIGN") || name.endsWith("_WALL_HANGING_SIGN")
                || name.endsWith("_BANNER") || name.endsWith("_WALL_BANNER")
                || name.endsWith("_HEAD") || name.endsWith("_WALL_HEAD")
                || name.endsWith("_SKULL") || name.endsWith("_WALL_SKULL")
                || name.endsWith("_SHULKER_BOX");
    }

    public boolean isSafeProceduralMaterial(Material material) {
        if (material == null || !material.isBlock() || material.isAir()) return false;
        if (NEVER_PLACE.contains(material) || PROTECTED_TILE_BLOCKS.contains(material)) return false;
        String name = material.name();
        return !name.endsWith("_SIGN") && !name.endsWith("_HANGING_SIGN")
                && !name.endsWith("_BANNER") && !name.endsWith("_HEAD")
                && !name.endsWith("_SKULL") && !name.endsWith("_SHULKER_BOX");
    }

    public boolean isProtectedWorldBlock(Block block) {
        if (block == null) return true;
        Material type = block.getType();
        if (NEVER_PLACE.contains(type) || PROTECTED_TILE_BLOCKS.contains(type)) return true;
        return block.getState() instanceof TileState;
    }

    public void cleanupPlayer(UUID uuid) {
        lastCommandMs.remove(uuid);
        lastArchitectMs.remove(uuid);
    }
}
