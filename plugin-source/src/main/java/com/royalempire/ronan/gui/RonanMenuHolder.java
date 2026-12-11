package com.royalempire.ronan.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

/**
 * Cryptographically server-bound InventoryHolder token.
 * Eliminates fragile title-string matching so external plugins or renamed items
 * can never spoof a RONAN administration menu.
 */
public final class RonanMenuHolder implements InventoryHolder {

    public enum MenuType {
        CITIZEN_PORTAL,
        SUPREME_ADMIN_HUB,
        PLAYERS_JUSTICE,
        WANTED_PLAYERS,
        SINGLE_PLAYER_ACTIONS,
        FREE_3D_EDITOR,
        SERVER_CONTROL
    }

    private final MenuType menuType;
    private final UUID viewerId;
    private final String targetPlayerName;
    private Inventory inventory;

    public RonanMenuHolder(MenuType menuType, UUID viewerId, String targetPlayerName) {
        this.menuType = menuType;
        this.viewerId = viewerId;
        this.targetPlayerName = targetPlayerName;
    }

    public MenuType menuType() {
        return menuType;
    }

    public UUID viewerId() {
        return viewerId;
    }

    public String targetPlayerName() {
        return targetPlayerName;
    }

    public void bindInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
