# Royal Empire RONAN v17.0 — Core Source Bundle for Google AI Studio
# Target: Paper 26.3 / Java 25 | Package: com.royalempire.ronan
# Note: No capital datapack included; full core source files organized with explicit path headers.

================================================================================
FILE: README_AR.md
LINES: 113 | BYTES: 7785
================================================================================

# Royal Empire RONAN v17.0 — Ultimate Open World & Justice Edition

هذه نسخة تطويرية مبنية على مصدر v16 الذي أرفقه المستخدم. لا تحتوي على Datapack أو بناء عاصمة. تستهدف Paper 26.3 / Java 25، مع Geyser/Floodgate وCitizens اختيارياً.

## ما تم تحسينه في v17
- الإبقاء على 20 رتبة بألوان Hex فريدة، وعرضها فوق الرأس وفي قائمة اللاعبين، مع أمر `/ronan ranks` لعرض السلم كاملاً.
- الإمبراطور محدد بواسطة UUID فقط، والأدمن وصائد المجرمين بصلاحيات مستقلة.
- تحسين القبض: تحقق من الصلاحية، ومن كون الهدف مطلوباً وغير إداري، والعالم والمسافة وخط الرؤية، مع مهلة بين محاولات القبض.
- القبض الناجح يزيل المطلوب من القائمة، ويودعه السجن للمدة المضبوطة، ويمنح الصائد XP وجائزة عشوائية.
- إصلاح العهدة: تحفظ ItemStack كاملة بما فيها السحر والخصائص، وليس المادة والعدد فقط؛ وعند امتلاء الحقيبة تُسقط الزيادة بجانب اللاعب بدلاً من فقدها.
- حفظ بيانات العهدة والعقوبات النشطة في `ronan-data.yml` واستعادتها بعد إعادة تشغيل السيرفر.
- لا تُحذف العهدة لمجرد أن اللاعب كان غير متصل عند انتهاء وقتها؛ يستلمها عند عودته إذا لم تعد عليه عقوبة نشطة.
- حفظ دوري للبيانات كل 30 ثانية، إضافة إلى الحفظ عند تغيّر الحالة وعند إيقاف البلوقن.
- تحسين Guarded Rollback: استعادة الكسر فقط إذا كانت الخانة ما تزال هواء، وإزالة وضع اللاعب فقط إذا كانت الخانة ما تزال تحتوي المادة المسجلة نفسها، لتقليل الكتابة فوق تغييرات أحدث.
- استمرار محرك البناء الآمن واستيراد Sponge Schematic v2/v3 من مصادر مسموحة، مع التحقق والحدود والطابور والتدرج حسب أداء السيرفر.
- استمرار حماية العالم المفتوح دون العاصمة.

## الرتب العشرون
| # | الرتبة | اللون | شرط التعيين |
|---:|---|---|---|
| 1 | مبتدئ | `#9E9E9E` | 0 XP |
| 2 | متدرّب | `#D6D6D6` | 25 XP |
| 3 | هاوٍ | `#55FF55` | 60 XP |
| 4 | عامل | `#00AA00` | 100 XP |
| 5 | بنّاء | `#55FFFF` | 160 XP |
| 6 | مستكشف | `#00AAAA` | 230 XP |
| 7 | مقاتل | `#FFFF55` | 320 XP |
| 8 | حارس | `#FFAA00` | 430 XP |
| 9 | صائد المجرمين | `#FF3333` | `ronan.hunter` |
| 10 | محترف | `#FF55FF` | 600 XP |
| 11 | خبير | `#AA00AA` | 800 XP |
| 12 | نخبة | `#5555FF` | 1,050 XP |
| 13 | بطل | `#3344AA` | 1,350 XP |
| 14 | فارس | `#AA0000` | 1,700 XP |
| 15 | أسطورة | `#555555` | 2,100 XP |
| 16 | قائد | `#00CC88` | 2,600 XP |
| 17 | مشرف | `#3399FF` | 3,200 XP |
| 18 | مدير | `#FF6699` | 4,000 XP |
| 19 | أدمن | `#FF0000` | `ronan.admin` أو OP |
| 20 | الإمبراطور | `#FFD700` | UUID وحيد في config |

> رتب XP متدرجة تلقائياً حسب نقاط الخبرة. الرتب الخاصة لا تُمنح بالخبرة. رتبة الإمبراطور لا تُمنح عبر صلاحية LuckPerms؛ بل عبر UUID المحدد.

## العدالة والمطاردة
- المخالفة 1: إنذار.
- المخالفة 2: تجميد 15 ثانية.
- المخالفة 3: حظر بناء/تكسير 60 ثانية وإدراج في قائمة المطلوبين.
- المخالفة 4: عهدة وسجن 5 دقائق.
- الصائد يرى المطلوبين عبر `/ronan wanted`.
- القبض: `/ronan capture PlayerName`؛ يتطلب قرباً حتى 6 بلوكات وخط رؤية، ويطبق مهلة افتراضية 10 ثوانٍ بين محاولات الصائد.
- بعد القبض يُسجن المطلوب 3 دقائق افتراضياً، ويستلم الصائد XP وجائزة واحدة عشوائية من المجموعة القوية.
- المكافآت تشمل موارد نادرة وأدوات/أسلحة/درع Netherite مسحورة.

## RONAN Player-NPC
- يحتاج إضافة Citizens متوافقة مع Paper.
- NPC من نوع PLAYER يستخدم Navigator للمسارات، ويعطي أولوية للمطلوبين، ثم للوحوش التي تستهدف اللاعبين القريبين، ثم المرافقة والدورية.
- البلوقن يراقب أحداث اللاعبين على السيرفر كله؛ أما الشخصية المادية فلا تستطيع أن تكون بجانب كل لاعب في كل العوالم في الوقت نفسه.
- NPC ليس حساب Minecraft حقيقياً، بل شخصية NPC مرئية من نوع لاعب.

## أوامر
للجميع:
```text
/ronan
/ronan rank
/ronan ranks
/ronan uuid
/ronan wanted
/ronan capture <PlayerName>
```
للإدارة:
```text
/ronan admin
/ronan build <description>
/ronan autobuild <description>
/ronan search <query>
/ronan fetch <ModrinthProjectID>
/ronan import <HTTPS_URL>
/ronan schematics
/ronan buildfile <filename>
/ronan buildstatus
/ronan pausebuild
/ronan resumebuild
/ronan undo
/ronan brain
/ronan keys
/ronan switchkey
/ronan investigate <PlayerName>
/ronan rollback <PlayerName> [minutes]
```

## إعدادات مهمة
- `emperor.uuid`: UUID الإمبراطور الوحيد.
- `justice.capture_jail_minutes`: مدة سجن المطلوب بعد القبض (3 افتراضياً).
- `justice.capture_cooldown_seconds`: مهلة الصائد (10 افتراضياً).
- `justice.require_line_of_sight`: اشتراط خط الرؤية.
- `jail.x/y/z`: موقع زنزانة فعلية يجب تجهيزها قبل تفعيل العقوبات.
- مفاتيح OpenAI تقرأ من `RONAN_OPENAI_PRIMARY_KEY` و`RONAN_OPENAI_SECONDARY_KEY` ولا توضع في ملفات المصدر.

## البناء والتثبيت
1. خذ نسخة احتياطية من العالم ومجلد plugins.
2. استخدم Paper 26.3 وJava 25.
3. ثبّت Geyser/Floodgate للعب المشترك، وCitizens لشخصية RONAN.
4. داخل مجلد `plugin-source` نفّذ `mvn -B clean package`.
5. انسخ JAR من `target/` إلى `plugins/` ثم أعد تشغيل السيرفر.
6. امنح `ronan.hunter` و`ronan.admin` عبر LuckPerms، واضبط UUID الإمبراطور في config.

## حدود لم يتم الادعاء بتجاوزها
- لم يتم اختبار سيرفر Paper/Geyser/Citizens حي أو اختبار ضغط في هذه البيئة.
- لم يتم إنتاج JAR هنا؛ يتطلب ذلك JDK 25 وMaven.
- NPC واحد لا يحمي مادياً كل العوالم في اللحظة نفسها؛ الرصد الحدثي عالمي، والتدخل الفيزيائي بحسب قربه وعالمه.
- التحقيقات وسجل البلوكات والتراجع ما زالت ذاكرة تشغيلية محدودة؛ لا تزال بحاجة إلى قاعدة بيانات وسجل تاريخي دائم كامل.
- XP يعتمد على Objective في scoreboard الرئيسي، وقد يتداخل مع بلوقن آخر يدير الفرق أو scoreboard.
- لا يوجد ضمان انعدام اللاق أو اكتشاف كل أنواع الغش؛ العقوبات الآلية قابلة لإيجابيات كاذبة ويجب مراجعة السجلات.

================================================================================
FILE: CHANGELOG_v17.md
LINES: 11 | BYTES: 727
================================================================================

# RONAN v17.0 changes

- Rank directory command `/ronan ranks` added.
- Capture validation now checks hunter permission, wanted state, protected target, same-world distance, line of sight, and cooldown.
- Successful capture sends the wanted player to configured jail and rewards the hunter.
- Escrow now stores full ItemStack serialization, retaining enchantments and metadata.
- Escrow and active sentences persist to ronan-data.yml; offline escrow is retained and restored on return.
- Persistent state is periodically flushed every 30 seconds.
- Rollback skips changed cells to reduce overwriting newer player edits.
- Version metadata updated to 17.0.0.
- No capital datapack or capital construction commands are included.

================================================================================
FILE: BUILD_STATUS.md
LINES: 21 | BYTES: 1400
================================================================================

# RONAN v17.0 — Build and Validation Report

## Static checks
- Plugin source retained and versioned to 17.0.0.
- Rank definitions: exactly 20; unique Hex colors checked separately.
- Added `/ronan ranks` display command.
- Added capture line-of-sight, range, permission, target eligibility and cooldown checks.
- Successful capture now applies a configured jail sentence and reward.
- Escrow stores complete serialized ItemStack data (including metadata/enchantments), not only material and amount.
- Escrow and active sentences are persisted in `ronan-data.yml`; expired escrow is retained while the player is offline and restored on return.
- Periodic persistent-data save added.
- Rollback now skips changed cells rather than overwriting later block edits.
- Capital datapack remains absent.
- OpenAI secrets remain environment-only.
- Plugin metadata, Maven coordinates and GitHub artifact name updated to 17.0.

## Validation limits
- YAML parsing, XML parsing, ZIP integrity and static source checks are performed for this package.
- Full Maven compilation and Paper runtime tests require JDK 25, Maven, Paper 26.3, Geyser/Floodgate and Citizens; those live services are not available in this build environment.
- No ready-to-install JAR is claimed.
- NPC navigation, real cross-play GUI behavior, TPS under load, and persistence through a live crash still require test-server verification.

================================================================================
FILE: INSTALL_AR.txt
LINES: 18 | BYTES: 1083
================================================================================

تركيب RONAN v17

1) خذ نسخة احتياطية من عالمك ومجلد plugins.
2) شغّل Paper 26.3 باستخدام Java 25.
3) ثبّت Geyser وFloodgate إذا أردت دخول لاعبي Bedrock.
4) ثبّت Citizens المتوافق مع Paper إذا أردت ظهور RONAN كشخصية Player NPC.
5) افتح مجلد plugin-source ونفّذ:
   mvn -B clean package
6) انسخ ملف target/RoyalEmpireRONAN-17.0-Paper26.3-UltimateJustice.jar إلى plugins ثم أعد تشغيل السيرفر.
7) اضبط emperor.uuid وموضع السجن في plugins/RoyalEmpireRONAN/config.yml.
8) امنح الصلاحيات عبر LuckPerms:
   /lp user PlayerName permission set ronan.hunter true
   /lp user AdminName permission set ronan.admin true
9) مفاتيح OpenAI تُضبط كمتغيرات بيئة ولا تُرسل في المحادثة ولا تضعها داخل JAR:
   RONAN_OPENAI_PRIMARY_KEY
   RONAN_OPENAI_SECONDARY_KEY

هذه حزمة مصدر وليست JAR جاهزاً. اختبرها في عالم تجريبي قبل الإنتاج.

================================================================================
FILE: plugin-source/pom.xml
LINES: 87 | BYTES: 3506
================================================================================

<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.royalempire</groupId>
    <artifactId>RoyalEmpireRONAN</artifactId>
    <version>17.0.0</version>
    <packaging>jar</packaging>
    <name>Royal Empire RONAN Open World Justice</name>

    <properties>
        <maven.compiler.release>25</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <paper.version>26.3.build.273-stable</paper.version>
        <gson.version>2.13.1</gson.version>
    </properties>

    <repositories>
        <repository>
            <id>papermc</id>
            <url>https://repo.papermc.io/repository/maven-public/</url>
        </repository>
        <repository>
            <id>central</id>
            <url>https://repo.maven.apache.org/maven2/</url>
        </repository>
    </repositories>

    <dependencies>
        <dependency>
            <groupId>io.papermc.paper</groupId>
            <artifactId>paper-api</artifactId>
            <version>${paper.version}</version>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>com.google.code.gson</groupId>
            <artifactId>gson</artifactId>
            <version>${gson.version}</version>
        </dependency>
    </dependencies>

    <build>
        <finalName>RoyalEmpireRONAN-17.0-Paper26.3-UltimateJustice</finalName>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.14.1</version>
                <configuration>
                    <release>25</release>
                    <encoding>UTF-8</encoding>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.6.0</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals><goal>shade</goal></goals>
                        <configuration>
                            <createDependencyReducedPom>false</createDependencyReducedPom>
                            <relocations>
                                <relocation>
                                    <pattern>com.google.gson</pattern>
                                    <shadedPattern>com.royalempire.ronan.libs.gson</shadedPattern>
                                </relocation>
                            </relocations>
                            <filters>
                                <filter>
                                    <artifact>*:*</artifact>
                                    <excludes>
                                        <exclude>META-INF/*.SF</exclude>
                                        <exclude>META-INF/*.DSA</exclude>
                                        <exclude>META-INF/*.RSA</exclude>
                                    </excludes>
                                </filter>
                            </filters>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>

================================================================================
FILE: plugin-source/.github/workflows/build.yml
LINES: 24 | BYTES: 670
================================================================================

name: Build RoyalEmpireRONAN
on:
  workflow_dispatch:
  push:
    branches: [ main, master ]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up Java 25
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '25'
          cache: maven
      - name: Build plugin
        run: mvn -B -ntp clean package
      - name: Upload plugin JAR
        uses: actions/upload-artifact@v4
        with:
          name: RoyalEmpireRONAN-17.0-Paper26.3-UltimateJustice
          path: target/RoyalEmpireRONAN-17.0-Paper26.3-UltimateJustice.jar
          if-no-files-found: error

================================================================================
FILE: plugin-source/src/main/resources/plugin.yml
LINES: 22 | BYTES: 895
================================================================================

name: RoyalEmpireRONAN
version: 17.0.0
main: com.royalempire.ronan.RoyalEmpirePlugin
api-version: '26.3'
author: SajjadAhmed
description: Royal Empire RONAN v17.0 - Open World Justice & Player NPC, safe building, Java/Bedrock cross-play
softdepend: [Geyser-Spigot, floodgate, Citizens]
commands:
  ronan:
    description: RONAN open-world guardian, 20 ranks, criminal bounty hunting, AI architect
    usage: /ronan <open|rank|wanted|capture|build|search|fetch|import|schematics|buildfile|buildstatus|pausebuild|resumebuild|undo|brain|keys|switchkey|investigate|rollback>
    aliases: [re, empire]
permissions:
  ronan.admin:
    description: Full RONAN administration and build permissions
    default: op
  ronan.architect.import:
    description: Import online schematic files
    default: op
  ronan.hunter:
    description: Criminal Hunter rank and bounty capture rewards
    default: false

================================================================================
FILE: plugin-source/src/main/resources/config.yml
LINES: 73 | BYTES: 1867
================================================================================

# Royal Empire RONAN v17.0 - Paper 26.3 / Java 25 / Geyser + Floodgate + optional Citizens
# API secrets are intentionally NOT stored in this file.
ai:
  enabled: true
  provider: "OpenAI"
  model: "gpt-5.4-mini"
  active_key_index: 1
  # Configure at the host/systemd/container level:
  # RONAN_OPENAI_PRIMARY_KEY
  # RONAN_OPENAI_SECONDARY_KEY
  # Both values are read from environment variables and never written to disk.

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

architect:
  enabled: true
  online_search: true
  # Supports Sponge Schematic v2/v3 (.schem); .litematic is not supported yet.
  max_download_bytes: 33554432
  max_blocks_per_build: 500000
  max_dimension: 256
  max_queue: 4
  blocks_per_tick: 160
  max_blocks_per_tick: 360
  pause_tps_below: 17.0
  pause_average_tick_ms_above: 48.0
  # Safe by default: only place into air blocks; liquids/plants/solid blocks are preserved.
  # Destructive replacement requires explicit operator opt-in + command token CONFIRM.
  allow_replace_mode: false
  place_air: false

jail:
  x: 0.5
  y: 100.0
  z: 0.5
  radius: 6.0

exile:
  x: 12000.0
  y: 90.0
  z: 12000.0

# Set this to the single trusted account UUID. No automatic emperor promotion.
emperor:
  uuid: ""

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

================================================================================
FILE: plugin-source/src/main/java/com/royalempire/ronan/architect/ArchitectEngine.java
LINES: 1366 | BYTES: 76113
================================================================================

package com.royalempire.ronan.architect;

import com.royalempire.ronan.RoyalEmpirePlugin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.Location;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * RONAN's safe online blueprint importer and adaptive Sponge-Schematic builder.
 * Network and NBT parsing run asynchronously. All Bukkit world mutations run on
 * the main thread. Remote files are treated as data only; no scripts are executed.
 */
public final class ArchitectEngine {
    private static final long DEFAULT_MAX_DOWNLOAD = 32L * 1024L * 1024L;
    private static final Set<String> ALLOWED_HOSTS = Set.of(
            "cdn.modrinth.com", "modrinth.com", "www.modrinth.com",
            "github.com", "raw.githubusercontent.com", "githubusercontent.com",
            "www.planetminecraft.com", "planetminecraft.com"
    );
    private static final Set<Material> NEVER_PLACE = Set.of(
            Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.JIGSAW, Material.BARRIER, Material.BEDROCK,
            Material.END_PORTAL_FRAME, Material.SPAWNER, Material.TRIAL_SPAWNER,
            Material.VAULT, Material.END_PORTAL, Material.NETHER_PORTAL,
            Material.END_GATEWAY, Material.MOVING_PISTON, Material.PISTON_HEAD,
            Material.TNT, Material.FIRE, Material.SOUL_FIRE, Material.LAVA, Material.WATER
    );
    private static final Set<Material> TILE_BLOCKS_TO_SKIP = Set.of(
            Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST, Material.BARREL,
            Material.SHULKER_BOX, Material.FURNACE, Material.BLAST_FURNACE, Material.SMOKER,
            Material.HOPPER, Material.DROPPER, Material.DISPENSER, Material.BREWING_STAND,
            Material.BEACON, Material.ENCHANTING_TABLE, Material.SPAWNER, Material.TRIAL_SPAWNER,
            Material.JUKEBOX, Material.NOTE_BLOCK, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.BEEHIVE, Material.BEE_NEST, Material.LECTERN, Material.COMMAND_BLOCK,
            Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK, Material.JIGSAW,
            Material.STRUCTURE_BLOCK, Material.END_PORTAL_FRAME, Material.DECORATED_POT
    );

    private final JavaPlugin plugin;
    private final HttpClient http;
    private final Path schematicsDir;
    private final Path undoDir;
    private final Path stateFile;
    private final Deque<PendingBuild> queue = new ArrayDeque<>();
    private final AtomicInteger outstandingLoads = new AtomicInteger();

    private BuildJob activeJob;
    private BukkitTask buildTask;
    private boolean closed;
    private String pausedDescription = "";

    public ArchitectEngine(JavaPlugin plugin) {
        this.plugin = plugin;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        Path root = plugin.getDataFolder().toPath();
        this.schematicsDir = root.resolve("schematics");
        this.undoDir = root.resolve("undo");
        this.stateFile = root.resolve("active-build.properties");
        try {
            Files.createDirectories(schematicsDir);
            Files.createDirectories(undoDir);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not create architect data folders: " + e.getMessage());
        }
    }

    public boolean isBuildBusy() { return activeJob != null || !queue.isEmpty() || outstandingLoads.get() > 0; }

    public void enable() {
        if (!plugin.getConfig().getBoolean("architect.enabled", true)) return;
        Bukkit.getScheduler().runTaskLater(plugin, this::tryResumeSavedBuild, 40L);
    }

    public void shutdown() {
        closed = true;
        if (buildTask != null) buildTask.cancel();
        if (activeJob != null) {
            flushAndClose(activeJob);
            releaseBuildChunkTicket(activeJob);
            saveActiveState(activeJob);
            plugin.getLogger().warning("Paused architect project " + activeJob.fileName + " at block " + activeJob.index + ". It will resume after restart.");
        }
    }

    public void searchOnline(Player player, String query) {
        if (!plugin.getConfig().getBoolean("architect.online_search", true)) {
            player.sendMessage("§cالبحث عبر الإنترنت معطّل في config.yml.");
            return;
        }
        String clean = query == null ? "" : query.trim();
        if (clean.length() < 2 || clean.length() > 100) {
            player.sendMessage("§cاكتب عبارة بحث من 2 إلى 100 حرف.");
            return;
        }
        player.sendMessage("§b[RONAN Architect] §eيبحث في مكتبة Modrinth عن: §f" + clean);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String url = "https://api.modrinth.com/v2/search?query=" + URLEncoder.encode(clean, StandardCharsets.UTF_8)
                        + "&facets=%5B%5B%22project_type%3Aworld%22%5D%5D&limit=8";
                JsonObject response = getJson(URI.create(url), "application/json");
                JsonArray hits = response.has("hits") && response.get("hits").isJsonArray()
                        ? response.getAsJsonArray("hits") : new JsonArray();
                List<String> results = new ArrayList<>();
                for (int i = 0; i < Math.min(6, hits.size()); i++) {
                    JsonObject hit = hits.get(i).getAsJsonObject();
                    String id = stringValue(hit, "project_id", "");
                    String title = stringValue(hit, "title", "مشروع بلا اسم");
                    String description = stringValue(hit, "description", "");
                    if (!id.isBlank()) results.add("§e" + (i + 1) + ". §f" + title + " §7[" + id + "]\n§7" + trim(description, 110));
                }
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (results.isEmpty()) {
                        player.sendMessage("§eلم تظهر نتائج مناسبة. جرّب كلمات مثل: castle, palace, skyscraper, city.");
                        return;
                    }
                    player.sendMessage("§6§l[نتائج RONAN من Modrinth] §7استخدم /ronan fetch <ID> لمحاولة تنزيل مخطط .schem من ملفات المشروع.");
                    results.forEach(player::sendMessage);
                });
            } catch (Exception e) {
                sendAsync(player, "§cفشل البحث: " + safeMessage(e));
            }
        });
    }

    /**
     * Natural-language Internet-to-build workflow. GPT only normalizes the request
     * into search terms; the actual blueprint must be a validated Sponge .schem
     * attachment from Modrinth. No remote code or commands are executed.
     */
    public void autoBuildFromInternet(Player player, String prompt) {
        String clean = prompt == null ? "" : prompt.trim();
        if (clean.length() < 2 || clean.length() > 120) {
            player.sendMessage("§cاكتب وصفاً من 2 إلى 120 حرفاً.");
            return;
        }
        int maxQueue = Math.max(1, plugin.getConfig().getInt("architect.max_queue", 4));
        if (queue.size() + outstandingLoads.get() + (activeJob == null ? 0 : 1) >= maxQueue) {
            player.sendMessage("§cطابور البناء ممتلئ حالياً.");
            return;
        }
        outstandingLoads.incrementAndGet();
        player.sendMessage("§b[RONAN AI Architect] §eيفهم وصفك، يبحث عن مخطط على الإنترنت، ويتحقق من ملف البناء قبل التنفيذ...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String query = normalizeBuildQuery(clean);
                JsonObject search = getJson(URI.create("https://api.modrinth.com/v2/search?query="
                        + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&limit=12"), "application/json");
                JsonArray hits = search.has("hits") && search.get("hits").isJsonArray()
                        ? search.getAsJsonArray("hits") : new JsonArray();
                Blueprint selectedBlueprint = null;
                String selectedName = null;
                String attribution = null;
                outer:
                for (int i = 0; i < Math.min(12, hits.size()); i++) {
                    JsonObject hit = hits.get(i).getAsJsonObject();
                    String projectId = stringValue(hit, "project_id", "");
                    if (!projectId.matches("[A-Za-z0-9_-]{3,64}")) continue;
                    JsonArray versions;
                    try {
                        versions = getJsonArray(URI.create("https://api.modrinth.com/v2/project/" + projectId + "/version"));
                    } catch (Exception ignored) { continue; }
                    for (int vi = 0; vi < Math.min(5, versions.size()); vi++) {
                        JsonObject version = versions.get(vi).getAsJsonObject();
                        if (!version.has("files") || !version.get("files").isJsonArray()) continue;
                        for (JsonElement item : version.getAsJsonArray("files")) {
                            if (!item.isJsonObject()) continue;
                            JsonObject file = item.getAsJsonObject();
                            String filename = stringValue(file, "filename", "");
                            String lower = filename.toLowerCase(Locale.ROOT);
                            if (!lower.endsWith(".schem") && !lower.endsWith(".zip")) continue;
                            long declaredSize = file.has("size") && file.get("size").isJsonPrimitive()
                                    ? file.get("size").getAsLong() : -1L;
                            if (declaredSize > maxDownloadBytes()) continue;
                            String fileUrl = stringValue(file, "url", "");
                            if (fileUrl.isBlank()) continue;
                            try {
                                byte[] downloaded = download(validateRemoteUri(fileUrl), maxDownloadBytes());
                                byte[] schematic = extractSchematic(downloaded, lower.endsWith(".zip"));
                                Blueprint blueprint = parseSchematic(schematic, maxBlocks(), maxDimension());
                                String title = stringValue(hit, "title", "Modrinth-" + projectId);
                                String name = sanitizeName(title + "-" + projectId + "-" + System.currentTimeMillis());
                                String saved = saveSchematic(name, schematic);
                                JsonObject project = null;
                                try { project = getJson(URI.create("https://api.modrinth.com/v2/project/" + projectId), "application/json"); }
                                catch (Exception ignored) { }
                                String projectTitle = project == null ? title : stringValue(project, "title", title);
                                String slug = project == null ? projectId : stringValue(project, "slug", projectId);
                                String license = project == null ? "Unknown; review creator terms" : licenseValue(project);
                                attribution = "Project: " + projectTitle + " (" + projectId + ")\n"
                                        + "Source: https://modrinth.com/project/" + slug + "\n"
                                        + "License metadata: " + license + "\n"
                                        + "User prompt: " + clean + "\nNormalized search: " + query + "\n"
                                        + "Note: confirm the project's license and attribution rules before public redistribution.";
                                Files.writeString(schematicsDir.resolve(saved + ".source.txt"), attribution, StandardCharsets.UTF_8);
                                selectedBlueprint = blueprint;
                                selectedName = saved;
                                break outer;
                            } catch (Exception ignored) {
                                // The result may be a world ZIP without a .schem; continue to the next candidate.
                            }
                        }
                    }
                }
                final Blueprint blueprint = selectedBlueprint;
                final String filename = selectedName;
                final String source = attribution;
                if (blueprint == null || filename == null) throw new IOException("لم أعثر على ملف Sponge .schem صالح ضمن نتائج البحث. جرّب وصفاً آخر أو استخدم /ronan search ثم /ronan fetch.");
                Bukkit.getScheduler().runTask(plugin, () -> {
                    outstandingLoads.decrementAndGet();
                    if (!player.isOnline() || closed) return;
                    PendingBuild pending = new PendingBuild(filename, blueprint, player.getUniqueId(), player.getName(),
                            player.getWorld().getName(), player.getLocation().getBlockX() + 3,
                            player.getLocation().getBlockY(), player.getLocation().getBlockZ() + 3, false);
                    queue.addLast(pending);
                    player.sendMessage("§aوجد RONAN مخططاً صالحاً وأدخله إلى طابور البناء: §f" + filename);
                    player.sendMessage("§7الحجم: " + blueprint.width + "×" + blueprint.height + "×" + blueprint.length
                            + " §7| خلايا: §b" + blueprint.blocks.length + " §7| الوضع: §aآمن غير هدّام");
                    player.sendMessage("§7المصدر والترخيص محفوظان في ملف .source.txt داخل مجلد schematics.");
                    startNextBuild();
                });
            } catch (Exception e) {
                outstandingLoads.decrementAndGet();
                sendAsync(player, "§cلم يبدأ البناء التلقائي: " + safeMessage(e));
            }
        });
    }

    private String normalizeBuildQuery(String prompt) {
        int active = plugin.getConfig().getInt("ai.active_key_index", 1) == 2 ? 2 : 1;
        String env = active == 1 ? "RONAN_OPENAI_PRIMARY_KEY" : "RONAN_OPENAI_SECONDARY_KEY";
        String key = System.getenv(env);
        if (key == null || key.isBlank()) {
            String q = prompt.toLowerCase(Locale.ROOT);
            q = q.replace("ناطحة سحاب", "skyscraper").replace("برج", "tower").replace("قصر", "palace")
                    .replace("قلعة", "castle").replace("مسجد", "mosque").replace("مدينة", "city")
                    .replace("جسر", "bridge").replace("ملعب", "stadium").replace("هرم", "pyramid")
                    .replace("قرية", "village").replace("حديث", "modern").replace("مستقبلي", "futuristic");
            return q;
        }
        JsonObject body = new JsonObject();
        body.addProperty("model", plugin.getConfig().getString("ai.model", "gpt-5.4-mini"));
        body.addProperty("max_completion_tokens", 80);
        JsonArray messages = new JsonArray();
        JsonObject system = new JsonObject();
        system.addProperty("role", "system");
        system.addProperty("content", "Convert the user's Minecraft architecture request into one concise English search query for a downloadable Minecraft Sponge schematic (.schem). Return only the query, no explanation, no URLs, no commands.");
        messages.add(system);
        JsonObject user = new JsonObject();
        user.addProperty("role", "user");
        user.addProperty("content", prompt);
        messages.add(user);
        body.add("messages", messages);
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/chat/completions"))
                .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + key.trim())
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) throw new IOException("OpenAI HTTP " + response.statusCode());
            JsonObject result = JsonParser.parseString(response.body()).getAsJsonObject();
            String query = result.getAsJsonArray("choices").get(0).getAsJsonObject()
                    .getAsJsonObject("message").get("content").getAsString().trim();
            query = query.replaceAll("[\\r\\n]+", " ").replaceAll("https?://\\S+", "").trim();
            return query.isBlank() ? prompt : query.substring(0, Math.min(120, query.length()));
        } catch (Exception ex) {
            plugin.getLogger().warning("AI query normalization failed; using local search terms: " + safeMessage(ex));
            return prompt;
        }
    }

    public void fetchModrinthProject(Player player, String projectId) {
        String id = projectId == null ? "" : projectId.trim();
        if (!id.matches("[A-Za-z0-9_-]{3,64}")) {
            player.sendMessage("§cمعرّف مشروع Modrinth غير صالح.");
            return;
        }
        player.sendMessage("§b[RONAN Architect] §eيفحص ملفات المشروع " + id + " بحثاً عن مخطط Sponge .schem...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                JsonArray versions = getJsonArray(URI.create("https://api.modrinth.com/v2/project/" + id + "/version"));
                String downloadUrl = null;
                String suggestedName = "modrinth-" + id;
                outer:
                for (JsonElement versionElement : versions) {
                    if (!versionElement.isJsonObject()) continue;
                    JsonObject version = versionElement.getAsJsonObject();
                    if (!version.has("files") || !version.get("files").isJsonArray()) continue;
                    JsonArray files = version.getAsJsonArray("files");
                    for (JsonElement fileElement : files) {
                        if (!fileElement.isJsonObject()) continue;
                        JsonObject file = fileElement.getAsJsonObject();
                        String filename = stringValue(file, "filename", "");
                        String candidate = stringValue(file, "url", "");
                        String lower = filename.toLowerCase(Locale.ROOT);
                        if ((lower.endsWith(".schem") || lower.endsWith(".zip")) && !candidate.isBlank()) {
                            downloadUrl = candidate;
                            suggestedName = sanitizeName(filename.replaceFirst("(?i)\\.(schem|zip)$", ""));
                            break outer;
                        }
                    }
                }
                if (downloadUrl == null) {
                    sendAsync(player, "§eلم يحتوِ المشروع على ملف .schem أو ZIP قابل للاستيراد. جرّب مشروعاً آخر أو /ronan import <رابط مباشر>.");
                    return;
                }
                URI uri = validateRemoteUri(downloadUrl);
                byte[] downloaded = download(uri, maxDownloadBytes());
                byte[] schematic = extractSchematic(downloaded, isZip(downloaded));
                String saved = saveSchematic(suggestedName, schematic);
                sendAsync(player, "§aتم استيراد المخطط بعد فحصه: §f" + saved + " §7(" + schematic.length + " bytes). استخدم /ronan buildfile " + saved + " لتجهيزه.");
            } catch (Exception e) {
                sendAsync(player, "§cتعذّر جلب المخطط: " + safeMessage(e));
            }
        });
    }

    public void importDirectUrl(Player player, String rawUrl) {
        String value = rawUrl == null ? "" : rawUrl.trim();
        if (value.length() > 1500) {
            player.sendMessage("§cالرابط طويل جداً.");
            return;
        }
        player.sendMessage("§b[RONAN Architect] §eيتحقق من الرابط وينزّل ملف المخطط بأمان...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                URI uri = validateRemoteUri(value);
                byte[] downloaded = download(uri, maxDownloadBytes());
                boolean zip = value.toLowerCase(Locale.ROOT).contains(".zip") || isZip(downloaded);
                byte[] schematic = extractSchematic(downloaded, zip);
                String fileName = saveSchematic("imported-" + System.currentTimeMillis(), schematic);
                sendAsync(player, "§aتم الاستيراد والفحص بنجاح: §f" + fileName + " §7— نفّذ /ronan buildfile " + fileName + " للمعاينة والبناء.");
            } catch (Exception e) {
                sendAsync(player, "§cرفض الاستيراد أو فشل: " + safeMessage(e));
            }
        });
    }

    public void listSchematics(Player player) {
        try {
            List<String> files;
            try (var stream = Files.list(schematicsDir)) {
                files = stream.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".schem"))
                        .map(p -> p.getFileName().toString()).sorted().limit(30).toList();
            }
            player.sendMessage("§6§l[مكتبة مخططات RONAN] §7عدد الملفات: " + files.size());
            if (files.isEmpty()) player.sendMessage("§7لا توجد مخططات بعد. ابدأ بـ /ronan search castle");
            else files.forEach(f -> player.sendMessage("§e• §f" + f));
        } catch (IOException e) {
            player.sendMessage("§cتعذّر قراءة مكتبة المخططات: " + safeMessage(e));
        }
    }

    public void enqueueBuild(Player player, String rawFileName, boolean replaceExisting) {
        if (plugin instanceof RoyalEmpirePlugin ronan && ronan.isProceduralBuildRunning()) {
            player.sendMessage("§eيوجد بناء هندسي إجرائي نشط. انتظر انتهاءه قبل تشغيل مخطط مستورد.");
            return;
        }
        String name = sanitizeName(rawFileName);
        if (name.isBlank()) {
            player.sendMessage("§cاسم المخطط غير صالح.");
            return;
        }
        Path file = schematicsDir.resolve(name.endsWith(".schem") ? name : name + ".schem").normalize();
        if (!file.startsWith(schematicsDir) || !Files.isRegularFile(file)) {
            player.sendMessage("§cلم أجد الملف. استخدم /ronan schematics لعرض المكتبة.");
            return;
        }
        if (replaceExisting && !plugin.getConfig().getBoolean("architect.allow_replace_mode", false)) {
            player.sendMessage("§cوضع الاستبدال معطّل في config.yml لحماية تضاريس العالم. فعّل architect.allow_replace_mode بعد أخذ نسخة احتياطية.");
            return;
        }
        int maxQueue = Math.max(1, plugin.getConfig().getInt("architect.max_queue", 4));
        if (queue.size() + outstandingLoads.get() + (activeJob == null ? 0 : 1) >= maxQueue) {
            player.sendMessage("§cقائمة البناء ممتلئة حالياً. انتظر انتهاء مشروع أو خفّض عدد الطلبات.");
            return;
        }
        outstandingLoads.incrementAndGet();
        player.sendMessage("§b[RONAN Architect] §eيفك المخطط ويتحقق من حجمه وكتلته قبل إدخاله إلى طابور البناء...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Blueprint blueprint = parseSchematic(file, maxBlocks(), maxDimension());
                Bukkit.getScheduler().runTask(plugin, () -> {
                    outstandingLoads.decrementAndGet();
                    if (!player.isOnline() || closed) return;
                    PendingBuild pending = new PendingBuild(file.getFileName().toString(), blueprint,
                            player.getUniqueId(), player.getName(), player.getWorld().getName(),
                            player.getLocation().getBlockX() + 3, player.getLocation().getBlockY(),
                            player.getLocation().getBlockZ() + 3, replaceExisting);
                    queue.addLast(pending);
                    player.sendMessage("§aتم فحص المخطط: §f" + blueprint.width + "×" + blueprint.height + "×" + blueprint.length
                            + " §7| البلوكات: §b" + blueprint.blocks.length + " §7| الموضع: §f" + pending.x + "," + pending.y + "," + pending.z);
                    player.sendMessage(replaceExisting
                            ? "§eوضع الاستبدال مفعل: سيتجاوز البلوكات العادية مع حفظ بيانات التراجع. البلوكات الحساسة محمية دائماً."
                            : "§eالوضع الآمن: يضع البناء في الفراغ والبلوكات القابلة للاستبدال فقط؛ لن يهدم التضاريس الصلبة.");
                    startNextBuild();
                });
            } catch (Exception e) {
                outstandingLoads.decrementAndGet();
                sendAsync(player, "§cرفض المخطط بعد الفحص: " + safeMessage(e));
            }
        });
    }

    public void showBuildStatus(Player player) {
        if (activeJob == null) {
            player.sendMessage("§eلا يوجد بناء نشط حالياً. §7في الطابور: " + queue.size());
        } else {
            int total = activeJob.blueprint.blocks.length;
            double percent = total == 0 ? 100.0 : activeJob.index * 100.0 / total;
            player.sendMessage(String.format(Locale.ROOT,
                    "§6[RONAN Architect] §e%s §7| §b%.1f%% §7(%d/%d) §7| الطابور: %d",
                    activeJob.fileName, percent, activeJob.index, total, queue.size()));
        }
        if (!pausedDescription.isBlank()) player.sendMessage("§eآخر مشروع محفوظ للاستئناف: " + pausedDescription + " — /ronan resumebuild");
    }

    public void pauseBuild(Player player) {
        if (activeJob == null) {
            player.sendMessage("§eلا يوجد مشروع نشط لإيقافه.");
            return;
        }
        if (buildTask != null) buildTask.cancel();
        flushAndClose(activeJob);
        releaseBuildChunkTicket(activeJob);
        saveActiveState(activeJob);
        pausedDescription = activeJob.fileName + " عند البلوك " + activeJob.index;
        player.sendMessage("§eتم إيقاف البناء مؤقتاً وحفظ تقدمه. استخدم /ronan resumebuild للاستكمال.");
        activeJob = null;
        buildTask = null;
    }

    public void resumeBuild(Player player) {
        if (activeJob != null) {
            player.sendMessage("§eهناك مشروع قيد التنفيذ بالفعل.");
            return;
        }
        if (!Files.isRegularFile(stateFile)) {
            player.sendMessage("§cلا يوجد مشروع محفوظ للاستئناف.");
            return;
        }
        player.sendMessage("§b[RONAN Architect] §eيجري استعادة المخطط وحالة البناء...");
        resumeStateAsync(player);
    }

    public void undoLastBuild(Player player) {
        if (activeJob != null) {
            player.sendMessage("§cأوقف البناء أولاً قبل التراجع.");
            return;
        }
        try {
            List<Path> candidates;
            try (var stream = Files.list(undoDir)) {
                candidates = stream.filter(p -> p.getFileName().toString().startsWith(player.getUniqueId().toString() + "-"))
                        .filter(p -> p.getFileName().toString().endsWith(".rundo"))
                        .sorted(Comparator.comparingLong(this::lastModified).reversed()).toList();
            }
            if (candidates.isEmpty()) {
                player.sendMessage("§eلا يوجد سجل تراجع لهذا اللاعب.");
                return;
            }
            Path log = candidates.get(0);
            DataInputStream input = new DataInputStream(new BufferedInputStream(Files.newInputStream(log)));
            String worldName = input.readUTF();
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                input.close();
                player.sendMessage("§cعالم المشروع غير محمّل: " + worldName);
                return;
            }
            player.sendMessage("§eبدأ التراجع عن آخر مشروع. سيتم التنفيذ على دفعات حسب أداء السيرفر...");
            new BukkitRunnable() {
                int restored;
                int skipped;
                final Set<Long> restoredPositions = new HashSet<>();
                Integer pendingX, pendingY, pendingZ;
                String pendingData;
                boolean chunkRequestPending;
                boolean chunkLoadFailed;
                int ticketX = Integer.MIN_VALUE;
                int ticketZ = Integer.MIN_VALUE;
                @Override public void run() {
                    if (chunkLoadFailed) { finish(); if (player.isOnline()) player.sendMessage("§cفشل تحميل Chunk أثناء التراجع؛ توقف التنفيذ بأمان."); return; }
                    int budget = adaptiveBudget();
                    for (int i = 0; i < budget; i++) {
                        try {
                            if (pendingX == null) {
                                pendingX = input.readInt();
                                pendingY = input.readInt();
                                pendingZ = input.readInt();
                                pendingData = input.readUTF();
                                if (pendingY < world.getMinHeight() || pendingY >= world.getMaxHeight()) {
                                    skipped++; clearPending(); continue;
                                }
                                long positionKey = (((long) pendingX & 0x3ffffffL) << 38)
                                        | (((long) pendingZ & 0x3ffffffL) << 12) | ((long) pendingY & 0xfffL);
                                // If a build resumed after a stale checkpoint, keep the first pre-build state.
                                if (!restoredPositions.add(positionKey)) { skipped++; clearPending(); continue; }
                            }
                            int cx = pendingX >> 4;
                            int cz = pendingZ >> 4;
                            if (ticketX != cx || ticketZ != cz || !world.isChunkLoaded(cx, cz)) {
                                if (!world.isChunkLoaded(cx, cz)) {
                                    if (!chunkRequestPending) {
                                        chunkRequestPending = true;
                                        world.getChunkAtAsync(cx, cz, true).whenComplete((chunk, failure) -> {
                                            chunkRequestPending = false;
                                            if (failure != null || chunk == null) { chunkLoadFailed = true; return; }
                                            switchUndoChunkTicket(cx, cz);
                                        });
                                    }
                                    return;
                                }
                                switchUndoChunkTicket(cx, cz);
                            }
                            Block block = world.getBlockAt(pendingX, pendingY, pendingZ);
                            if (isProtectedExisting(block)) {
                                skipped++;
                            } else {
                                try {
                                    BlockData old = Bukkit.createBlockData(pendingData);
                                    block.setBlockData(old, false);
                                    restored++;
                                } catch (IllegalArgumentException ex) {
                                    skipped++;
                                }
                            }
                            clearPending();
                        } catch (EOFException eof) {
                            finish();
                            return;
                        } catch (IOException e) {
                            finish();
                            if (player.isOnline()) player.sendMessage("§cتوقف التراجع بسبب تلف سجل الاستعادة: " + safeMessage(e));
                            return;
                        }
                    }
                }
                private void switchUndoChunkTicket(int cx, int cz) {
                    if (ticketX != Integer.MIN_VALUE && ticketZ != Integer.MIN_VALUE) {
                        world.removePluginChunkTicket(ticketX, ticketZ, plugin);
                    }
                    world.addPluginChunkTicket(cx, cz, plugin);
                    ticketX = cx;
                    ticketZ = cz;
                }
                private void clearPending() { pendingX = pendingY = pendingZ = null; pendingData = null; }
                private void finish() {
                    cancel();
                    if (ticketX != Integer.MIN_VALUE && ticketZ != Integer.MIN_VALUE) {
                        world.removePluginChunkTicket(ticketX, ticketZ, plugin);
                        ticketX = ticketZ = Integer.MIN_VALUE;
                    }
                    try { input.close(); } catch (IOException ignored) {}
                    if (player.isOnline()) player.sendMessage("§aاكتمل/توقف التراجع: §b" + restored + " §aبلوك مستعاد، وتم تجاوز §e" + skipped + " §aبلوك محمي/غير صالح.");
                }
            }.runTaskTimer(plugin, 1L, 1L);
        } catch (Exception e) {
            player.sendMessage("§cتعذّر بدء التراجع: " + safeMessage(e));
        }
    }

    private void startNextBuild() {
        if (closed || activeJob != null || queue.isEmpty()) return;
        PendingBuild pending = queue.removeFirst();
        World world = Bukkit.getWorld(pending.worldName);
        if (world == null) {
            Player owner = Bukkit.getPlayer(pending.ownerId);
            if (owner != null) owner.sendMessage("§cتعذّر بدء البناء لأن العالم غير موجود: " + pending.worldName);
            startNextBuild();
            return;
        }
        BlockData[] palette = new BlockData[pending.blueprint.palette.length];
        for (int i = 0; i < palette.length; i++) {
            String state = pending.blueprint.palette[i];
            try {
                BlockData data = Bukkit.createBlockData(state);
                Material type = data.getMaterial();
                if (isUnsafeMaterial(type)) {
                    palette[i] = null;
                } else {
                    palette[i] = data;
                }
            } catch (IllegalArgumentException ex) {
                palette[i] = null;
            }
        }
        String undoName = pending.ownerId + "-" + System.currentTimeMillis() + ".rundo";
        Path undoFile = undoDir.resolve(undoName);
        try {
            DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(undoFile), 64 * 1024));
            output.writeUTF(world.getName());
            activeJob = new BuildJob(pending, world, palette, undoFile, output, 0);
            saveActiveState(activeJob);
            startBuildTask();
            notifyOwner(activeJob, "§aبدأ البناء: §f" + pending.fileName + " §7— دفعات متكيفة، مع سجل تراجع.");
        } catch (IOException e) {
            activeJob = null;
            notify(pending.ownerId, "§cتعذّر إنشاء سجل التراجع: " + safeMessage(e));
        }
    }

    private void startBuildTask() {
        if (activeJob == null || buildTask != null) return;
        buildTask = new BukkitRunnable() {
            private int sinceSave;
            private int sinceFlushTicks;
            @Override public void run() {
                BuildJob job = activeJob;
                if (job == null) { cancel(); buildTask = null; return; }
                double[] tps = Bukkit.getTPS();
                double tps1m = tps.length == 0 ? 20.0 : tps[0];
                double tickMs = Bukkit.getAverageTickTime();
                double pauseTps = plugin.getConfig().getDouble("architect.pause_tps_below", 17.0);
                double pauseMs = plugin.getConfig().getDouble("architect.pause_average_tick_ms_above", 48.0);
                if (tps1m < pauseTps || tickMs > pauseMs) {
                    if (!job.warnedSlow) {
                        notifyOwner(job, "§eتم تعليق البناء تلقائياً مؤقتاً لأن السيرفر تحت ضغط. سيُستأنف عند تحسن الأداء.");
                        job.warnedSlow = true;
                    }
                    return;
                }
                if (job.warnedSlow) {
                    notifyOwner(job, "§aتحسن أداء السيرفر؛ استؤنف البناء.");
                    job.warnedSlow = false;
                }
                int budget = adaptiveBudget();
                int processed = 0;
                try {
                    while (processed < budget && job.index < job.blueprint.blocks.length) {
                        int flat = job.index;
                        int paletteIndex = job.blueprint.blocks[flat];
                        if (paletteIndex < 0 || paletteIndex >= job.palette.length) {
                            job.index++; processed++; continue;
                        }
                        BlockData desired = job.palette[paletteIndex];
                        if (desired == null || (desired.getMaterial().isAir()
                                && !plugin.getConfig().getBoolean("architect.place_air", false))) {
                            job.index++; processed++; continue;
                        }

                        long xLong = (long) job.pending.x + (flat % job.blueprint.width);
                        long zLong = (long) job.pending.z + ((flat / job.blueprint.width) % job.blueprint.length);
                        long yLong = (long) job.pending.y + (flat / (job.blueprint.width * job.blueprint.length));
                        if (xLong < -29_999_984L || xLong > 29_999_984L
                                || zLong < -29_999_984L || zLong > 29_999_984L
                                || yLong < job.world.getMinHeight() || yLong >= job.world.getMaxHeight()) {
                            job.index++; processed++; continue;
                        }
                        int x = (int) xLong;
                        int y = (int) yLong;
                        int z = (int) zLong;
                        WorldBorder border = job.world.getWorldBorder();
                        Location borderCenter = border.getCenter();
                        double halfBorder = border.getSize() / 2.0;
                        if (Math.abs((x + 0.5) - borderCenter.getX()) > halfBorder
                                || Math.abs((z + 0.5) - borderCenter.getZ()) > halfBorder) {
                            job.index++; processed++; continue;
                        }
                        int chunkX = x >> 4;
                        int chunkZ = z >> 4;
                        // Do not advance the cursor until Paper has asynchronously loaded this chunk.
                        if (!ensureBuildChunkReady(job, chunkX, chunkZ)) return;
                        Block block = job.world.getBlockAt(x, y, z);
                        if (isProtectedExisting(block)) {
                            job.index++; processed++; continue;
                        }
                        Material current = block.getType();
                        boolean replaceable = current.isAir();
                        if (!job.pending.replaceExisting && !replaceable) {
                            job.index++; processed++; continue;
                        }
                        String oldData = block.getBlockData().getAsString();
                        job.undo.writeInt(x);
                        job.undo.writeInt(y);
                        job.undo.writeInt(z);
                        job.undo.writeUTF(oldData);
                        block.setBlockData(desired.clone(), false);
                        job.index++;
                        processed++;
                    }
                    sinceSave += processed;
                    if (processed > 0) sinceFlushTicks++;
                    if (sinceFlushTicks >= 10 || sinceSave >= 5000 || job.index >= job.blueprint.blocks.length) {
                        job.undo.flush();
                        sinceFlushTicks = 0;
                    }
                    if (sinceSave >= 5000) {
                        saveActiveState(job);
                        sinceSave = 0;
                    }
                    if (job.index >= job.blueprint.blocks.length) completeJob(job);
                } catch (Exception e) {
                    notifyOwner(job, "§cتوقف البناء بأمان عند البلوك " + job.index + ": " + safeMessage(e));
                    pauseCurrentJob();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /**
     * Loads only the chunk currently being written. Paper schedules the load and
     * invokes the future completion on the server thread; no large force-load area
     * is created. A plugin ticket keeps just this working chunk available.
     */
    private boolean ensureBuildChunkReady(BuildJob job, int chunkX, int chunkZ) {
        if (job.ticketedChunkX == chunkX && job.ticketedChunkZ == chunkZ
                && job.world.isChunkLoaded(chunkX, chunkZ)) {
            return true;
        }
        if (job.chunkRequestPending) return false;
        if (job.world.isChunkLoaded(chunkX, chunkZ)) {
            switchBuildChunkTicket(job, chunkX, chunkZ);
            return true;
        }
        job.chunkRequestPending = true;
        job.world.getChunkAtAsync(chunkX, chunkZ, true).whenComplete((chunk, failure) -> {
            if (activeJob != job || closed) return;
            job.chunkRequestPending = false;
            if (failure != null || chunk == null) {
                notifyOwner(job, "§cتعذّر تحميل Chunk البناء. أُوقف المشروع بأمان ولم يتم إجبار تحميل المنطقة كاملة.");
                pauseCurrentJob();
                return;
            }
            switchBuildChunkTicket(job, chunkX, chunkZ);
        });
        return false;
    }

    private void switchBuildChunkTicket(BuildJob job, int chunkX, int chunkZ) {
        if (job.ticketedChunkX == chunkX && job.ticketedChunkZ == chunkZ) return;
        releaseBuildChunkTicket(job);
        job.world.addPluginChunkTicket(chunkX, chunkZ, plugin);
        job.ticketedChunkX = chunkX;
        job.ticketedChunkZ = chunkZ;
    }

    private void releaseBuildChunkTicket(BuildJob job) {
        if (job.ticketedChunkX == Integer.MIN_VALUE || job.ticketedChunkZ == Integer.MIN_VALUE) return;
        try { job.world.removePluginChunkTicket(job.ticketedChunkX, job.ticketedChunkZ, plugin); }
        catch (RuntimeException ex) { plugin.getLogger().warning("Could not release architect chunk ticket: " + ex.getMessage()); }
        job.ticketedChunkX = Integer.MIN_VALUE;
        job.ticketedChunkZ = Integer.MIN_VALUE;
    }

    private boolean isUnsafeMaterial(Material material) {
        if (!material.isBlock() || NEVER_PLACE.contains(material) || TILE_BLOCKS_TO_SKIP.contains(material)) return true;
        String name = material.name();
        return name.endsWith("_SIGN") || name.endsWith("_HANGING_SIGN")
                || name.endsWith("_WALL_SIGN") || name.endsWith("_WALL_HANGING_SIGN")
                || name.endsWith("_BANNER") || name.endsWith("_WALL_BANNER")
                || name.endsWith("_HEAD") || name.endsWith("_WALL_HEAD")
                || name.endsWith("_SKULL") || name.endsWith("_WALL_SKULL");
    }

    private int adaptiveBudget() {
        int configured = plugin.getConfig().getInt("architect.blocks_per_tick", 160);
        int maximum = Math.max(10, plugin.getConfig().getInt("architect.max_blocks_per_tick", 360));
        configured = Math.max(10, Math.min(maximum, configured));
        double tps = Bukkit.getTPS().length == 0 ? 20.0 : Bukkit.getTPS()[0];
        double ms = Bukkit.getAverageTickTime();
        if (tps < 17.5 || ms > 42.0) return Math.max(10, configured / 8);
        if (tps < 18.5 || ms > 32.0) return Math.max(10, configured / 4);
        if (tps < 19.3 || ms > 24.0) return Math.max(10, configured / 2);
        return configured;
    }

    private void completeJob(BuildJob job) {
        if (buildTask != null) buildTask.cancel();
        buildTask = null;
        flushAndClose(job);
        releaseBuildChunkTicket(job);
        clearActiveState();
        activeJob = null;
        notifyOwner(job, "§aاكتمل البناء! §7تمت معالجة " + job.blueprint.blocks.length + " خلية مخطط. سجل Undo محفوظ.");
        Bukkit.getLogger().info("RONAN Architect completed " + job.pending.fileName + " for " + job.pending.ownerName + " at "
                + job.pending.worldName + " " + job.pending.x + "," + job.pending.y + "," + job.pending.z);
        startNextBuild();
    }

    private void pauseCurrentJob() {
        if (buildTask != null) buildTask.cancel();
        buildTask = null;
        if (activeJob != null) {
            flushAndClose(activeJob);
            releaseBuildChunkTicket(activeJob);
            saveActiveState(activeJob);
            pausedDescription = activeJob.fileName + " عند البلوك " + activeJob.index;
            activeJob = null;
        }
    }

    private void tryResumeSavedBuild() {
        if (!Files.isRegularFile(stateFile) || closed) return;
        resumeStateAsync(null);
    }

    private void resumeStateAsync(Player requester) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Properties state = loadState();
                String filename = state.getProperty("file", "");
                Path file = schematicsDir.resolve(filename).normalize();
                if (!file.startsWith(schematicsDir) || !Files.isRegularFile(file)) throw new IOException("ملف المخطط المحفوظ غير موجود");
                Blueprint blueprint = parseSchematic(file, maxBlocks(), maxDimension());
                UUID ownerId = UUID.fromString(state.getProperty("owner"));
                String ownerName = state.getProperty("ownerName", "RONAN");
                String worldName = state.getProperty("world", "world");
                int x = Integer.parseInt(state.getProperty("x"));
                int y = Integer.parseInt(state.getProperty("y"));
                int z = Integer.parseInt(state.getProperty("z"));
                int index = Math.max(0, Math.min(blueprint.blocks.length, Integer.parseInt(state.getProperty("index", "0"))));
                boolean replace = Boolean.parseBoolean(state.getProperty("replace", "false"));
                String undoName = state.getProperty("undo", "");
                Path undo = undoDir.resolve(undoName).normalize();
                if (!undo.startsWith(undoDir) || !Files.isRegularFile(undo)) throw new IOException("ملف سجل التراجع غير موجود");
                PendingBuild pending = new PendingBuild(filename, blueprint, ownerId, ownerName, worldName, x, y, z, replace);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    World world = Bukkit.getWorld(worldName);
                    if (world == null || activeJob != null) {
                        if (requester != null) requester.sendMessage("§cتعذّر الاستئناف: العالم غير موجود أو يوجد مشروع آخر نشط.");
                        return;
                    }
                    BlockData[] palette = createPalette(blueprint);
                    try {
                        DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(undo, java.nio.file.StandardOpenOption.APPEND), 64 * 1024));
                        activeJob = new BuildJob(pending, world, palette, undo, output, index);
                        pausedDescription = "";
                        startBuildTask();
                        notifyOwner(activeJob, "§aتم استئناف المشروع المحفوظ من البلوك " + index + ".");
                        if (requester != null) requester.sendMessage("§aبدأ استكمال المشروع.");
                    } catch (IOException e) {
                        if (requester != null) requester.sendMessage("§cفشل فتح سجل التراجع: " + safeMessage(e));
                    }
                });
            } catch (Exception e) {
                sendAsync(requester, "§cتعذّر استعادة المشروع: " + safeMessage(e));
            }
        });
    }

    private BlockData[] createPalette(Blueprint blueprint) {
        BlockData[] result = new BlockData[blueprint.palette.length];
        for (int i = 0; i < result.length; i++) {
            try {
                BlockData data = Bukkit.createBlockData(blueprint.palette[i]);
                Material material = data.getMaterial();
                if (!isUnsafeMaterial(material)) result[i] = data;
            } catch (IllegalArgumentException ignored) { }
        }
        return result;
    }

    private boolean isProtectedExisting(Block block) {
        if (NEVER_PLACE.contains(block.getType()) || TILE_BLOCKS_TO_SKIP.contains(block.getType())) return true;
        BlockState state = block.getState();
        return state instanceof TileState;
    }

    private void saveActiveState(BuildJob job) {
        Properties p = new Properties();
        p.setProperty("file", job.pending.fileName);
        p.setProperty("owner", job.pending.ownerId.toString());
        p.setProperty("ownerName", job.pending.ownerName);
        p.setProperty("world", job.pending.worldName);
        p.setProperty("x", Integer.toString(job.pending.x));
        p.setProperty("y", Integer.toString(job.pending.y));
        p.setProperty("z", Integer.toString(job.pending.z));
        p.setProperty("index", Integer.toString(job.index));
        p.setProperty("replace", Boolean.toString(job.pending.replaceExisting));
        p.setProperty("undo", job.undoFile.getFileName().toString());
        Path temporary = stateFile.resolveSibling(stateFile.getFileName() + ".tmp");
        try {
            try (var out = Files.newOutputStream(temporary)) {
                p.store(out, "RONAN active architect build; do not edit while server is running");
            }
            try {
                Files.move(temporary, stateFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, stateFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save architect state: " + e.getMessage());
        }
    }

    private Properties loadState() throws IOException {
        Properties p = new Properties();
        try (var in = Files.newInputStream(stateFile)) { p.load(in); }
        return p;
    }

    private void clearActiveState() {
        try { Files.deleteIfExists(stateFile); } catch (IOException e) { plugin.getLogger().warning("Could not clear active build state: " + e.getMessage()); }
        pausedDescription = "";
    }

    private void flushAndClose(BuildJob job) {
        try { job.undo.flush(); job.undo.close(); } catch (IOException ignored) { }
    }

    private long lastModified(Path path) {
        try { return Files.getLastModifiedTime(path).toMillis(); } catch (IOException e) { return 0L; }
    }

    private void notifyOwner(BuildJob job, String message) { notify(job.pending.ownerId, message); }

    private void notify(UUID playerId, String message) {
        if (closed || !plugin.isEnabled()) return;
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (closed || !plugin.isEnabled()) return;
                Player player = Bukkit.getPlayer(playerId);
                if (player != null) player.sendMessage(message);
            });
        } catch (RuntimeException ignored) { }
    }

    private void sendAsync(Player player, String message) {
        if (player == null || closed || !plugin.isEnabled()) return;
        UUID id = player.getUniqueId();
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (closed || !plugin.isEnabled()) return;
                Player online = Bukkit.getPlayer(id);
                if (online != null) online.sendMessage(message);
            });
        } catch (RuntimeException ignored) { }
    }

    private int maxBlocks() { return Math.max(1_000, plugin.getConfig().getInt("architect.max_blocks_per_build", 500_000)); }
    private int maxDimension() { return Math.max(32, Math.min(1024, plugin.getConfig().getInt("architect.max_dimension", 256))); }
    private long maxDownloadBytes() { return Math.max(1_000_000L, plugin.getConfig().getLong("architect.max_download_bytes", DEFAULT_MAX_DOWNLOAD)); }

    private URI validateRemoteUri(String value) throws Exception {
        URI uri = URI.create(value);
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(scheme) || host == null || !ALLOWED_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            throw new IOException("المصدر غير مسموح. الروابط المقبولة HTTPS من Modrinth أو GitHub أو Planet Minecraft فقط.");
        }
        if (uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)) throw new IOException("صيغة الرابط غير آمنة");
        return uri;
    }

    private byte[] download(URI uri, long maxBytes) throws Exception {
        return download(uri, maxBytes, 0);
    }

    private byte[] download(URI uri, long maxBytes, int redirectCount) throws Exception {
        if (redirectCount > 5) throw new IOException("تجاوز عدد التحويلات المسموح للرابط");
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
                .header("User-Agent", "RoyalEmpireRONAN/15.0 (Schematic Importer)")
                .GET().build();
        HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() >= 300 && response.statusCode() < 400) {
            response.body().close();
            String location = response.headers().firstValue("Location").orElseThrow(() -> new IOException("Redirect without Location"));
            URI redirected = uri.resolve(location);
            return download(validateRemoteUri(redirected.toString()), maxBytes, redirectCount + 1);
        }
        if (response.statusCode() != 200) {
            response.body().close();
            throw new IOException("HTTP " + response.statusCode());
        }
        long contentLength = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
        if (contentLength > maxBytes) {
            response.body().close();
            throw new IOException("الملف أكبر من حد التنزيل المسموح");
        }
        try (InputStream in = response.body(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) throw new IOException("تجاوز الملف حد التنزيل أثناء القراءة");
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private byte[] extractSchematic(byte[] bytes, boolean expectZip) throws IOException {
        if (!expectZip && !isZip(bytes)) return bytes;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = entry.getName().toLowerCase(Locale.ROOT);
                if (!name.endsWith(".schem")) continue;
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int count;
                while ((count = zip.read(buffer)) != -1) {
                    if (out.size() + count > maxDownloadBytes()) throw new IOException("ملف المخطط داخل ZIP أكبر من الحد المسموح");
                    out.write(buffer, 0, count);
                }
                return out.toByteArray();
            }
        }
        throw new IOException("لم أجد ملف Sponge .schem داخل الأرشيف. ملفات .litematic وملفات العوالم الكاملة غير مدعومة حالياً.");
    }

    private String saveSchematic(String suggestedName, byte[] data) throws IOException {
        if (data.length > maxDownloadBytes()) throw new IOException("حجم المخطط أكبر من الحد المسموح");
        // Parse once before storing so corrupt or unsupported data cannot enter the library.
        parseSchematic(data, maxBlocks(), maxDimension());
        String name = sanitizeName(suggestedName);
        if (name.isBlank()) name = "imported-" + System.currentTimeMillis();
        if (!name.toLowerCase(Locale.ROOT).endsWith(".schem")) name += ".schem";
        Path target = schematicsDir.resolve(name).normalize();
        if (!target.startsWith(schematicsDir)) throw new IOException("Invalid blueprint path");
        Files.write(target, data);
        return target.getFileName().toString();
    }

    private String sanitizeName(String value) {
        String clean = value == null ? "" : value.trim().replaceAll("[^A-Za-z0-9._-]", "-");
        clean = clean.replaceAll("\\.{2,}", ".");
        if (clean.length() > 64) clean = clean.substring(0, 64);
        return clean.replaceAll("^[-.]+|[-.]+$", "");
    }

    private boolean isZip(byte[] bytes) { return bytes.length >= 4 && bytes[0] == 'P' && bytes[1] == 'K'; }

    private JsonObject getJson(URI uri, String accept) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20))
                .header("Accept", accept).header("User-Agent", "RoyalEmpireRONAN/15.0")
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) throw new IOException("HTTP " + resp.statusCode());
        return JsonParser.parseString(resp.body()).getAsJsonObject();
    }

    private JsonArray getJsonArray(URI uri) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json").header("User-Agent", "RoyalEmpireRONAN/15.0")
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) throw new IOException("HTTP " + resp.statusCode());
        return JsonParser.parseString(resp.body()).getAsJsonArray();
    }

    private static String stringValue(JsonObject obj, String key, String fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        JsonElement value = obj.get(key);
        if (value.isJsonPrimitive()) return value.getAsString();
        if (value.isJsonObject()) {
            JsonObject nested = value.getAsJsonObject();
            if (nested.has("name") && nested.get("name").isJsonPrimitive()) return nested.get("name").getAsString();
            if (nested.has("id") && nested.get("id").isJsonPrimitive()) return nested.get("id").getAsString();
        }
        return fallback;
    }

    private static String licenseValue(JsonObject project) {
        JsonElement license = project.get("license");
        if (license == null || license.isJsonNull()) return "Unknown; review creator terms";
        if (license.isJsonPrimitive()) return license.getAsString();
        if (license.isJsonObject()) {
            JsonObject obj = license.getAsJsonObject();
            String id = stringValue(obj, "id", "");
            String name = stringValue(obj, "name", "");
            String url = stringValue(obj, "url", "");
            String value = !id.isBlank() ? id : name;
            if (!url.isBlank()) value += (value.isBlank() ? "" : " — ") + url;
            return value.isBlank() ? "Unknown; review creator terms" : value;
        }
        return "Unknown; review creator terms";
    }

    private static String trim(String value, int max) {
        String clean = value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
        return clean.length() <= max ? clean : clean.substring(0, max - 1) + "…";
    }

    private static String safeMessage(Exception e) {
        String m = e.getMessage();
        if (m == null || m.isBlank()) return e.getClass().getSimpleName();
        return trim(m.replaceAll("https?://\\S+", "[remote-url]"), 160);
    }

    private Blueprint parseSchematic(Path file, int maxBlocks, int maxDim) throws IOException {
        long size = Files.size(file);
        if (size <= 0 || size > maxDownloadBytes()) throw new IOException("حجم ملف المخطط غير مقبول");
        return parseSchematic(Files.readAllBytes(file), maxBlocks, maxDim);
    }

    private Blueprint parseSchematic(byte[] bytes, int maxBlocks, int maxDim) throws IOException {
        if (bytes.length == 0 || bytes.length > maxDownloadBytes()) throw new IOException("حجم مخطط غير صالح");
        InputStream raw = new ByteArrayInputStream(bytes);
        if (bytes.length >= 2 && (bytes[0] & 0xff) == 0x1f && (bytes[1] & 0xff) == 0x8b) raw = new GZIPInputStream(raw);
        Object root;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new LimitedInputStream(raw, 64L * 1024L * 1024L)))) {
            int rootType = in.readUnsignedByte();
            if (rootType != 10) throw new IOException("Sponge schematic root must be an NBT compound");
            in.readUTF(); // root tag name
            root = readNbtPayload(in, 10, 0, new NbtBudget());
        }
        if (!(root instanceof Map<?, ?> rootMap)) throw new IOException("NBT root is not a compound");
        Map<?, ?> schematic = rootMap;
        Object nested = rootMap.get("Schematic");
        if (nested instanceof Map<?, ?> nestedMap) schematic = nestedMap;

        int version = number(schematic.get("Version"));
        if (version != 2 && version != 3) {
            throw new IOException("إصدار Sponge Schematic غير مدعوم: " + version + " (المسموح v2/v3)");
        }
        int width = unsignedShort(schematic.get("Width"));
        int height = unsignedShort(schematic.get("Height"));
        int length = unsignedShort(schematic.get("Length"));
        if (width < 1 || height < 1 || length < 1 || width > maxDim || height > maxDim || length > maxDim) {
            throw new IOException("أبعاد المخطط خارج الحدود المسموحة: " + width + "×" + height + "×" + length);
        }
        long totalLong = (long) width * height * length;
        if (totalLong > maxBlocks || totalLong > Integer.MAX_VALUE) throw new IOException("عدد خلايا المخطط يتجاوز الحد: " + totalLong);

        // Sponge v2 stores Palette + BlockData on the Schematic compound.
        // Sponge v3 moved both into Schematic.Blocks and renamed BlockData to Data.
        Map<?, ?> blockContainer = schematic;
        if (version == 3) {
            Object blocksObject = schematic.get("Blocks");
            if (!(blocksObject instanceof Map<?, ?> blocksMap)) {
                throw new IOException("Sponge v3 schematic is missing the Blocks compound");
            }
            blockContainer = blocksMap;
        }
        Object paletteObject = blockContainer.get("Palette");
        Object blockDataObject = version == 3 ? blockContainer.get("Data") : schematic.get("BlockData");
        if (!(paletteObject instanceof Map<?, ?> paletteMap) || !(blockDataObject instanceof byte[] blockBytes)) {
            throw new IOException("مخطط Sponge v" + version + " لا يحتوي Palette وبيانات البلوكات المطلوبة");
        }
        Map<Integer, String> sortedPalette = new HashMap<>();
        for (Map.Entry<?, ?> entry : paletteMap.entrySet()) {
            if (!(entry.getKey() instanceof String state)) continue;
            int index = number(entry.getValue());
            if (index < 0 || index > 65_535 || sortedPalette.containsKey(index)) throw new IOException("Palette index out of range or duplicated");
            sortedPalette.put(index, state);
        }
        if (sortedPalette.isEmpty() || sortedPalette.size() > 65_536) throw new IOException("Schematic palette invalid");
        String[] palette = new String[sortedPalette.keySet().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1];
        for (Map.Entry<Integer, String> entry : sortedPalette.entrySet()) palette[entry.getKey()] = normalizeBlockState(entry.getValue());
        for (String state : palette) if (state == null) throw new IOException("Palette contains a missing index");

        int[] blocks = new int[(int) totalLong];
        int cursor = 0;
        for (int i = 0; i < blocks.length; i++) {
            int value = 0;
            int shift = 0;
            boolean complete = false;
            while (cursor < blockBytes.length && shift < 35) {
                int b = blockBytes[cursor++] & 0xff;
                value |= (b & 0x7f) << shift;
                if ((b & 0x80) == 0) { complete = true; break; }
                shift += 7;
            }
            if (!complete) throw new IOException("BlockData VarInt stream is truncated or invalid");
            if (value < 0 || value >= palette.length) throw new IOException("BlockData references an unknown palette index");
            blocks[i] = value;
        }
        if (cursor != blockBytes.length) throw new IOException("Block data contains trailing bytes or more entries than the declared volume");
        return new Blueprint(width, height, length, palette, blocks);
    }

    private String normalizeBlockState(String state) throws IOException {
        String clean = state.trim();
        if (clean.isEmpty() || clean.length() > 256) throw new IOException("Invalid block state");
        if (!clean.contains(":")) clean = "minecraft:" + clean;
        if (!clean.matches("[a-z0-9_.-]+:[a-z0-9_./-]+(?:\\[[a-z0-9_=,.-]+])?")) throw new IOException("Block state contains unsupported characters");
        return clean;
    }

    private int number(Object value) throws IOException {
        if (value instanceof Number n) return n.intValue();
        throw new IOException("Expected numeric NBT field");
    }

    private Object readNbtPayload(DataInputStream in, int type, int depth, NbtBudget budget) throws IOException {
        if (depth > 64) throw new IOException("NBT nesting is too deep");
        budget.visit();
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> {
                int len = safeLength(in.readInt(), 8_000_000);
                budget.consume(len);
                byte[] a = new byte[len]; in.readFully(a); yield a;
            }
            case 8 -> {
                String value = in.readUTF();
                if (value.length() > 8192) throw new IOException("NBT string exceeds the safe size limit");
                budget.consume(value.length() * 2L);
                yield value;
            }
            case 9 -> {
                int childType = in.readUnsignedByte();
                int len = safeLength(in.readInt(), 1_000_000);
                if (len > 0 && (childType < 1 || childType > 12)) throw new IOException("Invalid NBT list child type");
                budget.visit(len);
                List<Object> list = new ArrayList<>(Math.min(len, 100_000));
                for (int i = 0; i < len; i++) list.add(readNbtPayload(in, childType, depth + 1, budget));
                yield list;
            }
            case 10 -> {
                Map<String, Object> map = new HashMap<>();
                int count = 0;
                while (true) {
                    int child = in.readUnsignedByte();
                    if (child == 0) break;
                    if (++count > 100_000) throw new IOException("NBT compound has too many tags");
                    if (child < 1 || child > 12) throw new IOException("Invalid NBT compound tag type");
                    String name = in.readUTF();
                    if (name.length() > 8192) throw new IOException("NBT tag name exceeds the safe size limit");
                    budget.consume(name.length() * 2L);
                    map.put(name, readNbtPayload(in, child, depth + 1, budget));
                }
                yield map;
            }
            case 11 -> {
                int len = safeLength(in.readInt(), 1_000_000);
                budget.consume((long) len * Integer.BYTES);
                int[] a = new int[len]; for (int i = 0; i < len; i++) a[i] = in.readInt(); yield a;
            }
            case 12 -> {
                int len = safeLength(in.readInt(), 1_000_000);
                budget.consume((long) len * Long.BYTES);
                long[] a = new long[len]; for (int i = 0; i < len; i++) a[i] = in.readLong(); yield a;
            }
            default -> throw new IOException("Unsupported NBT tag type: " + type);
        };
    }

    private int unsignedShort(Object value) throws IOException {
        if (value instanceof Short s) return s & 0xFFFF;
        if (value instanceof Number n) return n.intValue() & 0xFFFF;
        throw new IOException("Expected unsigned NBT short dimension");
    }

    private static final class NbtBudget {
        private static final long MAX_NODES = 250_000L;
        private static final long MAX_ALLOCATED_BYTES = 64L * 1024L * 1024L;
        private long nodes;
        private long allocated;
        private void visit() throws IOException { visit(1); }
        private void visit(long count) throws IOException {
            nodes += count;
            if (nodes > MAX_NODES) throw new IOException("NBT contains too many objects or list entries");
        }
        private void consume(long amount) throws IOException {
            allocated += amount;
            if (allocated > MAX_ALLOCATED_BYTES) throw new IOException("NBT allocation budget exceeded");
        }
    }

    private int safeLength(int len, int max) throws IOException {
        if (len < 0 || len > max) throw new IOException("NBT array/list length out of bounds");
        return len;
    }

    private record Blueprint(int width, int height, int length, String[] palette, int[] blocks) { }

    private record PendingBuild(String fileName, Blueprint blueprint, UUID ownerId, String ownerName,
                                String worldName, int x, int y, int z, boolean replaceExisting) { }

    private static final class BuildJob {
        private final PendingBuild pending;
        private final Blueprint blueprint;
        private final World world;
        private final BlockData[] palette;
        private final Path undoFile;
        private final DataOutputStream undo;
        private int index;
        private boolean warnedSlow;
        private boolean chunkRequestPending;
        private int ticketedChunkX = Integer.MIN_VALUE;
        private int ticketedChunkZ = Integer.MIN_VALUE;

        private BuildJob(PendingBuild pending, World world, BlockData[] palette, Path undoFile,
                         DataOutputStream undo, int index) {
            this.pending = pending;
            this.blueprint = pending.blueprint;
            this.world = world;
            this.palette = palette;
            this.undoFile = undoFile;
            this.undo = undo;
            this.index = index;
        }
    }

    private static final class LimitedInputStream extends java.io.FilterInputStream {
        private final long limit;
        private long consumed;
        private LimitedInputStream(InputStream input, long limit) { super(input); this.limit = limit; }
        @Override public int read() throws IOException {
            int value = super.read();
            if (value >= 0 && ++consumed > limit) throw new IOException("Schematic expands beyond the uncompressed size limit");
            return value;
        }
        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            int value = super.read(buffer, offset, length);
            if (value > 0) {
                consumed += value;
                if (consumed > limit) throw new IOException("Schematic expands beyond the uncompressed size limit");
            }
            return value;
        }
    }
}

================================================================================
FILE: plugin-source/src/main/java/com/royalempire/ronan/RoyalEmpirePlugin.java
LINES: 2037 | BYTES: 119608
================================================================================

package com.royalempire.ronan;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;
import com.google.gson.*;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.royalempire.ronan.architect.ArchitectEngine;
import java.lang.reflect.Method;

public final class RoyalEmpirePlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    public record BlockAudit(long timeSec, String player, String action, Material mat, int x, int y, int z, String world) {}
    public record SecurityEvent(long timeSec, String player, String category, String detail, int x, int y, int z) {}
    public record BlockChange(int x, int y, int z, Material mat) {}
    public record BlockSnapshot(int x, int y, int z, String worldName, String blockData) {}
    public record SavedItem(ItemStack stack) { public SavedItem { stack = stack.clone(); } }
    public record EscrowEntry(List<SavedItem> items, long untilSec) {}
    public record Sentence(String type, long untilSec, String reason, Location returnLoc) {}
    public record FrozenState(Location loc, long untilSec) {}
    public record InvestigationCase(
            String id, String targetName, long createdAtSec,
            int breaks, int places, int valBreaks, int containerTouches,
            int combatEvents, int securityFlags, int riskScore, String verdict, List<String> samples
    ) {}

    public static class BuilderSession {
        public Location pos1 = null;
        public Location pos2 = null;
        public List<BlockChange> clipboard = null;
        public final Deque<List<BlockSnapshot>> undoStack = new ArrayDeque<>();
        public volatile boolean cancelBuild = false;
    }

    private static final Set<Material> BANNED_ITEMS = Set.of(
            Material.TNT, Material.TNT_MINECART, Material.LAVA_BUCKET,
            Material.END_CRYSTAL, Material.RESPAWN_ANCHOR, Material.COMMAND_BLOCK,
            Material.REPEATING_COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.BARRIER, Material.BEDROCK
    );

    private static final Set<Material> PROTECTED_BLOCKS = Set.of(
            Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST,
            Material.BARREL, Material.SHULKER_BOX, Material.COMMAND_BLOCK,
            Material.REPEATING_COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK,
            Material.BEACON, Material.BEDROCK, Material.END_PORTAL_FRAME,
            Material.NETHER_PORTAL, Material.END_PORTAL
    );

    private Object ronanNpc;
    private Object ronanNavigator;
    private Entity ronanEntity;
    private long lastNpcRetargetTick = 0L;
    private long lastNpcAttackTick = 0L;
    private Location patrolTarget;
    private final Map<String, Long> wantedPlayers = new ConcurrentHashMap<>();
    private final Map<String, Integer> wantedBounties = new ConcurrentHashMap<>();
    private final Map<String, Integer> hunterCaptures = new ConcurrentHashMap<>();
    private final Map<UUID, Long> hunterCaptureCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> displayedRankIds = new ConcurrentHashMap<>();
    private File persistentDataFile;
    private YamlConfiguration persistentData;
    private long tickCounter = 0;
    private String lastBrainReport = "لم يُجرَ تحليل عقل مدبر بعد. اضغط على أيقونة العقل المدبر في البوصلة أو اكتب /ronan brain";

    private final Deque<BlockAudit> blockAuditLog = new ArrayDeque<>();
    private final Deque<SecurityEvent> securityEvents = new ArrayDeque<>();
    private final List<InvestigationCase> investigationCases = new ArrayList<>();

    private final Map<String, List<Long>> recentActionTicks = new ConcurrentHashMap<>();
    private final Map<String, Integer> playerStrikes = new ConcurrentHashMap<>();
    private final Map<String, FrozenState> frozenPlayers = new ConcurrentHashMap<>();
    private final Map<String, Long> breakLockedPlayers = new ConcurrentHashMap<>();
    private final Map<String, EscrowEntry> playerEscrowVault = new ConcurrentHashMap<>();
    private final Map<String, Sentence> activeSentences = new ConcurrentHashMap<>();
    private final Map<String, BuilderSession> builderSessions = new ConcurrentHashMap<>();

    private final Map<String, Long> lastMenuOpenTick = new ConcurrentHashMap<>();
    private final Map<String, Long> lastDamageOrPearlTick = new ConcurrentHashMap<>();
    private final Map<String, Integer> highSpeedStreak = new ConcurrentHashMap<>();
    private final Map<String, Long> lastSneakTick = new ConcurrentHashMap<>();
    private final Map<String, String> pendingChatInput = new ConcurrentHashMap<>();
    private final Map<String, String> selectedTargetAdmin = new ConcurrentHashMap<>();

    private ArchitectEngine architectEngine;
    private boolean proceduralBuildRunning;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadPersistentData();
        architectEngine = new ArchitectEngine(this);
        architectEngine.enable();
        getServer().getPluginManager().registerEvents(this, this);
        PluginCommand cmd = getCommand("ronan");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }

        ensureXpObjective();
        startMainEngineLoop();
        Bukkit.getScheduler().runTaskLater(this, this::createRonanNpc, 40L);

        for (Player p : Bukkit.getOnlinePlayers()) {
            initializePlayerSafe(p, true);
        }
        getLogger().info("Royal Empire RONAN v17.0 (20 Ranks • Open World • Justice & Guardian AI) enabled!");
    }

    @Override
    public void onDisable() {
        if (architectEngine != null) architectEngine.shutdown();
        savePersistentData();
        if (ronanNpc != null) invokeIfPresent(ronanNpc, "destroy", new Class<?>[]{});
    }

    private long nowSec() {
        return System.currentTimeMillis() / 1000L;
    }

    private boolean isBedrockPlayer(Player p) {
        // Floodgate's own API is authoritative; UUID/name heuristics are not.
        if (getServer().getPluginManager().getPlugin("floodgate") == null) return false;
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Method method = apiClass.getMethod("isFloodgatePlayer", java.util.UUID.class);
            return Boolean.TRUE.equals(method.invoke(api, p.getUniqueId()));
        } catch (ReflectiveOperationException | LinkageError ex) {
            getLogger().warning("Floodgate is present but its API could not be queried; platform label falls back to Java for " + p.getName());
            return false;
        }
    }

    private boolean isAdmin(Player p) {
        // Scoreboard tags are display metadata, never an authorization source.
        String emperorUuid = getConfig().getString("emperor.uuid", "").trim();
        boolean emperor = !emperorUuid.isEmpty() && emperorUuid.equalsIgnoreCase(p.getUniqueId().toString());
        return emperor || p.isOp() || p.hasPermission("ronan.admin");
    }

    private String maskKey(String envName) {
        String value = System.getenv(envName);
        return value == null || value.isBlank() ? "غير مضبوط" : "مضبوط عبر متغير بيئة (مخفي)";
    }

    private String getActiveKeyLabel() {
        int idx = getConfig().getInt("ai.active_key_index", 1) == 2 ? 2 : 1;
        return idx == 1 ? "المفتاح الأول (Primary)" : "المفتاح الثاني (Secondary)";
    }

    private String getActiveApiKey() {
        int idx = getConfig().getInt("ai.active_key_index", 1) == 2 ? 2 : 1;
        String env = idx == 1 ? "RONAN_OPENAI_PRIMARY_KEY" : "RONAN_OPENAI_SECONDARY_KEY";
        String key = System.getenv(env);
        return key == null ? "" : key.trim();
    }

    private boolean isApiKeyConfigured(int index) {
        String env = index == 1 ? "RONAN_OPENAI_PRIMARY_KEY" : "RONAN_OPENAI_SECONDARY_KEY";
        String key = System.getenv(env);
        return key != null && !key.isBlank();
    }

    private String getZoneLabel(Location loc) { return "العالم المفتوح"; }

    private BuilderSession getSession(Player p) {
        return builderSessions.computeIfAbsent(p.getName(), k -> new BuilderSession());
    }

    private void ensureXpObjective() {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        if (sb.getObjective("royal_xp") == null) {
            sb.registerNewObjective("royal_xp", Criteria.DUMMY, "§bخبرة الإمبراطورية");
        }
    }

    private int getXp(Player p) {
        ensureXpObjective();
        Objective obj = Bukkit.getScoreboardManager().getMainScoreboard().getObjective("royal_xp");
        if (obj == null) return 0;
        return obj.getScore(p.getName()).getScore();
    }

    private void awardXp(Player p, int amount) {
        if (!getConfig().getBoolean("ronan.xp_enabled", true)) return;
        ensureXpObjective();
        Objective obj = Bukkit.getScoreboardManager().getMainScoreboard().getObjective("royal_xp");
        if (obj != null) {
            Score sc = obj.getScore(p.getName());
            sc.setScore(sc.getScore() + amount);
        }
        updatePlayerDisplayName(p);
    }

    private record RankDefinition(int number, String title, String color, int xpRequired, String permission) {}

    private static String hexRankColor(String rgb) {
        StringBuilder out = new StringBuilder("§x");
        for (char ch : rgb.toCharArray()) out.append('§').append(ch);
        return out.toString();
    }

    // Exactly 20 ranks, each with its own hex color. Special ranks are permission/UUID gated.
    private static final List<RankDefinition> RANKS = List.of(
            new RankDefinition(1, "مبتدئ", hexRankColor("9E9E9E"), 0, ""),
            new RankDefinition(2, "متدرّب", hexRankColor("D6D6D6"), 25, ""),
            new RankDefinition(3, "هاوٍ", hexRankColor("55FF55"), 60, ""),
            new RankDefinition(4, "عامل", hexRankColor("00AA00"), 100, ""),
            new RankDefinition(5, "بنّاء", hexRankColor("55FFFF"), 160, ""),
            new RankDefinition(6, "مستكشف", hexRankColor("00AAAA"), 230, ""),
            new RankDefinition(7, "مقاتل", hexRankColor("FFFF55"), 320, ""),
            new RankDefinition(8, "حارس", hexRankColor("FFAA00"), 430, ""),
            new RankDefinition(9, "صائد المجرمين", hexRankColor("FF3333"), 0, "ronan.hunter"),
            new RankDefinition(10, "محترف", hexRankColor("FF55FF"), 600, ""),
            new RankDefinition(11, "خبير", hexRankColor("AA00AA"), 800, ""),
            new RankDefinition(12, "نخبة", hexRankColor("5555FF"), 1050, ""),
            new RankDefinition(13, "بطل", hexRankColor("3344AA"), 1350, ""),
            new RankDefinition(14, "فارس", hexRankColor("AA0000"), 1700, ""),
            new RankDefinition(15, "أسطورة", hexRankColor("555555"), 2100, ""),
            new RankDefinition(16, "قائد", hexRankColor("00CC88"), 2600, ""),
            new RankDefinition(17, "مشرف", hexRankColor("3399FF"), 3200, ""),
            new RankDefinition(18, "مدير", hexRankColor("FF6699"), 4000, ""),
            new RankDefinition(19, "أدمن", hexRankColor("FF0000"), 0, "ronan.admin"),
            new RankDefinition(20, "الإمبراطور", hexRankColor("FFD700"), 0, "UUID-only")
    );

    private RankDefinition getPlayerRank(Player p) {
        String emperorUuid = getConfig().getString("emperor.uuid", "").trim();
        if (!emperorUuid.isEmpty() && emperorUuid.equalsIgnoreCase(p.getUniqueId().toString())) return RANKS.get(19);
        if (p.hasPermission("ronan.admin") || p.isOp()) return RANKS.get(18);
        if (p.hasPermission("ronan.hunter")) return RANKS.get(8);
        int xp = getXp(p);
        RankDefinition rank = RANKS.get(0);
        for (RankDefinition candidate : RANKS) {
            if (candidate.number() == 9 || candidate.number() >= 19) continue;
            if (xp >= candidate.xpRequired()) rank = candidate;
        }
        return rank;
    }

    private String getPlayerRankTitle(Player p) {
        RankDefinition rank = getPlayerRank(p);
        return rank.color() + (rank.number() >= 16 ? "§l" : "") + "[" + rank.title() + "]";
    }

    private void updatePlayerDisplayName(Player p) {
        RankDefinition rank = getPlayerRank(p);
        Integer previousRank = displayedRankIds.put(p.getUniqueId(), rank.number());
        boolean rankChanged = previousRank == null || previousRank != rank.number();
        String platform = isBedrockPlayer(p) ? "§7[BE]" : "§7[JE]";
        String title = rank.color() + (rank.number() >= 16 ? "§l" : "") + "[" + rank.title() + "]";
        p.setDisplayName(title + " " + platform + " §f" + p.getName());
        p.setPlayerListName(title + " §f" + p.getName());
        // Main-scoreboard team prefix renders the rank above the player's head.
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        String teamName = "rnr_" + p.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = board.getTeam(teamName);
        if (!rankChanged && team != null && team.hasEntry(p.getName())
                && team.getPrefix().equals(title + " ") && team.getSuffix().equals(" " + platform)) return;
        if (team == null) team = board.registerNewTeam(teamName);
        for (Team old : board.getTeams()) {
            if (!old.getName().equals(teamName) && old.hasEntry(p.getName())) old.removeEntry(p.getName());
        }
        team.setPrefix(title + " ");
        team.setSuffix(" " + platform);
        team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        if (!team.hasEntry(p.getName())) team.addEntry(p.getName());
    }

    private void ensurePlayerCompass(Player p) {
        PlayerInventory inv = p.getInventory();
        if (!inv.contains(Material.COMPASS)) {
            ItemStack compass = new ItemStack(Material.COMPASS);
            ItemMeta meta = compass.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§6§lبوصلة RONAN §7(RONAN)");
                meta.setLore(List.of("§eاضغط كليك يمين لفتح القائمة", "§bيعمل للاعبي الجافا والبيدروك معاً"));
                compass.setItemMeta(meta);
            }
            inv.addItem(compass);
        }
        if (isAdmin(p) && !inv.contains(Material.WOODEN_AXE)) {
            ItemStack axe = new ItemStack(Material.WOODEN_AXE);
            ItemMeta meta = axe.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§d§lفأس التحديد 3D §7(Pos1 / Pos2)");
                axe.setItemMeta(meta);
            }
            inv.addItem(axe);
        }
    }

    private void initializePlayerSafe(Player p, boolean announce) {
        updatePlayerDisplayName(p);
        ensurePlayerCompass(p);
        if (announce) {
            if (isAdmin(p)) {
                p.sendMessage("§6§l[Royal Empire RONAN v17] §aتم تفعيل الإدارة والمراقبة في العالم المفتوح. أمسك §bالبوصلة §aأو انحنِ مرتين لفتح لوحة القيادة.");
            } else {
                p.sendMessage("§6§l[مرحباً بك] §eافتح §bالبوصلة §eلمعرفة رتبتك وحالة الحارس وأنظمة العالم المفتوح!");
            }
        }
    }

    private String encodeDataKey(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String decodeDataKey(String value) {
        try { return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8); }
        catch (IllegalArgumentException ex) { return value; }
    }

    private void loadPersistentData() {
        persistentDataFile = new File(getDataFolder(), "ronan-data.yml");
        if (!persistentDataFile.exists()) {
            try { getDataFolder().mkdirs(); persistentDataFile.createNewFile(); }
            catch (IOException ex) { getLogger().warning("Could not create ronan-data.yml: " + ex.getMessage()); }
        }
        persistentData = YamlConfiguration.loadConfiguration(persistentDataFile);
        if (persistentData.getConfigurationSection("strikes") != null) {
            for (String key : persistentData.getConfigurationSection("strikes").getKeys(false)) playerStrikes.put(decodeDataKey(key), persistentData.getInt("strikes." + key));
        }
        if (persistentData.getConfigurationSection("wanted") != null) {
            for (String encoded : persistentData.getConfigurationSection("wanted").getKeys(false)) {
                String key = decodeDataKey(encoded).toLowerCase(Locale.ROOT);
                long until = persistentData.getLong("wanted." + encoded + ".until");
                if (until > nowSec()) {
                    wantedPlayers.put(key, until);
                    wantedBounties.put(key, persistentData.getInt("wanted." + encoded + ".bounty", 1));
                }
            }
        }
        if (persistentData.getConfigurationSection("hunter_captures") != null) {
            for (String key : persistentData.getConfigurationSection("hunter_captures").getKeys(false)) hunterCaptures.put(key, persistentData.getInt("hunter_captures." + key));
        }
        if (persistentData.getConfigurationSection("sentences") != null) {
            for (String encoded : persistentData.getConfigurationSection("sentences").getKeys(false)) {
                String name = decodeDataKey(encoded);
                String path = "sentences." + encoded + ".";
                long until = persistentData.getLong(path + "until");
                String type = persistentData.getString(path + "type", "JAIL");
                String reason = persistentData.getString(path + "reason", "مخالفة");
                String worldName = persistentData.getString(path + "world", "");
                World world = Bukkit.getWorld(worldName);
                Location returnLoc = world == null ? null : new Location(world,
                        persistentData.getDouble(path + "x"), persistentData.getDouble(path + "y"), persistentData.getDouble(path + "z"));
                if (until > nowSec()) activeSentences.put(name, new Sentence(type, until, reason, returnLoc));
            }
        }
        if (persistentData.getConfigurationSection("escrow") != null) {
            for (String encoded : persistentData.getConfigurationSection("escrow").getKeys(false)) {
                String name = decodeDataKey(encoded);
                String path = "escrow." + encoded + ".";
                long until = persistentData.getLong(path + "until");
                // Escrow never expires while offline; restore it on return instead of discarding items.
                List<SavedItem> items = new ArrayList<>();
                for (Map<?, ?> raw : persistentData.getMapList(path + "items")) {
                    try {
                        Map<String, Object> serialized = new HashMap<>();
                        raw.forEach((k, v) -> serialized.put(String.valueOf(k), v));
                        items.add(new SavedItem(ItemStack.deserialize(serialized)));
                    } catch (RuntimeException ex) {
                        getLogger().warning("Skipped one invalid escrow item for " + name + ": " + ex.getMessage());
                    }
                }
                if (!items.isEmpty()) playerEscrowVault.put(name, new EscrowEntry(items, until));
            }
        }
    }

    private void savePersistentData() {
        if (persistentDataFile == null) return;
        if (persistentData == null) persistentData = new YamlConfiguration();
        persistentData.set("strikes", null);
        for (Map.Entry<String, Integer> entry : playerStrikes.entrySet()) persistentData.set("strikes." + encodeDataKey(entry.getKey()), entry.getValue());
        persistentData.set("wanted", null);
        for (Map.Entry<String, Long> entry : wantedPlayers.entrySet()) {
            String key = entry.getKey();
            String encoded = encodeDataKey(key);
            persistentData.set("wanted." + encoded + ".until", entry.getValue());
            persistentData.set("wanted." + encoded + ".bounty", wantedBounties.getOrDefault(key, 1));
        }
        persistentData.set("hunter_captures", null);
        for (Map.Entry<String, Integer> entry : hunterCaptures.entrySet()) persistentData.set("hunter_captures." + entry.getKey(), entry.getValue());
        persistentData.set("sentences", null);
        for (Map.Entry<String, Sentence> entry : activeSentences.entrySet()) {
            String encoded = encodeDataKey(entry.getKey());
            Sentence sentence = entry.getValue();
            String path = "sentences." + encoded + ".";
            persistentData.set(path + "type", sentence.type());
            persistentData.set(path + "until", sentence.untilSec());
            persistentData.set(path + "reason", sentence.reason());
            Location loc = sentence.returnLoc();
            if (loc != null && loc.getWorld() != null) {
                persistentData.set(path + "world", loc.getWorld().getName());
                persistentData.set(path + "x", loc.getX());
                persistentData.set(path + "y", loc.getY());
                persistentData.set(path + "z", loc.getZ());
            }
        }
        persistentData.set("escrow", null);
        for (Map.Entry<String, EscrowEntry> entry : playerEscrowVault.entrySet()) {
            String encoded = encodeDataKey(entry.getKey());
            persistentData.set("escrow." + encoded + ".until", entry.getValue().untilSec());
            List<Map<String, Object>> serialized = entry.getValue().items().stream()
                    .map(saved -> saved.stack().serialize()).toList();
            persistentData.set("escrow." + encoded + ".items", serialized);
        }
        try { persistentData.save(persistentDataFile); }
        catch (IOException ex) { getLogger().severe("Could not save ronan-data.yml: " + ex.getMessage()); }
    }

    private void cleanupExpiredWanted() {
        long now = nowSec();
        boolean changed = false;
        for (Map.Entry<String, Long> entry : new ArrayList<>(wantedPlayers.entrySet())) {
            if (entry.getValue() <= now) {
                wantedPlayers.remove(entry.getKey());
                wantedBounties.remove(entry.getKey());
                changed = true;
            }
        }
        if (changed) savePersistentData();
    }

    private boolean isWanted(String playerName) {
        Long until = wantedPlayers.get(playerName.toLowerCase(Locale.ROOT));
        if (until == null) return false;
        if (until <= nowSec()) { wantedPlayers.remove(playerName.toLowerCase(Locale.ROOT)); wantedBounties.remove(playerName.toLowerCase(Locale.ROOT)); savePersistentData(); return false; }
        return true;
    }

    private void markWanted(Player target, String reason) {
        String key = target.getName().toLowerCase(Locale.ROOT);
        wantedPlayers.put(key, nowSec() + getConfig().getLong("justice.wanted_duration_seconds", 1800));
        wantedBounties.merge(key, 1, Integer::sum);
        savePersistentData();
        target.sendMessage("§4§l[RONAN • مطلوب] §cتم إدراجك في قائمة المطلوبين بسبب: §f" + reason);
        alertAdmins("§4§l[مطاردة RONAN] §e" + target.getName() + " §cأصبح مطلوباً. قيمة المطاردة: " + wantedBounties.get(key));
    }

    private void captureWantedPlayer(Player hunter, Player target) {
        if (!hunter.hasPermission("ronan.hunter") && !isAdmin(hunter)) { hunter.sendMessage("§cرتبة صائد المجرمين مطلوبة لهذا الإجراء."); return; }
        if (!isWanted(target.getName())) { hunter.sendMessage("§eهذا اللاعب ليس مطلوباً حالياً."); return; }
        if (hunter.getUniqueId().equals(target.getUniqueId())) { hunter.sendMessage("§cلا يمكنك القبض على نفسك."); return; }
        if (isAdmin(target)) { hunter.sendMessage("§cلا يمكن القبض على حساب إداري محمي عبر نظام المكافآت."); return; }
        long nowTick = Bukkit.getCurrentTick();
        long cooldownUntil = hunterCaptureCooldowns.getOrDefault(hunter.getUniqueId(), 0L);
        if (nowTick < cooldownUntil) {
            hunter.sendMessage("§eانتظر " + Math.max(1, (cooldownUntil - nowTick + 19) / 20) + " ثانية قبل محاولة قبض أخرى."); return;
        }
        double captureDistance = Math.max(2.0, getConfig().getDouble("justice.capture_distance_blocks", 6.0));
        if (!hunter.getWorld().equals(target.getWorld()) || hunter.getLocation().distanceSquared(target.getLocation()) > captureDistance * captureDistance) {
            hunter.sendMessage("§cاقترب من المطلوب إلى مسافة " + captureDistance + " بلوكات لإتمام القبض."); return;
        }
        if (getConfig().getBoolean("justice.require_line_of_sight", true) && !hunter.hasLineOfSight(target)) {
            hunter.sendMessage("§cيجب أن تكون لديك رؤية مباشرة للمطلوب لإتمام القبض."); return;
        }
        String key = target.getName().toLowerCase(Locale.ROOT);
        int bounty = wantedBounties.getOrDefault(key, 1);
        wantedPlayers.remove(key);
        wantedBounties.remove(key);
        hunterCaptureCooldowns.put(hunter.getUniqueId(), nowTick + getConfig().getLong("justice.capture_cooldown_seconds", 10) * 20L);
        hunterCaptures.merge(hunter.getUniqueId().toString(), 1, Integer::sum);
        int jailMinutes = Math.max(1, getConfig().getInt("justice.capture_jail_minutes", 3));
        sentencePlayer(target, "JAIL", jailMinutes, "تم القبض بواسطة صائد المجرمين " + hunter.getName());
        savePersistentData();
        awardXp(hunter, getConfig().getInt("justice.hunter_xp_base", 100) + bounty * 25);
        giveRandomHunterReward(hunter);
        target.sendMessage("§aتم القبض عليك بواسطة صائد المجرمين " + hunter.getName() + "، وتم نقلك إلى السجن لمدة " + jailMinutes + " دقائق.");
        hunter.sendMessage("§6§l[مكافأة صائد المجرمين] §aنجحت المطاردة وحصلت على جائزة عشوائية نادرة!");
        alertAdmins("§6[العدالة] §e" + hunter.getName() + " §aقبض على المطلوب §c" + target.getName());
    }

    private void giveRandomHunterReward(Player hunter) {
        List<ItemStack> rewards = new ArrayList<>();
        rewards.add(new ItemStack(Material.DIAMOND_BLOCK, 3 + java.util.concurrent.ThreadLocalRandom.current().nextInt(3)));
        rewards.add(new ItemStack(Material.NETHERITE_INGOT, 1 + java.util.concurrent.ThreadLocalRandom.current().nextInt(2)));
        rewards.add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1 + java.util.concurrent.ThreadLocalRandom.current().nextInt(2)));
        rewards.add(new ItemStack(Material.TOTEM_OF_UNDYING, 1));
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        addEnchantmentByKey(sword, "sharpness", 5); addEnchantmentByKey(sword, "unbreaking", 3); addEnchantmentByKey(sword, "looting", 3); rewards.add(sword);
        ItemStack mace = new ItemStack(Material.MACE);
        addEnchantmentByKey(mace, "density", 5); addEnchantmentByKey(mace, "unbreaking", 3); rewards.add(mace);
        ItemStack trident = new ItemStack(Material.TRIDENT);
        addEnchantmentByKey(trident, "loyalty", 3); addEnchantmentByKey(trident, "impaling", 5); rewards.add(trident);
        ItemStack armor = new ItemStack(Material.NETHERITE_CHESTPLATE);
        addEnchantmentByKey(armor, "protection", 4); addEnchantmentByKey(armor, "unbreaking", 3); rewards.add(armor);
        ItemStack prize = rewards.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(rewards.size()));
        Map<Integer, ItemStack> overflow = hunter.getInventory().addItem(prize);
        overflow.values().forEach(item -> hunter.getWorld().dropItemNaturally(hunter.getLocation(), item));
    }

    private void addEnchantmentByKey(ItemStack item, String key, int level) {
        Enchantment enchantment = Enchantment.getByKey(NamespacedKey.minecraft(key));
        if (enchantment != null) item.addUnsafeEnchantment(enchantment, level);
    }

    // Citizens is optional at compile time; when installed, RONAN is a Player-type NPC
    // and Citizens' navigator moves it through paths instead of teleport-stepping.
    private void createRonanNpc() {
        if (Bukkit.getPluginManager().getPlugin("Citizens") == null || Bukkit.getWorlds().isEmpty()) {
            getLogger().warning("Citizens is not installed. Install a Citizens build compatible with this Paper version for the player-style RONAN NPC.");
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
                    ItemStack npcSword = new ItemStack(Material.NETHERITE_SWORD);
                    addEnchantmentByKey(npcSword, "sharpness", 5);
                    addEnchantmentByKey(npcSword, "unbreaking", 3);
                    npcPlayer.getInventory().setItemInMainHand(npcSword);
                    npcPlayer.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));
                    ItemStack boots = new ItemStack(Material.NETHERITE_BOOTS);
                    ItemStack legs = new ItemStack(Material.NETHERITE_LEGGINGS);
                    ItemStack chest = new ItemStack(Material.NETHERITE_CHESTPLATE);
                    ItemStack helmet = new ItemStack(Material.NETHERITE_HELMET);
                    for (ItemStack armor : List.of(boots, legs, chest, helmet)) {
                        addEnchantmentByKey(armor, "protection", 4);
                        addEnchantmentByKey(armor, "unbreaking", 3);
                    }
                    npcPlayer.getInventory().setArmorContents(new ItemStack[]{boots, legs, chest, helmet});
                }
            }
            getLogger().info("RONAN Player-NPC created through Citizens navigation.");
        } catch (ReflectiveOperationException | LinkageError ex) {
            getLogger().severe("Could not create Citizens Player-NPC: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private void invokeIfPresent(Object receiver, String name, Class<?>[] types, Object... args) {
        try {
            Class<?> apiType = Class.forName("net.citizensnpcs.api.npc.NPC");
            apiType.getMethod(name, types).invoke(receiver, args);
        } catch (ReflectiveOperationException ignored) { }
    }

    private void navigateRonanTo(Entity target) {
        if (ronanNavigator == null || target == null) return;
        try {
            Class<?> navigatorType = Class.forName("net.citizensnpcs.api.ai.Navigator");
            for (Method method : navigatorType.getMethods()) {
                if (!method.getName().equals("setTarget") || method.getParameterCount() != 1) continue;
                if (method.getParameterTypes()[0].isInstance(target)) { method.invoke(ronanNavigator, target); return; }
            }
        } catch (ReflectiveOperationException ex) { getLogger().fine("RONAN navigation retarget failed: " + ex.getMessage()); }
    }

    private void navigateRonanTo(Location target) {
        if (ronanNavigator == null || target == null) return;
        try {
            Class<?> navigatorType = Class.forName("net.citizensnpcs.api.ai.Navigator");
            for (Method method : navigatorType.getMethods()) {
                if (method.getName().equals("setTarget") && method.getParameterCount() == 1 && method.getParameterTypes()[0].isAssignableFrom(Location.class)) {
                    method.invoke(ronanNavigator, target); return;
                }
            }
        } catch (ReflectiveOperationException ex) { getLogger().fine("RONAN path target failed: " + ex.getMessage()); }
    }

    private void updateRonanAi() {
        if (ronanEntity == null || !ronanEntity.isValid() || ronanNavigator == null) return;
        long tick = Bukkit.getCurrentTick();
        if (tick - lastNpcRetargetTick < 40) return;
        lastNpcRetargetTick = tick;
        cleanupExpiredWanted();

        // Highest priority: pursue a wanted player in the same world.
        Player wanted = null;
        int topBounty = -1;
        double bestWantedScore = Double.NEGATIVE_INFINITY;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.getWorld().equals(ronanEntity.getWorld()) || !isWanted(online.getName())) continue;
            String key = online.getName().toLowerCase(Locale.ROOT);
            int bounty = wantedBounties.getOrDefault(key, 1);
            double score = bounty * 1000.0 - online.getLocation().distanceSquared(ronanEntity.getLocation());
            if (score > bestWantedScore) { bestWantedScore = score; topBounty = bounty; wanted = online; }
        }
        if (wanted != null) {
            patrolTarget = null;
            ronanEntity.setCustomName("§4§lRONAN §c[مطاردة: " + wanted.getName() + " • " + topBounty + "]");
            navigateRonanTo(wanted);
            return;
        }

        // Second priority: protect players by intercepting hostile mobs already targeting them.
        Monster threat = null;
        Player threatenedPlayer = null;
        double nearestThreat = Double.MAX_VALUE;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (!target.getWorld().equals(ronanEntity.getWorld())) continue;
            for (Entity entity : target.getNearbyEntities(12.0, 8.0, 12.0)) {
                if (!(entity instanceof Monster monster) || monster.getTarget() == null
                        || !monster.getTarget().getUniqueId().equals(target.getUniqueId())) continue;
                double distance = monster.getLocation().distanceSquared(ronanEntity.getLocation());
                if (distance < nearestThreat) { nearestThreat = distance; threat = monster; threatenedPlayer = target; }
            }
        }
        if (threat != null) {
            patrolTarget = null;
            ronanEntity.setCustomName("§6§lRONAN §e[حماية: " + (threatenedPlayer != null ? threatenedPlayer.getName() : "اللاعب") + "]");
            navigateRonanTo(threat);
            if (nearestThreat <= 9.0 && tick - lastNpcAttackTick >= 20 && ronanEntity instanceof Player npcPlayer) {
                lastNpcAttackTick = tick;
                npcPlayer.swingMainHand();
                threat.damage(8.0, npcPlayer);
            }
            return;
        }

        // Third priority: escort the nearest player in the same world.
        if (getConfig().getBoolean("ronan.follow_nearest_player", true)) {
            Player nearest = Bukkit.getOnlinePlayers().stream()
                    .filter(p -> p.getWorld().equals(ronanEntity.getWorld()))
                    .min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(ronanEntity.getLocation())))
                    .orElse(null);
            if (nearest != null) {
                patrolTarget = null;
                ronanEntity.setCustomName("§6§lRONAN §b[حماية: " + nearest.getName() + "]");
                navigateRonanTo(nearest);
                return;
            }
        }

        // No nearby player or wanted target: patrol around the world spawn without teleporting.
        ronanEntity.setCustomName("§6§lRONAN §a[دورية العالم المفتوح]");
        if (patrolTarget == null || !patrolTarget.getWorld().equals(ronanEntity.getWorld())
                || patrolTarget.distanceSquared(ronanEntity.getLocation()) <= 9.0) {
            Location center = ronanEntity.getWorld().getSpawnLocation();
            int dx = java.util.concurrent.ThreadLocalRandom.current().nextInt(-24, 25);
            int dz = java.util.concurrent.ThreadLocalRandom.current().nextInt(-24, 25);
            patrolTarget = center.clone().add(dx, 0, dz);
        }
        navigateRonanTo(patrolTarget);
    }

    // ============================================================================
    // 1. اتصال حي ومباشر بـ OpenAI API (يعمل فعلياً في Java عبر HttpClient)
    // ============================================================================
    private void runSmartBrainAnalysis(Player requester) {
        String apiKey = getActiveApiKey();
        String apiUrl = "https://api.openai.com/v1/chat/completions";
        String model = getConfig().getString("ai.model", "gpt-5.4-mini");
        String activeLabel = getActiveKeyLabel();

        int playersCount = Bukkit.getOnlinePlayers().size();
        long violations = securityEvents.stream().filter(e -> "DISCIPLINE".equals(e.category)).count();
        long highRisk = investigationCases.stream().filter(c -> c.riskScore >= 70).count();
        String localReport = "المتصلون=" + playersCount + " | سجل البلوكات=" + blockAuditLog.size()
                + " | المخالفات=" + violations + " | القضايا عالية الخطورة=" + highRisk;

        if (apiKey.isBlank()) {
            lastBrainReport = "التحليل المحلي: " + localReport + "\nلم يتم الاتصال بالإنترنت: أضف RONAN_OPENAI_PRIMARY_KEY وRONAN_OPENAI_SECONDARY_KEY في بيئة تشغيل السيرفر.";
            requester.sendMessage("§e[عقل RONAN] " + lastBrainReport);
            return;
        }

        requester.sendMessage("§5§l[عقل RONAN المدبر] §eجاري إرسال ملخص غير حساس إلى §b" + model + " §eعبر §6" + activeLabel + "§e...");
        String summaryPrompt = "أنت RONAN الحارس الأمني الذكي لسيرفر Minecraft Java + Bedrock. "
                + "حلل الحالة في ثلاث نقاط عربية قصيرة. لا تتخذ أي إجراء ولا تصدر حكماً آلياً. " + localReport;

        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            String resultText;
            try {
                JsonObject body = new JsonObject();
                body.addProperty("model", model);
                body.addProperty("max_completion_tokens", 220);
                JsonArray messages = new JsonArray();
                JsonObject message = new JsonObject();
                message.addProperty("role", "user");
                message.addProperty("content", summaryPrompt);
                messages.add(message);
                body.add("messages", messages);

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(apiUrl))
                        .timeout(Duration.ofSeconds(20))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(new Gson().toJson(body), StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    JsonObject json = JsonParser.parseString(resp.body()).getAsJsonObject();
                    JsonArray choices = json.has("choices") && json.get("choices").isJsonArray() ? json.getAsJsonArray("choices") : new JsonArray();
                    if (!choices.isEmpty() && choices.get(0).isJsonObject()) {
                        JsonObject choice = choices.get(0).getAsJsonObject();
                        JsonObject responseMessage = choice.has("message") && choice.get("message").isJsonObject()
                                ? choice.getAsJsonObject("message") : new JsonObject();
                        resultText = responseMessage.has("content") && !responseMessage.get("content").isJsonNull()
                                ? responseMessage.get("content").getAsString() : "وصل رد فارغ من الخدمة.";
                    } else resultText = "تعذر قراءة استجابة النموذج؛ التحليل المحلي: " + localReport;
                } else {
                    resultText = "فشل اتصال AI (HTTP " + resp.statusCode() + "). التحليل المحلي: " + localReport;
                }
            } catch (Exception ex) {
                resultText = "تعذر اتصال AI؛ التحليل المحلي: " + localReport;
            }
            String finalReport = resultText;
            lastBrainReport = finalReport;
            Bukkit.getScheduler().runTask(this, () -> {
                if (requester.isOnline()) requester.sendMessage("§6§l[تقرير عقل RONAN المدبر • " + activeLabel + "]\n§f" + finalReport);
            });
        });
    }

    // ============================================================================
    // 2. التدقيق الجنائي، العهدة الآمنة، الانضباط التدريجي، والقضاء
    // ============================================================================
    private void recordSecurityEvent(String playerName, String category, String detail, Location loc) {
        securityEvents.addFirst(new SecurityEvent(
                nowSec(), playerName, category, detail,
                loc != null ? loc.getBlockX() : 0,
                loc != null ? loc.getBlockY() : 65,
                loc != null ? loc.getBlockZ() : 0
        ));
        while (securityEvents.size() > 500) securityEvents.removeLast();
    }

    private void recordBlockAudit(String playerName, String action, Material mat, Location loc) {
        blockAuditLog.addFirst(new BlockAudit(
                nowSec(), playerName, action, mat,
                loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(),
                loc.getWorld() != null ? loc.getWorld().getName() : "world"
        ));
        while (blockAuditLog.size() > 4000) blockAuditLog.removeLast();
    }

    private void alertAdmins(String msg) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isAdmin(p)) {
                p.sendMessage(msg);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            }
        }
    }

    private int confiscateToEscrow(Player player, int durationSec) {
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
            if (existing != null) merged.addAll(existing.items());
            merged.addAll(saved);
            playerEscrowVault.put(player.getName(), new EscrowEntry(merged, nowSec() + durationSec));
        }
        return saved.size();
    }

    private boolean restoreFromEscrow(Player player) {
        EscrowEntry entry = playerEscrowVault.remove(player.getName());
        if (entry == null) return false;
        for (SavedItem item : entry.items()) {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(item.stack().clone());
            overflow.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
        }
        savePersistentData();
        player.sendMessage("§a§l[عهدة RONAN] §eتمت إعادة جميع أغراضك المحفوظة مع خصائصها وسحرها (" + entry.items().size() + " صنف).");
        return true;
    }

    private void applyGraduatedDiscipline(Player player, String reason, Location loc) {
        if (!getConfig().getBoolean("ronan.progressive_discipline", true) || isAdmin(player)) return;

        int strikes = playerStrikes.getOrDefault(player.getName(), 0) + 1;
        playerStrikes.put(player.getName(), strikes);
        savePersistentData();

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

        if (getConfig().getBoolean("ronan.enabled", true) && getConfig().getBoolean("ronan.auto_respond_to_alerts", true)) {
            alertAdmins("§4[RONAN AI] §eتم توجيه الحارس لمراقبة المنطقة التي سُجلت فيها المخالفة.");
        }
    }

    private void sentencePlayer(Player target, String type, int minutes, String reason) {
        World w = target.getWorld();
        Location returnLoc = target.getLocation().clone();
        long untilSec = nowSec() + Math.max(1, minutes) * 60L;
        activeSentences.put(target.getName(), new Sentence(type, untilSec, reason, returnLoc));
        savePersistentData();

        if ("JAIL".equals(type)) {
            Location jail = new Location(w, getConfig().getDouble("jail.x", 0.5), getConfig().getDouble("jail.y", 100.0), getConfig().getDouble("jail.z", 0.5));
            target.teleport(jail);
            target.sendMessage("§4§l[قضاء RONAN] §eتم سجنك مؤقتاً لمدة §c" + minutes + " دقيقة §eالسبب: §f" + reason);
            alertAdmins("§6§l[قضاء RONAN] §cتم سجن §e" + target.getName() + " §cلمدة " + minutes + " دقيقة.");
        } else if ("EXILE".equals(type)) {
            Location exile = new Location(w, getConfig().getDouble("exile.x", 12000), getConfig().getDouble("exile.y", 90), getConfig().getDouble("exile.z", 12000));
            target.teleport(exile);
            target.sendMessage("§4§l[قضاء RONAN] §eتم إبعادك عن منطقة اللعب لمدة §c" + minutes + " دقيقة §eالسبب: §f" + reason);
            alertAdmins("§6§l[قضاء RONAN] §cتم نفي §e" + target.getName() + " §cإلى مسافة 12,000 بلوكة لمدة " + minutes + " دقيقة.");
        }
    }

    private boolean releasePlayer(String targetName, Player adminPlayer) {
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
        savePersistentData();
        if (adminPlayer != null) {
            adminPlayer.sendMessage("§a✔ تم الإفراج عن §e" + targetName + " §aوإعادة أغراضه من العهدة إذا كان متصلاً.");
        }
        return s != null;
    }

    private InvestigationCase generateInvestigationCase(String targetName) {
        long tSec = nowSec();
        long cutoff = tSec - 1800;
        int breaks = 0, places = 0, valBreaks = 0;
        List<String> samples = new ArrayList<>();

        for (BlockAudit rec : blockAuditLog) {
            if (rec.timeSec < cutoff) break;
            if (rec.player.equalsIgnoreCase(targetName)) {
                if ("BREAK".equals(rec.action)) {
                    breaks++;
                    String n = rec.mat.name();
                    if (n.contains("DIAMOND") || n.contains("GOLD") || n.contains("EMERALD") || n.contains("BEACON")) {
                        valBreaks++;
                    }
                } else {
                    places++;
                }
                if (samples.size() < 8) {
                    samples.add(rec.action + ": " + rec.mat.name().toLowerCase() + " (" + rec.x + "," + rec.y + "," + rec.z + ")");
                }
            }
        }

        int containerTouches = 0, combatEvents = 0, securityFlags = 0;
        for (SecurityEvent ev : securityEvents) {
            if (ev.timeSec < cutoff) break;
            if (ev.player.equalsIgnoreCase(targetName)) {
                if ("CONTAINER".equals(ev.category)) containerTouches++;
                else if ("COMBAT".equals(ev.category)) combatEvents++;
                else securityFlags++;
            }
        }

        int strikes = playerStrikes.getOrDefault(targetName, 0);
        int riskScore = Math.min(100, valBreaks * 15 + securityFlags * 20 + strikes * 18 + (breaks / 15) * 5);

        String verdict = "سلوك طبيعي — لا توجد مؤشرات تخريب مؤكدة.";
        if (riskScore >= 70) verdict = "اشتباه مرتفع جداً — يُوصى بالمراجعة الفورية أو Rollback.";
        else if (riskScore >= 35) verdict = "نشاط متوسط يستحق المراقبة — يُنصح بإرسال RONAN لمرافقة اللاعب.";

        InvestigationCase c = new InvestigationCase(
                "CASE-" + (1000 + investigationCases.size() + 1),
                targetName, tSec, breaks, places, valBreaks,
                containerTouches, combatEvents, securityFlags, riskScore, verdict, samples
        );
        investigationCases.add(0, c);
        if (investigationCases.size() > 30) investigationCases.remove(investigationCases.size() - 1);
        return c;
    }

    private int[] executeRollback(String targetName, int minutes, double radius, Location centerLoc) {
        long cutoff = nowSec() - minutes * 60L;
        World world = centerLoc != null && centerLoc.getWorld() != null ? centerLoc.getWorld() : Bukkit.getWorlds().get(0);
        int skippedProtected = 0;
        List<BlockChange> batch = new ArrayList<>();

        for (BlockAudit rec : blockAuditLog) {
            if (rec.timeSec < cutoff) break;
            if (!rec.world.equals(world.getName())) continue;
            if (targetName != null && !targetName.isEmpty() && !rec.player.equalsIgnoreCase(targetName)) continue;

            if (radius > 0 && centerLoc != null) {
                double d = Math.hypot(rec.x - centerLoc.getX(), rec.z - centerLoc.getZ());
                if (d > radius) continue;
            }

            if (PROTECTED_BLOCKS.contains(rec.mat)) {
                skippedProtected++;
                continue;
            }

            Block current = world.getBlockAt(rec.x, rec.y, rec.z);
            if ("BREAK".equals(rec.action)) {
                // Restore only into air; never overwrite a block another player placed later.
                if (current.getType().isAir()) batch.add(new BlockChange(rec.x, rec.y, rec.z, rec.mat));
                else skippedProtected++;
            } else if ("PLACE".equals(rec.action)) {
                // Remove only if the current block still matches the audited placement.
                if (current.getType() == rec.mat) batch.add(new BlockChange(rec.x, rec.y, rec.z, Material.AIR));
                else skippedProtected++;
            }
        }

        if (!batch.isEmpty()) {
            placeBlocksBatched(world, batch, null);
        }
        return new int[]{batch.size(), skippedProtected};
    }

    // ============================================================================
    // 3. المهندس المعماري + محرر 3D + أنظمة العالم المفتوح
    // ============================================================================

    private Material parseMaterialArabicEnglish(String text) {
        String t = text.toLowerCase();
        if (t.contains("ذهب") || t.contains("gold")) return Material.GOLD_BLOCK;
        if (t.contains("دايموند") || t.contains("الماس") || t.contains("diamond")) return Material.DIAMOND_BLOCK;
        if (t.contains("زمرد") || t.contains("emerald")) return Material.EMERALD_BLOCK;
        if (t.contains("كوارتز") || t.contains("رخام") || t.contains("quartz")) return Material.SMOOTH_QUARTZ;
        if (t.contains("خشب") || t.contains("oak") || t.contains("wood")) return Material.OAK_PLANKS;
        if (t.contains("زجاج") || t.contains("glass")) return Material.GLASS;
        if (t.contains("طوب") || t.contains("brick")) return Material.STONE_BRICKS;
        if (t.contains("أسود") || t.contains("blackstone") || t.contains("deepslate")) return Material.POLISHED_DEEPSLATE;
        if (t.contains("ساكورا") || t.contains("وردي") || t.contains("cherry")) return Material.CHERRY_PLANKS;
        if (t.contains("مضيء") || t.contains("lantern") || t.contains("light")) return Material.SEA_LANTERN;
        return Material.SMOOTH_QUARTZ;
    }

    private int parseNumberOrDefault(String text, int defVal, int minV, int maxV) {
        Matcher m = Pattern.compile("\\d+").matcher(text);
        if (!m.find()) return defVal;
        int n = Integer.parseInt(m.group());
        return Math.max(minV, Math.min(maxV, n));
    }

    private void buildSmartStructure(Player player, String promptText) {
        String t = promptText.toLowerCase();
        Material mat = parseMaterialArabicEnglish(t);
        int size = parseNumberOrDefault(t, 11, 5, 128);
        int bx = player.getLocation().getBlockX() + 4;
        int by = player.getLocation().getBlockY() - 1;
        int bz = player.getLocation().getBlockZ() - (size / 2);

        List<BlockChange> blocks = new ArrayList<>();
        if (t.contains("قصر") || t.contains("قلعة") || t.contains("castle") || t.contains("palace")) {
            int w = Math.max(13, size);
            int h = 8;
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < w; z++) {
                    blocks.add(new BlockChange(bx + x, by, bz + z, Material.POLISHED_DEEPSLATE));
                    boolean isCorner = (x <= 2 || x >= w - 3) && (z <= 2 || z >= w - 3);
                    boolean isWall = x == 0 || x == w - 1 || z == 0 || z == w - 1;
                    int maxH = isCorner ? h + 4 : h;
                    for (int y = 1; y <= maxH; y++) {
                        if (isCorner || isWall) {
                            if (x == 0 && Math.abs(z - (w / 2)) <= 1 && y <= 3) continue;
                            blocks.add(new BlockChange(bx + x, by + y, bz + z, isCorner ? Material.QUARTZ_PILLAR : mat));
                        }
                    }
                    if (isCorner) blocks.add(new BlockChange(bx + x, by + maxH + 1, bz + z, Material.GOLD_BLOCK));
                }
            }
            blocks.add(new BlockChange(bx + (w / 2), by + 1, bz + (w / 2), Material.BEACON));
        } else if (t.contains("قبة") || t.contains("dome")) {
            int r = size / 2;
            int cx = bx + r, cz = bz + r;
            for (int x = -r; x <= r; x++) {
                for (int y = 0; y <= r; y++) {
                    for (int z = -r; z <= r; z++) {
                        double d = Math.sqrt(x * x + y * y + z * z);
                        if (d <= r && d >= r - 1.3) {
                            blocks.add(new BlockChange(cx + x, by + 1 + y, cz + z, y == r ? Material.SEA_LANTERN : mat));
                        }
                    }
                }
            }
        } else if (t.contains("هرم") || t.contains("pyramid")) {
            int h = (size / 2) + 2;
            for (int y = 0; y < h; y++) {
                for (int x = y; x < size - y; x++) {
                    for (int z = y; z < size - y; z++) {
                        if (x == y || x == size - y - 1 || z == y || z == size - y - 1 || y == h - 1) {
                            blocks.add(new BlockChange(bx + x, by + 1 + y, bz + z, y == h - 1 ? Material.GOLD_BLOCK : mat));
                        }
                    }
                }
            }
        } else if (t.contains("ناطحة") || t.contains("skyscraper") || t.contains("highrise") || t.contains("high-rise")) {
            int w = 11;
            int h = Math.max(24, Math.min(128, size));
            int center = w / 2;
            for (int y = 0; y <= h; y++) {
                for (int x = 0; x < w; x++) {
                    for (int z = 0; z < w; z++) {
                        boolean outer = x == 0 || x == w - 1 || z == 0 || z == w - 1;
                        boolean core = x >= center - 1 && x <= center + 1 && z >= center - 1 && z <= center + 1;
                        if (y == 0 || y == h || core || (outer && (y % 5 == 0 || x == 0 || x == w - 1 || z == 0 || z == w - 1))) {
                            Material material = y == h ? Material.GOLD_BLOCK : (core ? Material.POLISHED_DEEPSLATE : mat);
                            blocks.add(new BlockChange(bx + x, by + y, bz + z, material));
                        } else if (outer && (y % 5 == 1) && (x == 0 || x == w - 1 || z == 0 || z == w - 1)) {
                            blocks.add(new BlockChange(bx + x, by + y, bz + z, Material.GLASS));
                        }
                    }
                }
            }
            for (int y = h + 1; y <= h + 4; y++) blocks.add(new BlockChange(bx + center, by + y, bz + center, Material.SEA_LANTERN));
        } else if (t.contains("برج") || t.contains("tower")) {
            int w = 7, h = Math.max(12, size);
            for (int y = 0; y <= h; y++) {
                for (int x = 0; x < w; x++) {
                    for (int z = 0; z < w; z++) {
                        boolean edge = x == 0 || x == w - 1 || z == 0 || z == w - 1;
                        if (y == 0 || y == h || edge) {
                            if (x == 0 && z == 3 && (y == 1 || y == 2)) continue;
                            blocks.add(new BlockChange(bx + x, by + y, bz + z, y == h ? Material.GOLD_BLOCK : mat));
                        }
                    }
                }
            }
            blocks.add(new BlockChange(bx + 3, by + h + 1, bz + 3, Material.SEA_LANTERN));
        } else if (t.contains("جسر") || t.contains("bridge")) {
            int len = Math.max(14, size);
            for (int x = 0; x < len; x++) {
                int arch = (int) Math.round(Math.sin((x / (double) (len - 1)) * Math.PI) * 3.0);
                for (int z = 0; z < 5; z++) {
                    blocks.add(new BlockChange(bx + x, by + arch, bz + z, mat));
                    if (z == 0 || z == 4) {
                        blocks.add(new BlockChange(bx + x, by + arch + 1, bz + z, x % 4 == 0 ? Material.SEA_LANTERN : Material.STONE_BRICK_WALL));
                    }
                }
            }
        } else if (t.contains("ملعب") || t.contains("stadium") || t.contains("كرة")) {
            int w = 22, d = 15;
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < d; z++) {
                    boolean isLine = x == 0 || x == w - 1 || z == 0 || z == d - 1 || x == w / 2;
                    blocks.add(new BlockChange(bx + x, by, bz + z, isLine ? Material.WHITE_CONCRETE : Material.LIME_CONCRETE));
                }
            }
        } else if (t.contains("مسجد") || t.contains("معبد") || t.contains("mosque")) {
            int w = 13;
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < w; z++) {
                    blocks.add(new BlockChange(bx + x, by, bz + z, Material.SMOOTH_QUARTZ));
                    boolean wall = x == 0 || x == w - 1 || z == 0 || z == w - 1;
                    for (int y = 1; y <= 5; y++) {
                        if (wall) {
                            if (x == 0 && Math.abs(z - 6) <= 1 && y <= 3) continue;
                            blocks.add(new BlockChange(bx + x, by + y, bz + z, mat));
                        }
                    }
                }
            }
            for (int y = 1; y <= 14; y++) blocks.add(new BlockChange(bx + 1, by + y, bz + 1, Material.QUARTZ_PILLAR));
            blocks.add(new BlockChange(bx + 1, by + 15, bz + 1, Material.GOLD_BLOCK));
        } else {
            int w = 9, h = 5;
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < w; z++) {
                    blocks.add(new BlockChange(bx + x, by, bz + z, Material.OAK_PLANKS));
                    boolean wall = x == 0 || x == w - 1 || z == 0 || z == w - 1;
                    for (int y = 1; y <= h; y++) {
                        if (wall) {
                            if (x == 0 && z == 4 && (y == 1 || y == 2)) continue;
                            blocks.add(new BlockChange(bx + x, by + y, bz + z, (y == 2 && (z == 2 || z == 6)) ? Material.GLASS_PANE : mat));
                        }
                    }
                    blocks.add(new BlockChange(bx + x, by + h + 1, bz + z, Material.SPRUCE_SLAB));
                }
            }
            blocks.add(new BlockChange(bx + 7, by + 1, bz + 1, Material.RED_BED));
            blocks.add(new BlockChange(bx + 7, by + 1, bz + 7, Material.CHEST));
            blocks.add(new BlockChange(bx + 1, by + 1, bz + 7, Material.CRAFTING_TABLE));
            blocks.add(new BlockChange(bx + 4, by + h, bz + 4, Material.LANTERN));
        }

        placeBlocksBatched(player.getWorld(), blocks, player);
    }

    private boolean isSafeGeneratedBlock(Material material) {
        if (material == null || !material.isBlock() || material.isAir()) return false;
        String n = material.name();
        // This procedural builder has no block-entity NBT payload, so it must not create containers/signs.
        return material != Material.CHEST && material != Material.TRAPPED_CHEST && material != Material.ENDER_CHEST
                && material != Material.BARREL && material != Material.SHULKER_BOX && material != Material.BEACON
                && !n.endsWith("_SIGN") && !n.endsWith("_HANGING_SIGN") && !n.endsWith("_BANNER")
                && !n.endsWith("_HEAD") && !n.endsWith("_SKULL");
    }

    public boolean isProceduralBuildRunning() { return proceduralBuildRunning; }

    private int getAdaptiveProceduralBudget(int configured) {
        double[] tps = Bukkit.getTPS();
        double oneMinute = tps.length == 0 ? 20.0 : tps[0];
        double tickMs = Bukkit.getAverageTickTime();
        if (oneMinute < 17.0 || tickMs > 48.0) return 0;
        if (oneMinute < 18.0 || tickMs > 38.0) return Math.max(5, configured / 8);
        if (oneMinute < 19.0 || tickMs > 30.0) return Math.max(8, configured / 4);
        if (oneMinute < 19.6 || tickMs > 24.0) return Math.max(12, configured / 2);
        return configured;
    }

    private void placeBlocksBatched(World world, List<BlockChange> blocks, Player owner) {
        if (blocks.isEmpty()) return;
        if (proceduralBuildRunning || (architectEngine != null && architectEngine.isBuildBusy())) {
            if (owner != null) owner.sendMessage("§eيوجد مشروع بناء آخر نشط أو في الطابور. انتظر قبل بدء بناء جديد لتفادي ضغط السيرفر.");
            return;
        }
        int maxOp = Math.max(1_000, Math.min(250_000, getConfig().getInt("ronan.max_blocks_per_op", 32768)));
        if (blocks.size() > maxOp) {
            if (owner != null) owner.sendMessage("§cحجم البناء " + blocks.size() + " يتجاوز الحد الآمن للعملية الواحدة: " + maxOp + ". استخدم مخطط .schem مع محرك Architect.");
            return;
        }
        BuilderSession sess = owner != null ? getSession(owner) : null;
        if (sess != null) sess.cancelBuild = false;
        int configuredPerTick = Math.max(10, Math.min(400, getConfig().getInt("ronan.blocks_per_tick", 120)));
        List<BlockSnapshot> undoBatch = new ArrayList<>();
        proceduralBuildRunning = true;

        if (owner != null) owner.sendMessage("§d§l[المهندس RONAN] §eبدأ البناء المتدرج: " + blocks.size() + " خلية. السرعة تتكيف مع TPS وزمن Tick.");

        new BukkitRunnable() {
            int idx;
            int ticketX = Integer.MIN_VALUE;
            int ticketZ = Integer.MIN_VALUE;
            boolean waitingChunk;
            boolean failedChunk;
            boolean finished;
            boolean warnedSlow;
            @Override public void run() {
                if ((sess != null && sess.cancelBuild) || failedChunk || idx >= blocks.size()) {
                    finish();
                    if (owner != null && owner.isOnline()) {
                        if (sess != null && sess.cancelBuild) owner.sendMessage("§eتم إلغاء البناء الهندسي.");
                        else if (failedChunk) owner.sendMessage("§cتوقف البناء لأن تحميل Chunk فشل. لا توجد منطقة كاملة مفروضة التحميل.");
                        else owner.sendMessage("§aاكتمل البناء الهندسي. التراجع محفوظ للبلوكات التي عدّلها RONAN.");
                    }
                    return;
                }
                int budget = getAdaptiveProceduralBudget(configuredPerTick);
                if (budget == 0) {
                    if (!warnedSlow && owner != null && owner.isOnline()) owner.sendMessage("§eأوقف RONAN البناء مؤقتاً بسبب ضغط السيرفر؛ سيستأنف تلقائياً عند تحسن TPS.");
                    warnedSlow = true;
                    return;
                }
                if (warnedSlow && owner != null && owner.isOnline()) owner.sendMessage("§aتحسن الأداء؛ استؤنف البناء.");
                warnedSlow = false;
                int processed = 0;
                while (processed < budget && idx < blocks.size()) {
                    BlockChange change = blocks.get(idx);
                    if (!isSafeGeneratedBlock(change.mat) || change.x < -29_999_984 || change.x > 29_999_984
                            || change.z < -29_999_984 || change.z > 29_999_984
                            || change.y < world.getMinHeight() || change.y >= world.getMaxHeight()) {
                        idx++; processed++; continue;
                    }
                    WorldBorder border = world.getWorldBorder();
                    Location c = border.getCenter();
                    double half = border.getSize() / 2.0;
                    if (Math.abs((change.x + 0.5) - c.getX()) > half || Math.abs((change.z + 0.5) - c.getZ()) > half) {
                        idx++; processed++; continue;
                    }
                    int cx = change.x >> 4;
                    int cz = change.z >> 4;
                    if (!world.isChunkLoaded(cx, cz)) {
                        if (!waitingChunk) {
                            waitingChunk = true;
                            world.getChunkAtAsync(cx, cz, true).whenComplete((chunk, failure) -> {
                                if (finished) return;
                                waitingChunk = false;
                                if (failure != null || chunk == null) failedChunk = true;
                                else switchTicket(cx, cz);
                            });
                        }
                        return;
                    }
                    if (ticketX != cx || ticketZ != cz) switchTicket(cx, cz);
                    Block existing = world.getBlockAt(change.x, change.y, change.z);
                    if (PROTECTED_BLOCKS.contains(existing.getType()) || existing.getState() instanceof TileState) {
                        idx++; processed++; continue;
                    }
                    if (!existing.getType().isAir()) {
                        // Procedural construction is strictly non-destructive: only actual air is writable.
                        idx++; processed++; continue;
                    }
                    undoBatch.add(new BlockSnapshot(change.x, change.y, change.z, world.getName(), existing.getBlockData().getAsString()));
                    existing.setType(change.mat, false);
                    idx++; processed++;
                }
            }
            private void switchTicket(int cx, int cz) {
                if (ticketX != Integer.MIN_VALUE && ticketZ != Integer.MIN_VALUE) world.removePluginChunkTicket(ticketX, ticketZ, RoyalEmpirePlugin.this);
                world.addPluginChunkTicket(cx, cz, RoyalEmpirePlugin.this);
                ticketX = cx; ticketZ = cz;
            }
            private void finish() {
                if (finished) return;
                finished = true;
                cancel();
                if (ticketX != Integer.MIN_VALUE && ticketZ != Integer.MIN_VALUE) {
                    world.removePluginChunkTicket(ticketX, ticketZ, RoyalEmpirePlugin.this);
                    ticketX = ticketZ = Integer.MIN_VALUE;
                }
                proceduralBuildRunning = false;
                if (sess != null && !undoBatch.isEmpty()) {
                    sess.undoStack.addFirst(undoBatch);
                    while (sess.undoStack.size() > 10) sess.undoStack.removeLast();
                }
            }
        }.runTaskTimer(this, 1L, 1L);
    }

    private void buildGeometricShapeInSelection(Player player, String shape, Material mat, boolean hollow) {
        BuilderSession sess = getSession(player);
        if (sess.pos1 == null || sess.pos2 == null) {
            player.sendMessage("§cحدد نقطتين Pos1 و Pos2 أولاً بالفأس الخشبي أو من القائمة!");
            return;
        }
        int minX = Math.min(sess.pos1.getBlockX(), sess.pos2.getBlockX());
        int maxX = Math.max(sess.pos1.getBlockX(), sess.pos2.getBlockX());
        int minY = Math.min(sess.pos1.getBlockY(), sess.pos2.getBlockY());
        int maxY = Math.max(sess.pos1.getBlockY(), sess.pos2.getBlockY());
        int minZ = Math.min(sess.pos1.getBlockZ(), sess.pos2.getBlockZ());
        int maxZ = Math.max(sess.pos1.getBlockZ(), sess.pos2.getBlockZ());

        double cx = (minX + maxX) / 2.0, cy = (minY + maxY) / 2.0, cz = (minZ + maxZ) / 2.0;
        double rx = Math.max(0.5, (maxX - minX) / 2.0), ry = Math.max(0.5, (maxY - minY) / 2.0), rz = Math.max(0.5, (maxZ - minZ) / 2.0);

        List<BlockChange> blocks = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double nx = (x - cx) / rx, ny = (y - cy) / ry, nz = (z - cz) / rz;
                    double radial = Math.hypot(nx, nz);
                    boolean wall = x == minX || x == maxX || z == minZ || z == maxZ;
                    boolean outer = wall || y == minY || y == maxY;
                    boolean place = switch (shape) {
                        case "set" -> true;
                        case "walls" -> wall;
                        case "hollow" -> outer;
                        case "floor" -> y == minY;
                        case "sphere" -> {
                            double d = nx * nx + ny * ny + nz * nz;
                            yield d <= 1.0 && (!hollow || d >= 0.68);
                        }
                        case "dome" -> {
                            double h = (y - minY) / (double) Math.max(1, maxY - minY);
                            double d = radial * radial + h * h;
                            yield y >= minY && d <= 1.0 && (!hollow || d >= 0.68);
                        }
                        case "cylinder" -> radial <= 1.0 && (!hollow || radial >= 0.72);
                        case "pyramid" -> {
                            double h = (y - minY) / (double) Math.max(1, maxY - minY);
                            double r = Math.max(0, 1 - h);
                            double box = Math.max(Math.abs(nx), Math.abs(nz));
                            yield box <= r && (!hollow || box >= r - 0.25);
                        }
                        case "ring" -> Math.abs(y - Math.round(cy)) <= 0.5 && radial <= 1.0 && radial >= 0.62;
                        case "stairs" -> y == minY + Math.min(maxY - minY, Math.max(0, x - minX));
                        default -> false;
                    };
                    if (place) blocks.add(new BlockChange(x, y, z, mat));
                }
            }
        }
        placeBlocksBatched(player.getWorld(), blocks, player);
    }

    // ============================================================================
    // 4. قوائم البوصلة الموحدة (تعمل بنفس الشكل للاعبي Java و Bedrock GeyserMC)
    // ============================================================================
    private ItemStack guiItem(Material mat, String name, String... lore) {
        ItemStack is = new ItemStack(mat);
        ItemMeta meta = is.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore.length > 0) meta.setLore(Arrays.asList(lore));
            is.setItemMeta(meta);
        }
        return is;
    }

    private void triggerCompassMenuForPlayer(Player player) {
        long nowT = Bukkit.getCurrentTick();
        long prevT = lastMenuOpenTick.getOrDefault(player.getName(), -100L);
        if (nowT - prevT < 10) return;
        lastMenuOpenTick.put(player.getName(), nowT);

        if (isAdmin(player)) openSupremeAdminHub(player);
        else openCitizenPortalMenu(player);
    }

    private void openCitizenPortalMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, "§6§lبوابة اللاعب");
        inv.setItem(10, guiItem(Material.ENDER_PEARL, "§b§lالعودة إلى نقطة العالم", "§7انتقال إلى نقطة ظهور العالم"));
        inv.setItem(13, guiItem(Material.NETHER_STAR, "§e§lبطاقتك", "§7الرتبة: " + getPlayerRankTitle(player), "§7الخبرة: §b" + getXp(player) + " XP", "§7المنطقة: §aالعالم المفتوح"));
        inv.setItem(16, guiItem(Material.COMPASS, "§6§lحالة RONAN", "§7الوضع: " + (getConfig().getBoolean("ronan.enabled", true) ? "§aمراقبة العالم" : "§cمتوقف"), "§7المتصلون: §e" + Bukkit.getOnlinePlayers().size(), "§7المطلوبون: §c" + wantedPlayers.size()));
        player.openInventory(inv);
    }

    private void openSupremeAdminHub(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, "§6§lمركز قيادة RONAN v17");
        inv.setItem(1, guiItem(Material.NETHER_STAR, "§d§l1. المهندس المعماري الذكي", "§7اكتب وصف المبنى في الشات (قصر، قبة، هرم، مسجد، ملعب...)"));
        inv.setItem(3, guiItem(Material.ENDER_EYE, "§5§l2. عقل RONAN المدبر ومفاتيح OpenAI", "§7المفتاح النشط: §b" + getActiveKeyLabel(), "§7انقر لتشغيل التحليل الذكي الحي"));
        inv.setItem(5, guiItem(Material.COMPASS, "§b§l3. رادار اللاعبين والعدالة", "§7إدارة المتصلين (Java & Bedrock): سجن / نفي / إفراج"));
        inv.setItem(7, guiItem(Material.WRITABLE_BOOK, "§c§l4. محرك التحقيق الجنائي بالأدلة", "§7فحص سجل التكسير والقتال وحساب نسبة الاشتباه"));
        inv.setItem(10, guiItem(Material.CLOCK, "§e§l5. التراجع الآمن (Guarded Rollback)", "§7استرجاع آخر 30 دقيقة حولك مع حماية الصناديق"));
        inv.setItem(12, guiItem(Material.WOODEN_AXE, "§2§l6. محرر البناء الحر 3D", "§7تعيين Pos1/Pos2، بناء كرة/قبة/هرم، والتراجع Undo"));
        inv.setItem(14, guiItem(Material.CROSSBOW, "§4§l7. مركز المطاردة وصائدي المجرمين", "§7قائمة المطلوبين ومتابعة قضايا المطاردة"));
        inv.setItem(16, guiItem(Material.IRON_CHESTPLATE, "§9§l8. إعدادات الحارس RONAN والحماية", "§7NPC لاعب يتحرك ويتعقب المطلوبين", "§7تبديل متابعة أقرب لاعب"));
        inv.setItem(22, guiItem(Material.BEACON, "§3§l9. التحكم بالسيرفر والطقس والتنقل", "§7صباح، طقس صحو، تنظيف الوحوش، استدعاء الحارس"));
        player.openInventory(inv);
    }

    private void openPlayersJusticeGui(Player admin) {
        Inventory inv = Bukkit.createInventory(null, 27, "§b§lرادار اللاعبين والعدالة");
        int slot = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (slot >= 27) break;
            String tag = isBedrockPlayer(p) ? "§a[Bedrock]" : "§b[Java]";
            inv.setItem(slot++, guiItem(Material.PLAYER_HEAD, "§e" + p.getName() + " " + tag,
                    "§7الموقع: §f" + p.getLocation().getBlockX() + ", " + p.getLocation().getBlockY() + ", " + p.getLocation().getBlockZ(),
                    "§7المنطقة: §aالعالم المفتوح",
                    "§eاضغط لإدارة اللاعب"));
        }
        admin.openInventory(inv);
    }

    private void openWantedPlayersGui(Player admin) {
        Inventory inv = Bukkit.createInventory(null, 54, "§4§lقائمة المطلوبين");
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (slot >= 54) break;
            if (!isWanted(target.getName())) continue;
            String key = target.getName().toLowerCase(Locale.ROOT);
            inv.setItem(slot++, guiItem(Material.PLAYER_HEAD, "§c" + target.getName(),
                    "§7قيمة المطاردة: §e" + wantedBounties.getOrDefault(key, 1),
                    "§7الموقع: §f" + target.getLocation().getBlockX() + ", " + target.getLocation().getBlockY() + ", " + target.getLocation().getBlockZ(),
                    "§eاستخدم /ronan capture " + target.getName()));
        }
        if (slot == 0) inv.setItem(22, guiItem(Material.BARRIER, "§aلا يوجد مطلوبون حالياً"));
        admin.openInventory(inv);
    }

    private void openSinglePlayerActionsGui(Player admin, String targetName) {
        selectedTargetAdmin.put(admin.getName(), targetName);
        Inventory inv = Bukkit.createInventory(null, 27, "§eإدارة اللاعب: " + targetName);
        inv.setItem(10, guiItem(Material.ENDER_PEARL, "§aالانتقال إلى اللاعب فوراً"));
        inv.setItem(11, guiItem(Material.IRON_BARS, "§cسجن مؤقت في الزنزانة (10 دقائق)"));
        inv.setItem(12, guiItem(Material.BARRIER, "§4إبعاد مؤقت عن موقع اللعب (10 دقائق)"));
        inv.setItem(14, guiItem(Material.TOTEM_OF_UNDYING, "§2إفراج فوري وإعادة أغراض العهدة"));
        inv.setItem(15, guiItem(Material.IRON_GOLEM_SPAWN_EGG, "§6إرسال RONAN لمراقبة اللاعب"));
        inv.setItem(16, guiItem(Material.WRITABLE_BOOK, "§eفتح ملف تحقيق جنائي فوري"));
        admin.openInventory(inv);
    }

    private void openFree3DEditorGui(Player admin) {
        BuilderSession sess = getSession(admin);
        String p1 = sess.pos1 != null ? sess.pos1.getBlockX() + "," + sess.pos1.getBlockY() + "," + sess.pos1.getBlockZ() : "غير محددة";
        String p2 = sess.pos2 != null ? sess.pos2.getBlockX() + "," + sess.pos2.getBlockY() + "," + sess.pos2.getBlockZ() : "غير محددة";
        Inventory inv = Bukkit.createInventory(null, 27, "§2§lمحرر البناء الحر 3D");
        inv.setItem(10, guiItem(Material.LIME_WOOL, "§aتعيين Pos1 عند موقعك", "§7الحالية: §b" + p1));
        inv.setItem(11, guiItem(Material.LIGHT_BLUE_WOOL, "§bتعيين Pos2 عند موقعك", "§7الحالية: §b" + p2));
        inv.setItem(12, guiItem(Material.QUARTZ_BLOCK, "§dبناء كرة كوارتز داخل التحديد"));
        inv.setItem(13, guiItem(Material.GLASS, "§bبناء قبة زجاجية مفرغة داخل التحديد"));
        inv.setItem(14, guiItem(Material.GOLD_BLOCK, "§6بناء هرم ذهبي داخل التحديد"));
        inv.setItem(15, guiItem(Material.STONE_BRICKS, "§7بناء جدران حجرية حول التحديد"));
        inv.setItem(16, guiItem(Material.ARROW, "§eالتراجع عن آخر بناء (Undo)"));
        admin.openInventory(inv);
    }

    private void openServerControlGui(Player admin) {
        Inventory inv = Bukkit.createInventory(null, 27, "§3§lالتحكم بالسيرفر والتنقل");
        inv.setItem(10, guiItem(Material.GOLD_BLOCK, "§6الانتقال إلى نقطة ظهور العالم"));
        inv.setItem(11, guiItem(Material.DIAMOND_BLOCK, "§eالانتقال إلى موقع RONAN"));
        inv.setItem(12, guiItem(Material.DIAMOND_SWORD, "§dمعلومات العالم المفتوح"));
        inv.setItem(14, guiItem(Material.IRON_GOLEM_SPAWN_EGG, "§aحالة شخصية RONAN Player-NPC"));
        inv.setItem(15, guiItem(Material.SUNFLOWER, "§eضبط الوقت نهاراً + طقس صحو"));
        inv.setItem(16, guiItem(Material.REDSTONE, "§cتنظيف الوحوش المعادية من السيرفر"));
        admin.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!title.startsWith("§6§l") && !title.startsWith("§b§l") && !title.startsWith("§eإدارة اللاعب:") && !title.startsWith("§2§l") && !title.startsWith("§3§l") && !title.equals("§4§lقائمة المطلوبين")) return;

        event.setCancelled(true);
        // Inventory titles can be forged by clients/plugins; never trust a menu title as authorization.
        if (!title.equals("§6§lبوابة اللاعب") && !isAdmin(player)) {
            player.closeInventory();
            player.sendMessage("§cلا تملك صلاحية استخدام لوحة إدارة RONAN.");
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot();

        if (title.equals("§6§lبوابة اللاعب")) {
            player.closeInventory();
            if (slot == 10) {
                player.teleport(player.getWorld().getSpawnLocation());
                player.sendMessage("§a✔ تم نقلك إلى نقطة ظهور العالم.");
            } else if (slot == 16) {
                player.sendMessage("§6§l[RONAN] §eالمراقبة: §aنشطة §7| المطلوبون: §c" + wantedPlayers.size() + " §7| المتصلون: §a" + Bukkit.getOnlinePlayers().size());
            }
            return;
        }

        if (title.equals("§4§lقائمة المطلوبين")) {
            player.closeInventory();
            if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
                String targetName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                Player target = Bukkit.getPlayerExact(targetName);
                if (target != null) {
                    player.sendMessage("§eالمطلوب: §c" + targetName + " §7| استخدم §f/ronan capture " + targetName + " §7بعد الاقتراب منه.");
                    if (isAdmin(player)) { player.teleport(target.getLocation()); }
                }
            }
            return;
        }

        if (title.equals("§6§lمركز قيادة RONAN v17")) {
            player.closeInventory();
            switch (slot) {
                case 1 -> {
                    pendingChatInput.put(player.getName(), "SMART_BUILD");
                    player.sendMessage("§d§l[المهندس الذكي] §eاكتب الآن في الدردشة وصف المبنى المطلوب (مثال: §bقصر رخام 15 §eأو §bقبة زجاج 13 §eأو §bمسجد§e):");
                }
                case 3 -> runSmartBrainAnalysis(player);
                case 5 -> openPlayersJusticeGui(player);
                case 7 -> {
                    InvestigationCase c = generateInvestigationCase(player.getName());
                    player.sendMessage("§6§l[" + c.id + "] تقرير: §e" + c.targetName + " §7| اشتباه: §c" + c.riskScore + "% §7| " + c.verdict);
                }
                case 10 -> {
                    int[] r = executeRollback("", 30, 40, player.getLocation());
                    player.sendMessage("§a✔ اكتمل Rollback: استعادة §b" + r[0] + " §aبلوكة وحماية §e" + r[1] + " §aصندوق.");
                }
                case 12 -> openFree3DEditorGui(player);
                case 14 -> openWantedPlayersGui(player);
                case 16 -> {
                    boolean next = !getConfig().getBoolean("ronan.follow_nearest_player", false);
                    getConfig().set("ronan.follow_nearest_player", next);
                    saveConfig();
                    player.sendMessage("§9§l[RONAN] §eوضع المرافقة التلقائية: " + (next ? "§aمفعّل" : "§cمتوقف (وضع الدورية)"));
                }
                case 22 -> openServerControlGui(player);
            }
            return;
        }

        if (title.equals("§b§lرادار اللاعبين والعدالة")) {
            if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
                String raw = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                String targetName = raw.split("\s+")[0];
                openSinglePlayerActionsGui(player, targetName);
            }
            return;
        }

        if (title.startsWith("§eإدارة اللاعب: ")) {
            player.closeInventory();
            String targetName = selectedTargetAdmin.get(player.getName());
            if (targetName == null) return;
            Player target = Bukkit.getPlayerExact(targetName);
            switch (slot) {
                case 10 -> { if (target != null) player.teleport(target.getLocation()); }
                case 11 -> { if (target != null) sentencePlayer(target, "JAIL", 10, "سجن إداري"); }
                case 12 -> { if (target != null) sentencePlayer(target, "EXILE", 10, "نفي إداري"); }
                case 14 -> releasePlayer(targetName, player);
                case 15 -> {
                    if (target != null) {
                        navigateRonanTo(target);
                        player.sendMessage("§6✔ تم توجيه RONAN لمراقبة " + target.getName());
                    }
                }
                case 16 -> {
                    InvestigationCase c = generateInvestigationCase(targetName);
                    player.sendMessage("§6§l[" + c.id + "] §e" + c.targetName + " §7| اشتباه: §c" + c.riskScore + "% §7| تكسير: " + c.breaks + " | " + c.verdict);
                }
            }
            return;
        }

        if (title.equals("§2§lمحرر البناء الحر 3D")) {
            player.closeInventory();
            BuilderSession sess = getSession(player);
            Location loc = player.getLocation().getBlock().getLocation();
            switch (slot) {
                case 10 -> { sess.pos1 = loc; player.sendMessage("§a✔ تم تعيين Pos1 عند (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")"); }
                case 11 -> { sess.pos2 = loc; player.sendMessage("§b✔ تم تعيين Pos2 عند (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")"); }
                case 12 -> buildGeometricShapeInSelection(player, "sphere", Material.SMOOTH_QUARTZ, false);
                case 13 -> buildGeometricShapeInSelection(player, "dome", Material.GLASS, true);
                case 14 -> buildGeometricShapeInSelection(player, "pyramid", Material.GOLD_BLOCK, false);
                case 15 -> buildGeometricShapeInSelection(player, "walls", Material.STONE_BRICKS, false);
                case 16 -> {
                    List<BlockSnapshot> batch = sess.undoStack.pollFirst();
                    if (batch != null) {
                        int restored = 0;
                        for (BlockSnapshot snapshot : batch) {
                            if (!snapshot.worldName().equals(player.getWorld().getName())) continue;
                            int cx = snapshot.x() >> 4, cz = snapshot.z() >> 4;
                            if (!player.getWorld().isChunkLoaded(cx, cz)) continue;
                            Block target = player.getWorld().getBlockAt(snapshot.x(), snapshot.y(), snapshot.z());
                            if (target.getState() instanceof TileState || PROTECTED_BLOCKS.contains(target.getType())) continue;
                            try { target.setBlockData(Bukkit.createBlockData(snapshot.blockData()), false); restored++; }
                            catch (IllegalArgumentException ignored) { }
                        }
                        player.sendMessage("§a✔ تمت استعادة " + restored + " بلوكة من أصل " + batch.size() + ".");
                    } else player.sendMessage("§eلا يوجد بناء للتراجع عنه.");
                }
            }
            return;
        }

        if (title.equals("§3§lالتحكم بالسيرفر والتنقل")) {
            player.closeInventory();
            World w = player.getWorld();
            switch (slot) {
                case 10 -> player.teleport(w.getSpawnLocation());
                case 11 -> player.teleport(ronanEntity != null && ronanEntity.isValid() ? ronanEntity.getLocation() : w.getSpawnLocation());
                case 12 -> player.sendMessage("§eالعالم مفتوح ولا توجد عاصمة أو حدود ثابتة.");
                case 14 -> player.sendMessage(ronanEntity != null && ronanEntity.isValid() ? "§aRONAN NPC يعمل ويتحرك." : "§cRONAN NPC غير متاح. تحقق من تثبيت Citizens.");
                case 15 -> { w.setTime(1000L); w.setStorm(false); player.sendMessage("§a✔ تم ضبط الوقت نهاراً والطقس صحو."); }
                case 16 -> {
                    int removed = 0;
                    for (Entity e : w.getEntities()) {
                        if (e instanceof Monster) { e.remove(); removed++; }
                    }
                    player.sendMessage("§a✔ تم تنظيف " + removed + " من الوحوش المعادية.");
                }
            }
        }
    }

    // ============================================================================
    // 5. أحداث اللاعبين والعالم + المحرك المستمر
    // ============================================================================
    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        if (title.startsWith("§6§l") || title.startsWith("§b§l") || title.startsWith("§eإدارة اللاعب:")
                || title.startsWith("§2§l") || title.startsWith("§3§l") || title.startsWith("§4§l")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!joined.isOnline()) return;
            initializePlayerSafe(joined, true);
            Sentence sentence = activeSentences.get(joined.getName());
            if (sentence != null && sentence.untilSec() > nowSec() && !isAdmin(joined)) {
                Location jail = new Location(joined.getWorld(), getConfig().getDouble("jail.x", 0.5),
                        getConfig().getDouble("jail.y", 100.0), getConfig().getDouble("jail.z", 0.5));
                joined.teleport(jail);
                joined.sendMessage("§cلا تزال عقوبتك سارية. الوقت المتبقي: " + (sentence.untilSec() - nowSec()) + " ثانية.");
            } else if (sentence == null && playerEscrowVault.containsKey(joined.getName())) {
                restoreFromEscrow(joined);
            }
        }, 20L);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null) return;

        if (item.getType() == Material.COMPASS && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            triggerCompassMenuForPlayer(player);
            return;
        }

        if (isAdmin(player) && item.getType() == Material.WOODEN_AXE && event.getClickedBlock() != null) {
            event.setCancelled(true);
            BuilderSession sess = getSession(player);
            Location loc = event.getClickedBlock().getLocation();
            if (event.getAction() == Action.LEFT_CLICK_BLOCK || sess.pos1 == null) {
                sess.pos1 = loc;
                player.sendMessage("§d§l[محرر البناء] §aPos1: §b(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
            } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                sess.pos2 = loc;
                player.sendMessage("§d§l[محرر البناء] §aPos2: §b(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
            }
        }
    }

    @EventHandler
    public void onPlayerSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player p = event.getPlayer();
        long nowT = Bukkit.getCurrentTick();
        long prev = lastSneakTick.getOrDefault(p.getName(), -100L);
        lastSneakTick.put(p.getName(), nowT);
        if (nowT - prev <= 20) {
            ensurePlayerCompass(p);
            triggerCompassMenuForPlayer(p);
        }
    }

    @EventHandler
    public void onAsyncChat(AsyncPlayerChatEvent event) {
        Player p = event.getPlayer();
        String mode = pendingChatInput.remove(p.getName());
        if ("SMART_BUILD".equals(mode)) {
            event.setCancelled(true);
            String prompt = event.getMessage();
            Bukkit.getScheduler().runTask(this, () -> buildSmartStructure(p, prompt));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();
        Material mat = event.getBlock().getType();

        if (!isAdmin(player)) {
            if (activeSentences.containsKey(player.getName()) || breakLockedPlayers.getOrDefault(player.getName(), 0L) > nowSec()) {
                event.setCancelled(true);
                player.sendMessage("§c§l[RONAN] §eالتكسير معطّل لديك حالياً بسبب عقوبة نشطة!");
                return;
            }
        }

        recordBlockAudit(player.getName(), "BREAK", mat, loc);
        awardXp(player, 1);

        if (!isAdmin(player)) {
            long nowT = Bukkit.getCurrentTick();
            List<Long> list = recentActionTicks.computeIfAbsent(player.getName(), k -> new ArrayList<>());
            list.removeIf(t -> nowT - t > 200L);
            list.add(nowT);
            int limit = getConfig().getInt("ronan.suspicious_actions_per_10s", 35);
            if (list.size() >= limit) {
                list.clear();
                applyGraduatedDiscipline(player, "كثافة تكسير غير طبيعية (" + limit + " بلوكة / 10ث)", loc);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();
        Material mat = event.getBlock().getType();

        if (!isAdmin(player)) {
            if (activeSentences.containsKey(player.getName()) || breakLockedPlayers.getOrDefault(player.getName(), 0L) > nowSec()) {
                event.setCancelled(true);
                player.sendMessage("§c§l[RONAN] §eالبناء معطّل لديك حالياً بسبب عقوبة نشطة!");
                return;
            }
        }

        recordBlockAudit(player.getName(), "PLACE", mat, loc);
        awardXp(player, 2);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player victim) {
            lastDamageOrPearlTick.put(victim.getName(), (long) Bukkit.getCurrentTick());
        }
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) return;
        if (!(byEntity.getDamager() instanceof Player attacker)) return;

        Entity victim = event.getEntity();
        if (ronanEntity != null && victim.getUniqueId().equals(ronanEntity.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage("§c§l[RONAN] §eممنوع الاعتداء على الحارس RONAN!");
            applyGraduatedDiscipline(attacker, "اعتداء على الحارس RONAN", victim.getLocation());
            return;
        }
        if (victim instanceof Player vp) {
            recordSecurityEvent(attacker.getName(), "COMBAT", "هجوم PvP على " + vp.getName(), vp.getLocation());
            if (getConfig().getBoolean("ronan.safe_spawn_pvp", true) && !isAdmin(attacker)) {
                Location spawn = vp.getWorld().getSpawnLocation();
                if (vp.getLocation().distanceSquared(spawn) <= getConfig().getDouble("ronan.safe_spawn_radius", 12.0) * getConfig().getDouble("ronan.safe_spawn_radius", 12.0)) {
                    event.setCancelled(true);
                    attacker.sendMessage("§e§l[منطقة آمنة] §fالقتال ممنوع قرب نقطة ظهور العالم.");
                    applyGraduatedDiscipline(attacker, "محاولة اعتداء PvP في منطقة الحماية", attacker.getLocation());
                }
            }
            return;
        }

        if (getConfig().getBoolean("ronan.npc_protection_enabled", true) && !isAdmin(attacker)) {
            if (victim.getScoreboardTags().contains("royal_sentinel")) {
                event.setCancelled(true);
                attacker.sendMessage("§c§l[RONAN] §eممنوع الاعتداء على الحارس RONAN!");
                applyGraduatedDiscipline(attacker, "اعتداء على حارس أو مواطن", victim.getLocation());
            }
        }
    }

    private boolean isMovementExempt(Player player) {
        if (player.isFlying() || player.isGliding() || player.isInsideVehicle() || player.isSwimming()) return true;
        return player.getActivePotionEffects().stream().anyMatch(effect -> {
            String key = effect.getType().getKey().getKey();
            return key.equals("speed") || key.equals("dolphins_grace") || key.equals("levitation");
        });
    }

    private void startMainEngineLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tickCounter += 10;
                long tSec = nowSec();
                if (tickCounter % 600 == 0) savePersistentData();
                if (tickCounter % 100 == 0) for (Player online : Bukkit.getOnlinePlayers()) updatePlayerDisplayName(online);

                for (Map.Entry<String, EscrowEntry> e : new ArrayList<>(playerEscrowVault.entrySet())) {
                    if (tSec >= e.getValue().untilSec()) {
                        Player p = Bukkit.getPlayerExact(e.getKey());
                        if (p != null) restoreFromEscrow(p);
                    }
                }

                for (Player player : Bukkit.getOnlinePlayers()) {
                    Location loc = player.getLocation();

                    if (activeSentences.containsKey(player.getName()) && !isAdmin(player)) {
                        Sentence s = activeSentences.get(player.getName());
                        if (tSec >= s.untilSec()) {
                            releasePlayer(player.getName(), null);
                            continue;
                        }
                        long rem = s.untilSec() - tSec;
                        if ("JAIL".equals(s.type())) {
                            double jx = getConfig().getDouble("jail.x", 0.5), jy = getConfig().getDouble("jail.y", 100.0), jz = getConfig().getDouble("jail.z", 0.5);
                            if (Math.hypot(loc.getX() - jx, loc.getZ() - jz) > getConfig().getDouble("jail.radius", 6)) {
                                player.teleport(new Location(player.getWorld(), jx, jy, jz));
                            }
                            player.sendActionBar("§4§l[سجن RONAN] §eمتبقي: §c" + rem + " ثانية");
                        } else if ("EXILE".equals(s.type())) {
                            Location exile = new Location(player.getWorld(), getConfig().getDouble("exile.x", 12000), getConfig().getDouble("exile.y", 90), getConfig().getDouble("exile.z", 12000));
                            if (loc.distanceSquared(exile) > 100.0) player.teleport(exile);
                            player.sendActionBar("§4§l[إبعاد RONAN] §eمتبقي: §c" + rem + " ثانية");
                        }
                        continue;
                    }

                    if (frozenPlayers.containsKey(player.getName()) && !isAdmin(player)) {
                        FrozenState f = frozenPlayers.get(player.getName());
                        if (tSec >= f.untilSec()) {
                            frozenPlayers.remove(player.getName());
                            player.sendMessage("§a✔ انتهت مدة التجميد المؤقت.");
                        } else {
                            player.teleport(f.loc());
                            player.sendActionBar("§c§l[مجمد بأمر RONAN] §eمتبقي " + (f.untilSec() - tSec) + " ثانية");
                            continue;
                        }
                    }

                    if (getConfig().getBoolean("ronan.item_scanner_enabled", true) && tickCounter % 20 == 0) {
                        PlayerInventory inv = player.getInventory();
                        for (int i = 0; i < inv.getSize(); i++) {
                            ItemStack it = inv.getItem(i);
                            if (it != null && BANNED_ITEMS.contains(it.getType())) {
                                String badName = it.getType().name().toLowerCase();
                                recordSecurityEvent(player.getName(), "BANNED_ITEM", "رصد مادة محظورة: " + badName, loc);
                                if (isAdmin(player)) {
                                    alertAdmins("§e[رادار RONAN] §cرُصدت مادة محظورة لدى الأدمن " + player.getName() + ": " + badName);
                                } else {
                                    inv.setItem(i, null);
                                    player.sendMessage("§c§l[رادار RONAN] §eتم سحب مادة محظورة: §b" + badName);
                                    applyGraduatedDiscipline(player, "حيازة مادة محظورة (" + badName + ")", loc);
                                }
                            }
                        }
                    }

                    if (getConfig().getBoolean("ronan.speed_radar_enabled", true)) {
                        boolean recentHit = Bukkit.getCurrentTick() - lastDamageOrPearlTick.getOrDefault(player.getName(), -200L) <= 60;
                        boolean movementExempt = isMovementExempt(player);
                        double horizSpeed = Math.hypot(player.getVelocity().getX(), player.getVelocity().getZ());
                        if (!recentHit && !movementExempt && horizSpeed > 1.55) {
                            int streak = highSpeedStreak.getOrDefault(player.getName(), 0) + 1;
                            highSpeedStreak.put(player.getName(), streak);
                            if (streak >= 3) {
                                highSpeedStreak.put(player.getName(), 0);
                                String detail = String.format("سرعة حركة غير طبيعية (%.2f)", horizSpeed);
                                if (isAdmin(player)) {
                                    recordSecurityEvent(player.getName(), "SPEED_REVIEW", detail, loc);
                                    alertAdmins("§e[مراقبة RONAN] §cتم تسجيل حركة سريعة للأدمن " + player.getName() + " للمراجعة.");
                                } else applyGraduatedDiscipline(player, detail, loc);
                            }
                        } else {
                            highSpeedStreak.put(player.getName(), 0);
                        }
                    }
                }

                if (getConfig().getBoolean("ronan.enabled", true)) updateRonanAi();

            }
        }.runTaskTimer(this, 20L, 10L);
    }

    // ============================================================================
    // 6. أوامر /ronan في الدردشة والكونسول
    // ============================================================================
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Use /ronan in-game.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("open") || args[0].equalsIgnoreCase("menu")) {
            ensurePlayerCompass(player);
            triggerCompassMenuForPlayer(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("uuid")) {
            player.sendMessage("§7UUID: §f" + player.getUniqueId());
            return true;
        }
        if (sub.equals("rank")) {
            RankDefinition rank = getPlayerRank(player);
            player.sendMessage("§6§l[رتبتك] §f" + rank.color() + rank.title() + " §7| المستوى " + rank.number() + "/20 §7| XP: §b" + getXp(player));
            player.sendMessage("§7عدد الرتب: §e" + RANKS.size() + " §7| مرات القبض: §6" + hunterCaptures.getOrDefault(player.getUniqueId().toString(), 0));
            return true;
        }
        if (sub.equals("ranks")) {
            player.sendMessage("§6§l[سُلّم رتب RONAN] §7عدد الرتب: §e" + RANKS.size());
            for (RankDefinition definition : RANKS) {
                String requirement = definition.number() == 20 ? "UUID الإمبراطور" :
                        definition.number() == 19 ? "صلاحية ronan.admin" :
                        definition.number() == 9 ? "صلاحية ronan.hunter" : definition.xpRequired() + " XP";
                player.sendMessage("§7" + definition.number() + ". " + definition.color() + "[" + definition.title() + "] §8— §f" + requirement);
            }
            return true;
        }
        if (sub.equals("wanted")) {
            player.sendMessage("§4§l[المطلوبون] §7عدد المطلوبين: §c" + wantedPlayers.size());
            for (Map.Entry<String, Long> entry : wantedPlayers.entrySet()) {
                String wantedName = entry.getKey();
                if (entry.getValue() <= nowSec()) continue;
                boolean online = Bukkit.getPlayerExact(wantedName) != null;
                player.sendMessage("§c- " + wantedName + " §7| قيمة المطاردة: §e" + wantedBounties.getOrDefault(wantedName, 1) + (online ? " §a[متصل]" : " §8[غير متصل]"));
            }
            return true;
        }
        if (sub.equals("capture")) {
            if (args.length < 2) { player.sendMessage("§eالاستخدام: /ronan capture <اسم اللاعب>"); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { player.sendMessage("§cاللاعب غير متصل."); return true; }
            captureWantedPlayer(player, target);
            return true;
        }
        if (!isAdmin(player)) {
            player.sendMessage("§cهذا الأمر مخصص للأدمن الإمبراطوري فقط.");
            return true;
        }

        switch (sub) {
            case "admin" -> {
                if (!isAdmin(player)) {
                    player.sendMessage("§cلا يمكن ترقية نفسك. امنح اللاعب صلاحية ronan.admin أو OP من كونسول السيرفر.");
                    return true;
                }
                ensurePlayerCompass(player);
                triggerCompassMenuForPlayer(player);
            }
            case "autobuild" -> {
                if (args.length < 2) { player.sendMessage("§eالاستخدام: /ronan autobuild <وصف المبنى>"); return true; }
                architectEngine.autoBuildFromInternet(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
            }
            case "search" -> {
                if (args.length < 2) { player.sendMessage("§eالاستخدام: /ronan search <اسم المبنى>"); return true; }
                architectEngine.searchOnline(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
            }
            case "fetch" -> {
                if (args.length < 2) { player.sendMessage("§eالاستخدام: /ronan fetch <ModrinthProjectID>"); return true; }
                architectEngine.fetchModrinthProject(player, args[1]);
            }
            case "import" -> {
                if (args.length < 2) { player.sendMessage("§eالاستخدام: /ronan import <رابط HTTPS مباشر لملف .schem أو ZIP>"); return true; }
                architectEngine.importDirectUrl(player, args[1]);
            }
            case "schematics" -> architectEngine.listSchematics(player);
            case "buildfile" -> {
                if (proceduralBuildRunning) { player.sendMessage("§eأوقف أو انتظر البناء الهندسي الحالي قبل بدء مخطط خارجي."); return true; }
                if (args.length < 2) { player.sendMessage("§eالاستخدام: /ronan buildfile <filename> [--replace CONFIRM]"); return true; }
                boolean replace = Arrays.stream(args).anyMatch(a -> a.equalsIgnoreCase("--replace"));
                if (replace && !getConfig().getBoolean("architect.allow_replace_mode", false)) {
                    player.sendMessage("§cوضع الاستبدال معطّل افتراضياً. فعّل architect.allow_replace_mode بعد نسخة احتياطية إذا كنت تحتاجه.");
                    return true;
                }
                boolean confirmed = Arrays.stream(args).anyMatch(a -> a.equalsIgnoreCase("CONFIRM"));
                if (replace && !confirmed) {
                    player.sendMessage("§cهذا الوضع يستبدل البلوكات العادية. أعد الأمر مع CONFIRM بعد أخذ نسخة احتياطية.");
                    return true;
                }
                architectEngine.enqueueBuild(player, args[1], replace);
            }
            case "buildstatus" -> architectEngine.showBuildStatus(player);
            case "pausebuild" -> architectEngine.pauseBuild(player);
            case "resumebuild" -> architectEngine.resumeBuild(player);
            case "undo" -> architectEngine.undoLastBuild(player);
            case "brain" -> runSmartBrainAnalysis(player);
            case "keys" -> {
                player.sendMessage("§6§l[مفاتيح OpenAI في RONAN v17.0]");
                player.sendMessage("§eالمفتاح الأول: §a" + maskKey("RONAN_OPENAI_PRIMARY_KEY"));
                player.sendMessage("§eالمفتاح الثاني: §a" + maskKey("RONAN_OPENAI_SECONDARY_KEY"));
                player.sendMessage("§eالنشط حالياً: §b" + getActiveKeyLabel());
            }
            case "switchkey" -> {
                int cur = getConfig().getInt("ai.active_key_index", 1) == 2 ? 2 : 1;
                int next = cur == 1 ? 2 : 1;
                if (!isApiKeyConfigured(next)) {
                    player.sendMessage("§cلم يتم إعداد المفتاح البديل في متغير البيئة " + (next == 1 ? "RONAN_OPENAI_PRIMARY_KEY" : "RONAN_OPENAI_SECONDARY_KEY") + ". لم يتم التبديل.");
                    return true;
                }
                getConfig().set("ai.active_key_index", next);
                saveConfig();
                player.sendMessage("§a✔ تم التبديل إلى: §6" + getActiveKeyLabel());
            }
            case "build" -> {
                if (args.length < 2) {
                    player.sendMessage("§eمثال: §f/ronan build قصر رخام 15");
                    return true;
                }
                String desc = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                buildSmartStructure(player, desc);
            }
            case "investigate" -> {
                if (args.length < 2) return true;
                InvestigationCase c = generateInvestigationCase(args[1]);
                player.sendMessage("§6§l[" + c.id + "] §e" + c.targetName + " §7| اشتباه: §c" + c.riskScore + "% §7| " + c.verdict);
            }
            case "rollback" -> {
                if (args.length < 2) {
                    player.sendMessage("§eالاستخدام: /ronan rollback <اسم اللاعب> [الدقائق 1-10080]");
                    return true;
                }
                int mins = 30;
                if (args.length >= 3) {
                    try {
                        mins = Math.max(1, Math.min(10_080, Integer.parseInt(args[2])));
                    } catch (NumberFormatException ex) {
                        player.sendMessage("§cقيمة الدقائق غير صالحة. استخدم رقماً بين 1 و10080.");
                        return true;
                    }
                }
                int[] r = executeRollback(args[1], mins, 0, player.getLocation());
                player.sendMessage("§a✔ Rollback: استعادة §b" + r[0] + " §aبلوكة وحماية §e" + r[1] + " §aصندوق.");
            }
            default -> player.sendMessage("§eالأوامر: §f/ronan open | uuid | rank | ranks | wanted | capture <player> | build | autobuild | search | fetch | import | schematics | buildfile | buildstatus | pausebuild | resumebuild | undo | brain | keys | switchkey | investigate | rollback");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("open", "uuid", "rank", "ranks", "wanted", "capture", "build", "autobuild", "search", "fetch", "import", "schematics", "buildfile", "buildstatus", "pausebuild", "resumebuild", "undo", "brain", "keys", "switchkey", "investigate", "rollback", "admin");
        }
        return List.of();
    }
}

