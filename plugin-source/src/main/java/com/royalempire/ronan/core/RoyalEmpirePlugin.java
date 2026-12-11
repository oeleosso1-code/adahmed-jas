package com.royalempire.ronan.core;

import com.royalempire.ronan.architect.ArchitectEngine;
import com.royalempire.ronan.gui.CompassMenuManager;
import com.royalempire.ronan.justice.JusticeManager;
import com.royalempire.ronan.justice.RankManager;
import com.royalempire.ronan.npc.RonanNpcManager;
import com.royalempire.ronan.security.SecurityGuard;
import com.royalempire.ronan.security.SecurityMonitor;
import com.royalempire.ronan.storage.PersistentStorage;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Royal Empire RONAN v18.0 — Modular PaperMC 26.3 / Java 25 Main Entrypoint.
 * Wires Virtual Threads, SecurityGuard, PersistentStorage, RankManager,
 * JusticeManager, RonanNpcManager, ArchitectEngine, CompassMenuManager, and SecurityMonitor.
 */
public final class RoyalEmpirePlugin extends JavaPlugin {

    private ExecutorService virtualExecutor;
    private RonanConfig ronanConfig;
    private SecurityGuard securityGuard;
    private PersistentStorage persistentStorage;
    private RankManager rankManager;
    private JusticeManager justiceManager;
    private RonanNpcManager npcManager;
    private ArchitectEngine architectEngine;
    private CompassMenuManager compassMenus;
    private SecurityMonitor securityMonitor;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();
        this.ronanConfig = new RonanConfig(this);
        this.securityGuard = new SecurityGuard(this, ronanConfig);
        this.persistentStorage = new PersistentStorage(this, virtualExecutor);
        this.rankManager = new RankManager(ronanConfig, securityGuard);
        this.justiceManager = new JusticeManager(this, ronanConfig, securityGuard, rankManager, persistentStorage);
        this.justiceManager.loadState();

        this.npcManager = new RonanNpcManager(this, ronanConfig, justiceManager);
        this.architectEngine = new ArchitectEngine(this, ronanConfig, securityGuard, virtualExecutor);
        this.compassMenus = new CompassMenuManager(
                this, ronanConfig, securityGuard, rankManager, justiceManager, npcManager, architectEngine, virtualExecutor);
        this.securityMonitor = new SecurityMonitor(
                this, ronanConfig, securityGuard, rankManager, justiceManager, npcManager, architectEngine, compassMenus);

        architectEngine.enable();
        rankManager.ensureXpObjective();

        getServer().getPluginManager().registerEvents(compassMenus, this);
        getServer().getPluginManager().registerEvents(securityMonitor, this);

        PluginCommand cmd = getCommand("ronan");
        if (cmd != null) {
            CommandRouter router = new CommandRouter(
                    ronanConfig, securityGuard, rankManager, justiceManager, architectEngine, compassMenus);
            cmd.setExecutor(router);
            cmd.setTabCompleter(router);
        }

        securityMonitor.startRadarLoop();
        Bukkit.getScheduler().runTaskLater(this, npcManager::createNpc, 40L);

        for (Player online : Bukkit.getOnlinePlayers()) {
            securityMonitor.initializePlayer(online, true);
        }
        getLogger().info("Royal Empire RONAN v18.0 (Java 25 Virtual Threads • Multi-Layer AI Architect • Hardened Justice) enabled!");
    }

    @Override
    public void onDisable() {
        if (architectEngine != null) {
            architectEngine.shutdown();
        }
        if (justiceManager != null) {
            justiceManager.saveBlocking();
        }
        if (npcManager != null) {
            npcManager.destroyNpc();
        }
        if (virtualExecutor != null) {
            virtualExecutor.close();
        }
    }
}
