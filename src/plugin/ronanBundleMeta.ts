export interface PluginConfigState {
  emperorUuid: string;
  aiModel: string;
  activeKeyIndex: 1 | 2;
  normalBlocksPerTick: number;
  turboBlocksPerTick: number;
  turboDefault: boolean;
  defaultPreviewBeforeBuild: boolean;
  autoRotateToPlayer: boolean;
  terrainSnapPillars: boolean;
  pauseTpsBelow: number;
  pauseAverageTickMsAbove: number;
  maxBlocksPerBuild: number;
  maxDimension: number;
  allowReplaceMode: boolean;
  jailX: number;
  jailY: number;
  jailZ: number;
}

export const DEFAULT_PLUGIN_CONFIG: PluginConfigState = {
  emperorUuid: '',
  aiModel: 'gpt-5.4-mini',
  activeKeyIndex: 1,
  normalBlocksPerTick: 240,
  turboBlocksPerTick: 900,
  turboDefault: false,
  defaultPreviewBeforeBuild: true,
  autoRotateToPlayer: true,
  terrainSnapPillars: true,
  pauseTpsBelow: 17.2,
  pauseAverageTickMsAbove: 45.0,
  maxBlocksPerBuild: 500000,
  maxDimension: 256,
  allowReplaceMode: false,
  jailX: 0.5,
  jailY: 100.0,
  jailZ: 0.5,
};

export function generateConfigYml(cfg: PluginConfigState): string {
  return `# Royal Empire RONAN v18.0 - Paper 26.3 / Java 25 / Geyser + Floodgate + optional Citizens
# API secrets are intentionally NEVER stored in this file.

ai:
  enabled: true
  provider: "OpenAI"
  model: "${cfg.aiModel}"
  active_key_index: ${cfg.activeKeyIndex}
  auto_failover: true
  # Set these at the host/systemd/container level only:
  #   RONAN_OPENAI_PRIMARY_KEY
  #   RONAN_OPENAI_SECONDARY_KEY

security:
  command_cooldown_ms: 400
  architect_cooldown_ms: 1500
  strict_dns_ssrf_check: true
  enforce_inventory_holder_auth: true

ronan:
  enabled: true
  follow_nearest_player: true
  auto_respond_to_alerts: true
  progressive_discipline: true
  item_scanner_enabled: true
  speed_radar_enabled: true
  npc_protection_enabled: true
  safe_spawn_pvp: true
  safe_spawn_radius: 12.0
  xp_enabled: true
  suspicious_actions_per_10s: 35
  max_blocks_per_op: 65536
  blocks_per_tick: 180

architect:
  enabled: true
  online_search: true
  supports_schem: true
  supports_litematic: true
  default_preview_before_build: ${cfg.defaultPreviewBeforeBuild}
  preview_duration_seconds: 120
  auto_rotate_to_player: ${cfg.autoRotateToPlayer}
  terrain_snap_pillars: ${cfg.terrainSnapPillars}
  max_pillar_depth: 24
  max_download_bytes: 33554432
  max_blocks_per_build: ${cfg.maxBlocksPerBuild}
  max_dimension: ${cfg.maxDimension}
  max_queue: 6
  blocks_per_tick: ${cfg.normalBlocksPerTick}
  max_blocks_per_tick: 520
  turbo_blocks_per_tick: ${cfg.turboBlocksPerTick}
  turbo_mode_default: ${cfg.turboDefault}
  pause_tps_below: ${cfg.pauseTpsBelow}
  pause_average_tick_ms_above: ${cfg.pauseAverageTickMsAbove}
  allow_replace_mode: ${cfg.allowReplaceMode}
  place_air: false

jail:
  x: ${cfg.jailX}
  y: ${cfg.jailY}
  z: ${cfg.jailZ}
  radius: 6.0

exile:
  x: 12000.0
  y: 90.0
  z: 12000.0

emperor:
  uuid: "${cfg.emperorUuid}"

justice:
  wanted_duration_seconds: 1800
  capture_distance_blocks: 6
  hunter_xp_base: 100
  capture_jail_minutes: 3
  capture_cooldown_seconds: 10
  require_line_of_sight: true
  reward_pool: "strong_random"

ronan_npc:
  provider: "Citizens"
  npc_type: "PLAYER"
  retarget_interval_ticks: 40
  protect_players_radius: 24
  attack_cooldown_ticks: 20
  requires_citizens: true
`;
}

export const GITHUB_WORKFLOW_YML = `name: Build RoyalEmpireRONAN v18

on:
  workflow_dispatch:
  push:
    branches: [ main, master ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up Temurin JDK 25
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '25'
          cache: maven

      - name: Compile and Shade Plugin JAR
        run: |
          mvn -B -ntp clean package
          rm -f target/original-*.jar

      - name: Verify Single Shaded JAR Contents
        run: |
          JAR="target/RoyalEmpireRONAN-18.0-Paper26.3-AIArchitect.jar"
          test -f "$JAR"
          JAR_COUNT=$(find target -maxdepth 1 -type f -name '*.jar' | wc -l)
          test "$JAR_COUNT" -eq 1
          jar tf "$JAR" | grep -qx 'plugin.yml'
          jar tf "$JAR" | grep -qx 'config.yml'
          jar tf "$JAR" | grep -qx 'com/royalempire/ronan/core/RoyalEmpirePlugin.class'
          jar tf "$JAR" | grep -q '^com/royalempire/ronan/libs/gson/'

      - name: Upload RoyalEmpireRONAN v18 JAR Artifact
        uses: actions/upload-artifact@v4
        with:
          name: RoyalEmpireRONAN-18.0-Paper26.3-AIArchitect
          path: target/RoyalEmpireRONAN-18.0-Paper26.3-AIArchitect.jar
          if-no-files-found: error
`;
