package com.royalempire.ronan.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Type-safe centralized configuration facade with safe production bounds.
 */
public final class RonanConfig {
    private static final long DEFAULT_MAX_DOWNLOAD = 32L * 1024L * 1024L;

    private final JavaPlugin plugin;

    public RonanConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public boolean isAiEnabled() {
        return cfg().getBoolean("ai.enabled", true);
    }

    public String aiModel() {
        return cfg().getString("ai.model", "gpt-5.4-mini");
    }

    public int activeKeyIndex() {
        return cfg().getInt("ai.active_key_index", 1) == 2 ? 2 : 1;
    }

    public boolean autoKeyFailover() {
        return cfg().getBoolean("ai.auto_failover", true);
    }

    public void setActiveKeyIndex(int index) {
        cfg().set("ai.active_key_index", index == 2 ? 2 : 1);
        plugin.saveConfig();
    }

    public long commandCooldownMs() {
        return Math.max(100L, Math.min(10_000L, cfg().getLong("security.command_cooldown_ms", 400L)));
    }

    public long architectCooldownMs() {
        return Math.max(250L, Math.min(30_000L, cfg().getLong("security.architect_cooldown_ms", 1500L)));
    }

    public boolean strictDnsSsrfCheck() {
        return cfg().getBoolean("security.strict_dns_ssrf_check", true);
    }

    public boolean isRonanEnabled() {
        return cfg().getBoolean("ronan.enabled", true);
    }

    public boolean followNearestPlayer() {
        return cfg().getBoolean("ronan.follow_nearest_player", true);
    }

    public void setFollowNearestPlayer(boolean follow) {
        cfg().set("ronan.follow_nearest_player", follow);
        plugin.saveConfig();
    }

    public boolean autoRespondToAlerts() {
        return cfg().getBoolean("ronan.auto_respond_to_alerts", true);
    }

    public boolean progressiveDiscipline() {
        return cfg().getBoolean("ronan.progressive_discipline", true);
    }

    public boolean itemScannerEnabled() {
        return cfg().getBoolean("ronan.item_scanner_enabled", true);
    }

    public boolean speedRadarEnabled() {
        return cfg().getBoolean("ronan.speed_radar_enabled", true);
    }

    public boolean npcProtectionEnabled() {
        return cfg().getBoolean("ronan.npc_protection_enabled", true);
    }

    public boolean safeSpawnPvp() {
        return cfg().getBoolean("ronan.safe_spawn_pvp", true);
    }

    public double safeSpawnRadius() {
        return Math.max(1.0, cfg().getDouble("ronan.safe_spawn_radius", 12.0));
    }

    public boolean xpEnabled() {
        return cfg().getBoolean("ronan.xp_enabled", true);
    }

    public int suspiciousActionsPer10s() {
        return Math.max(10, cfg().getInt("ronan.suspicious_actions_per_10s", 35));
    }

    public boolean isArchitectEnabled() {
        return cfg().getBoolean("architect.enabled", true);
    }

    public boolean isOnlineSearchEnabled() {
        return cfg().getBoolean("architect.online_search", true);
    }

    public boolean supportsSchem() {
        return cfg().getBoolean("architect.supports_schem", true);
    }

    public boolean supportsLitematic() {
        return cfg().getBoolean("architect.supports_litematic", true);
    }

    public boolean defaultPreviewBeforeBuild() {
        return cfg().getBoolean("architect.default_preview_before_build", true);
    }

    public int previewDurationSeconds() {
        return Math.max(15, Math.min(600, cfg().getInt("architect.preview_duration_seconds", 120)));
    }

    public boolean autoRotateToPlayer() {
        return cfg().getBoolean("architect.auto_rotate_to_player", true);
    }

    public boolean terrainSnapPillars() {
        return cfg().getBoolean("architect.terrain_snap_pillars", true);
    }

    public int maxPillarDepth() {
        return Math.max(1, Math.min(64, cfg().getInt("architect.max_pillar_depth", 24)));
    }

    public long maxDownloadBytes() {
        return Math.max(1_000_000L, Math.min(64L * 1024L * 1024L,
                cfg().getLong("architect.max_download_bytes", DEFAULT_MAX_DOWNLOAD)));
    }

    public int maxBlocksPerBuild() {
        return Math.max(1_000, Math.min(1_000_000, cfg().getInt("architect.max_blocks_per_build", 500_000)));
    }

    public int maxDimension() {
        return Math.max(32, Math.min(1024, cfg().getInt("architect.max_dimension", 256)));
    }

    public int maxQueue() {
        return Math.max(1, Math.min(16, cfg().getInt("architect.max_queue", 6)));
    }

    public int blocksPerTick() {
        return Math.max(20, Math.min(maxBlocksPerTick(), cfg().getInt("architect.blocks_per_tick", 240)));
    }

    public int maxBlocksPerTick() {
        return Math.max(40, Math.min(1500, cfg().getInt("architect.max_blocks_per_tick", 520)));
    }

    public int turboBlocksPerTick() {
        return Math.max(maxBlocksPerTick(), Math.min(2000, cfg().getInt("architect.turbo_blocks_per_tick", 900)));
    }

    public boolean turboModeDefault() {
        return cfg().getBoolean("architect.turbo_mode_default", false);
    }

    public double pauseTpsBelow() {
        return Math.max(10.0, Math.min(19.5, cfg().getDouble("architect.pause_tps_below", 17.2)));
    }

    public double pauseAverageTickMsAbove() {
        return Math.max(20.0, Math.min(100.0, cfg().getDouble("architect.pause_average_tick_ms_above", 45.0)));
    }

    public boolean allowReplaceMode() {
        return cfg().getBoolean("architect.allow_replace_mode", false);
    }

    public boolean placeAir() {
        return cfg().getBoolean("architect.place_air", false);
    }

    public String emperorUuid() {
        return cfg().getString("emperor.uuid", "").trim();
    }

    public Location jailLocation(World fallbackWorld) {
        World w = fallbackWorld != null ? fallbackWorld : Bukkit.getWorlds().get(0);
        return new Location(w,
                cfg().getDouble("jail.x", 0.5),
                cfg().getDouble("jail.y", 100.0),
                cfg().getDouble("jail.z", 0.5));
    }

    public double jailRadius() {
        return Math.max(2.0, cfg().getDouble("jail.radius", 6.0));
    }

    public Location exileLocation(World fallbackWorld) {
        World w = fallbackWorld != null ? fallbackWorld : Bukkit.getWorlds().get(0);
        return new Location(w,
                cfg().getDouble("exile.x", 12000.0),
                cfg().getDouble("exile.y", 90.0),
                cfg().getDouble("exile.z", 12000.0));
    }

    public long wantedDurationSeconds() {
        return Math.max(60L, cfg().getLong("justice.wanted_duration_seconds", 1800L));
    }

    public double captureDistanceBlocks() {
        return Math.max(2.0, cfg().getDouble("justice.capture_distance_blocks", 6.0));
    }

    public int hunterXpBase() {
        return Math.max(10, cfg().getInt("justice.hunter_xp_base", 100));
    }

    public int captureJailMinutes() {
        return Math.max(1, cfg().getInt("justice.capture_jail_minutes", 3));
    }

    public long captureCooldownSeconds() {
        return Math.max(1L, cfg().getLong("justice.capture_cooldown_seconds", 10L));
    }

    public boolean requireLineOfSight() {
        return cfg().getBoolean("justice.require_line_of_sight", true);
    }

    public double npcProtectRadius() {
        return Math.max(8.0, cfg().getDouble("ronan_npc.protect_players_radius", 24.0));
    }

    public long npcRetargetIntervalTicks() {
        return Math.max(10L, cfg().getLong("ronan_npc.retarget_interval_ticks", 40L));
    }

    public long npcAttackCooldownTicks() {
        return Math.max(5L, cfg().getLong("ronan_npc.attack_cooldown_ticks", 20L));
    }
}
