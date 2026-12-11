package com.royalempire.ronan.storage;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Atomic, non-blocking storage engine for ronan-data.yml.
 * Snapshots Bukkit ItemStacks safely on the main thread, then writes to a temp
 * file and atomically swaps it on a Java 25 Virtual Thread.
 */
public final class PersistentStorage {

    public record SavedItem(ItemStack stack) {
        public SavedItem {
            stack = stack.clone();
        }
    }

    public record EscrowEntry(List<SavedItem> items, long untilSec) {}

    public record Sentence(String type, long untilSec, String reason, Location returnLoc) {}

    private record PersistenceSnapshot(
            Map<String, Integer> strikes,
            Map<String, Long> wantedPlayers,
            Map<String, Integer> wantedBounties,
            Map<String, Integer> hunterCaptures,
            Map<String, SerializedSentence> sentences,
            Map<String, SerializedEscrow> escrow
    ) {}

    private record SerializedSentence(String type, long untilSec, String reason, String world, double x, double y, double z) {}

    private record SerializedEscrow(long untilSec, List<Map<String, Object>> items) {}

    private final JavaPlugin plugin;
    private final ExecutorService virtualExecutor;
    private final Path dataFile;
    private final AtomicBoolean writeInFlight = new AtomicBoolean(false);
    private final Object fileLock = new Object();

    public PersistentStorage(JavaPlugin plugin, ExecutorService virtualExecutor) {
        this.plugin = plugin;
        this.virtualExecutor = virtualExecutor;
        this.dataFile = plugin.getDataFolder().toPath().resolve("ronan-data.yml");
    }

    public static String encodeKey(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    public static String decodeKey(String value) {
        try {
            return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return value;
        }
    }

    public void loadAll(
            Map<String, Integer> playerStrikes,
            Map<String, Long> wantedPlayers,
            Map<String, Integer> wantedBounties,
            Map<String, Integer> hunterCaptures,
            Map<String, Sentence> activeSentences,
            Map<String, EscrowEntry> playerEscrowVault
    ) {
        try {
            Files.createDirectories(dataFile.getParent());
            if (!Files.exists(dataFile)) {
                Files.createFile(dataFile);
            }
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not initialize ronan-data.yml: " + ex.getMessage());
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile.toFile());
        long nowSec = System.currentTimeMillis() / 1000L;

        ConfigurationSection strikeSec = yaml.getConfigurationSection("strikes");
        if (strikeSec != null) {
            for (String key : strikeSec.getKeys(false)) {
                playerStrikes.put(decodeKey(key), yaml.getInt("strikes." + key));
            }
        }

        ConfigurationSection wantedSec = yaml.getConfigurationSection("wanted");
        if (wantedSec != null) {
            for (String encoded : wantedSec.getKeys(false)) {
                String key = decodeKey(encoded).toLowerCase(Locale.ROOT);
                long until = yaml.getLong("wanted." + encoded + ".until");
                if (until > nowSec) {
                    wantedPlayers.put(key, until);
                    wantedBounties.put(key, yaml.getInt("wanted." + encoded + ".bounty", 1));
                }
            }
        }

        ConfigurationSection capturesSec = yaml.getConfigurationSection("hunter_captures");
        if (capturesSec != null) {
            for (String key : capturesSec.getKeys(false)) {
                hunterCaptures.put(key, yaml.getInt("hunter_captures." + key));
            }
        }

        ConfigurationSection sentSec = yaml.getConfigurationSection("sentences");
        if (sentSec != null) {
            for (String encoded : sentSec.getKeys(false)) {
                String name = decodeKey(encoded);
                String path = "sentences." + encoded + ".";
                long until = yaml.getLong(path + "until");
                String type = yaml.getString(path + "type", "JAIL");
                String reason = yaml.getString(path + "reason", "مخالفة");
                String worldName = yaml.getString(path + "world", "");
                World world = Bukkit.getWorld(worldName);
                Location returnLoc = world == null ? null : new Location(world,
                        yaml.getDouble(path + "x"),
                        yaml.getDouble(path + "y"),
                        yaml.getDouble(path + "z"));
                if (until > nowSec) {
                    activeSentences.put(name, new Sentence(type, until, reason, returnLoc));
                }
            }
        }

        ConfigurationSection escrowSec = yaml.getConfigurationSection("escrow");
        if (escrowSec != null) {
            for (String encoded : escrowSec.getKeys(false)) {
                String name = decodeKey(encoded);
                String path = "escrow." + encoded + ".";
                long until = yaml.getLong(path + "until");
                List<SavedItem> items = new ArrayList<>();
                for (Map<?, ?> raw : yaml.getMapList(path + "items")) {
                    try {
                        Map<String, Object> serialized = new HashMap<>();
                        raw.forEach((k, v) -> serialized.put(String.valueOf(k), v));
                        items.add(new SavedItem(ItemStack.deserialize(serialized)));
                    } catch (RuntimeException ex) {
                        plugin.getLogger().warning("Skipped invalid escrow item for " + name + ": " + ex.getMessage());
                    }
                }
                if (!items.isEmpty()) {
                    playerEscrowVault.put(name, new EscrowEntry(items, until));
                }
            }
        }
    }

    public void saveAsync(
            Map<String, Integer> playerStrikes,
            Map<String, Long> wantedPlayers,
            Map<String, Integer> wantedBounties,
            Map<String, Integer> hunterCaptures,
            Map<String, Sentence> activeSentences,
            Map<String, EscrowEntry> playerEscrowVault
    ) {
        PersistenceSnapshot snapshot = captureSnapshot(
                playerStrikes, wantedPlayers, wantedBounties, hunterCaptures, activeSentences, playerEscrowVault);
        if (!writeInFlight.compareAndSet(false, true)) {
            return;
        }
        virtualExecutor.execute(() -> {
            try {
                writeSnapshotToDisk(snapshot);
            } finally {
                writeInFlight.set(false);
            }
        });
    }

    public void saveBlocking(
            Map<String, Integer> playerStrikes,
            Map<String, Long> wantedPlayers,
            Map<String, Integer> wantedBounties,
            Map<String, Integer> hunterCaptures,
            Map<String, Sentence> activeSentences,
            Map<String, EscrowEntry> playerEscrowVault
    ) {
        PersistenceSnapshot snapshot = captureSnapshot(
                playerStrikes, wantedPlayers, wantedBounties, hunterCaptures, activeSentences, playerEscrowVault);
        writeSnapshotToDisk(snapshot);
    }

    private PersistenceSnapshot captureSnapshot(
            Map<String, Integer> playerStrikes,
            Map<String, Long> wantedPlayers,
            Map<String, Integer> wantedBounties,
            Map<String, Integer> hunterCaptures,
            Map<String, Sentence> activeSentences,
            Map<String, EscrowEntry> playerEscrowVault
    ) {
        Map<String, Integer> strikesCopy = new HashMap<>(playerStrikes);
        Map<String, Long> wantedCopy = new HashMap<>(wantedPlayers);
        Map<String, Integer> bountiesCopy = new HashMap<>(wantedBounties);
        Map<String, Integer> capturesCopy = new HashMap<>(hunterCaptures);

        Map<String, SerializedSentence> sentencesCopy = new HashMap<>();
        for (Map.Entry<String, Sentence> entry : activeSentences.entrySet()) {
            Sentence s = entry.getValue();
            Location loc = s.returnLoc();
            String worldName = loc != null && loc.getWorld() != null ? loc.getWorld().getName() : "";
            double x = loc != null ? loc.getX() : 0.0;
            double y = loc != null ? loc.getY() : 64.0;
            double z = loc != null ? loc.getZ() : 0.0;
            sentencesCopy.put(entry.getKey(), new SerializedSentence(s.type(), s.untilSec(), s.reason(), worldName, x, y, z));
        }

        Map<String, SerializedEscrow> escrowCopy = new HashMap<>();
        for (Map.Entry<String, EscrowEntry> entry : playerEscrowVault.entrySet()) {
            List<Map<String, Object>> serializedItems = entry.getValue().items().stream()
                    .map(item -> item.stack().serialize())
                    .toList();
            escrowCopy.put(entry.getKey(), new SerializedEscrow(entry.getValue().untilSec(), serializedItems));
        }

        return new PersistenceSnapshot(strikesCopy, wantedCopy, bountiesCopy, capturesCopy, sentencesCopy, escrowCopy);
    }

    private void writeSnapshotToDisk(PersistenceSnapshot snapshot) {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, Integer> entry : snapshot.strikes().entrySet()) {
            yaml.set("strikes." + encodeKey(entry.getKey()), entry.getValue());
        }
        for (Map.Entry<String, Long> entry : snapshot.wantedPlayers().entrySet()) {
            String encoded = encodeKey(entry.getKey());
            yaml.set("wanted." + encoded + ".until", entry.getValue());
            yaml.set("wanted." + encoded + ".bounty", snapshot.wantedBounties().getOrDefault(entry.getKey(), 1));
        }
        for (Map.Entry<String, Integer> entry : snapshot.hunterCaptures().entrySet()) {
            yaml.set("hunter_captures." + entry.getKey(), entry.getValue());
        }
        for (Map.Entry<String, SerializedSentence> entry : snapshot.sentences().entrySet()) {
            String path = "sentences." + encodeKey(entry.getKey()) + ".";
            SerializedSentence s = entry.getValue();
            yaml.set(path + "type", s.type());
            yaml.set(path + "until", s.untilSec());
            yaml.set(path + "reason", s.reason());
            if (!s.world().isEmpty()) {
                yaml.set(path + "world", s.world());
                yaml.set(path + "x", s.x());
                yaml.set(path + "y", s.y());
                yaml.set(path + "z", s.z());
            }
        }
        for (Map.Entry<String, SerializedEscrow> entry : snapshot.escrow().entrySet()) {
            String encoded = encodeKey(entry.getKey());
            yaml.set("escrow." + encoded + ".until", entry.getValue().untilSec());
            yaml.set("escrow." + encoded + ".items", entry.getValue().items());
        }

        StringWriter writer = new StringWriter();
        try {
            writer.write(yaml.saveToString());
        } catch (RuntimeException ex) {
            plugin.getLogger().severe("Failed to serialize ronan-data.yml: " + ex.getMessage());
            return;
        }

        synchronized (fileLock) {
            try {
                Files.createDirectories(dataFile.getParent());
                Path tmp = dataFile.resolveSibling("ronan-data.yml.tmp");
                Files.writeString(tmp, writer.toString(), StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(tmp, dataFile, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                plugin.getLogger().severe("Could not save ronan-data.yml atomically: " + ex.getMessage());
            }
        }
    }
}
