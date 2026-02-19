package com.ordersniper.handler;

import com.ordersniper.Ordersniper;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
// import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import java.util.List;

public class OrderAutomationHandler {

    // ---------------------------------------------------------------
    // CONFIGURATION — adjust these as needed
    // ---------------------------------------------------------------

    /** Slot index of the "Refresh" button in the ORDER LIST chest */
    private static final int REFRESH_BUTTON_SLOT = 49;

    /** How many ticks to wait between refresh clicks (1 tick = 50ms, 20 = 1s) */
    private static final int REFRESH_COOLDOWN_TICKS = 1;
    
    /** Only accept orders where the price per item is above this value */
    private static final double MIN_PRICE_THRESHOLD = 500.0;

    // ---------------------------------------------------------------

    private boolean enabled = false;

    // Tracks which "phase" of the automation we're in
    private enum Phase {
        IDLE,
        PHASE_1_REFRESH,   // Clicking refresh, reading slot 0
        PHASE_2_DEPOSIT,    // Depositing inventory into the new chest
        PHASE_1_CLICK,
        AWAIT_CONFIRM
    }

    private Phase phase = Phase.IDLE;
    private int tickCooldown = 0;

    public void toggle(Minecraft client) {
        enabled = !enabled;
        phase = Phase.IDLE;
        tickCooldown = 0;
        Ordersniper.LOGGER.info("OrderBot is now: " + (enabled ? "ENABLED" : "DISABLED"));

        // Send a chat message so the player knows the state
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal("[ORS] " + (enabled ? "§aEnabled" : "§cDisabled")), false);
        }
    }

    public void tick(Minecraft client) {
        if (!enabled || client.player == null) return;

        // Cooldown between actions
        if (tickCooldown > 0) {
            tickCooldown--;
            return;
        }

        switch (phase) {
            case IDLE -> {
                // Wait until a chest/container screen is open
                if (isContainerOpen(client)) {
                    _displayClientMessage(client, "Container detected, starting Phase 1.");
                    phase = Phase.PHASE_1_REFRESH;
                }
            }
            case PHASE_1_REFRESH -> handlePhase1(client);
            case PHASE_2_DEPOSIT -> handlePhase2(client);
            case PHASE_1_CLICK -> handlePhase1Click(client);
            case AWAIT_CONFIRM -> handleConfirm(client);
        }
    }

    @SuppressWarnings("null")
    private void handleConfirm(Minecraft client) {
        if (isContainerOpen(client) && client.player.containerMenu.getSlot(15).getItem().getItemName().contains(Component.literal("CONFIRM"))) {
            clickSlot(client, client.player.containerMenu, 15, ClickType.PICKUP);
            tickCooldown = 10;
            _displayClientMessage(client, "§aOrder completed!");
            phase = Phase.IDLE;
        } else {
            //* continue */
        }
    }

    // ------------------------------------------------------------------
    // Phase 1: Click refresh, read slot 0, check condition, click slot 0
    // ------------------------------------------------------------------
    private void handlePhase1(Minecraft minecraft) {
        if (!isContainerOpen(minecraft)) {
            _displayClientMessage(minecraft,"Container closed unexpectedly. Returning to IDLE.");
            phase = Phase.IDLE;
            return;
        }


        @SuppressWarnings("null")
        AbstractContainerMenu menu = minecraft.player.containerMenu;

        // 1. Click the refresh button
        clickSlot(minecraft, menu, REFRESH_BUTTON_SLOT, ClickType.PICKUP);

        // 2. Read the item at slot 0
        net.minecraft.world.item.ItemStack slotZeroItem = menu.getSlot(0).getItem();
        Ordersniper.LOGGER.info("Slot 0 item: {}", slotZeroItem);

        // Parse the price from the item's lore
        double price = parseOrderPrice(slotZeroItem);
        Ordersniper.LOGGER.info(String.valueOf(price));
        _displayClientMessage(minecraft, String.format("Parsed order price: %.2f", price));

        // Condition: item must exist and price must be above threshold
        boolean conditionMet = !slotZeroItem.isEmpty() && price >= MIN_PRICE_THRESHOLD;

        if (conditionMet) {
            _displayClientMessage(minecraft, "Condition met. Clicking slot 0 and waiting for new menu.");
            phase = Phase.PHASE_1_CLICK;
            tickCooldown = 5;
        } else {
            // Not ready yet — try again after cooldown
            tickCooldown = REFRESH_COOLDOWN_TICKS;
        }
    }


    // ------------------------------------------------------------------
    // PHASE 2: Move all player inventory items into the new chest
    // ------------------------------------------------------------------
    @SuppressWarnings("null")
    private void handlePhase2(Minecraft client) {
        // Wait for the new container screen to open
        // Check second slot to ensure new menu
        if (!isContainerOpen(client) || client.player.containerMenu.getSlot(1).hasItem()) {
            tickCooldown = 1;
            return;
        }

        AbstractContainerMenu menu = client.player.containerMenu;

        // Determine where player inventory slots start.
        // For a standard 3-row chest (ChestMenu): chest=27 slots, then player inventory.
        // For other sizes (e.g. 6-row = 54), this adjusts automatically.
        int chestSize = getChestSize(menu);

        for (int i = chestSize; i < menu.slots.size(); i++) {
            net.minecraft.world.item.ItemStack stack = menu.getSlot(i).getItem();
            if (!stack.isEmpty()) {
                // QUICK_MOVE = shift-click, moves item from player inv into chest
                clickSlot(client, menu, i, ClickType.QUICK_MOVE);
            }
        }

        // All slots empty — deposit complete, close the chest
        _displayClientMessage(client, "§aAll items deposited. Closing chest, waiting for confirmation menu...");
        client.player.closeContainer();
        //* Await Confirm */
        phase = Phase.AWAIT_CONFIRM;
    }

    @SuppressWarnings("null")
    private void handlePhase1Click(Minecraft client) {
        AbstractContainerMenu menu = client.player.containerMenu;
        clickSlot(client, menu, 0, ClickType.PICKUP);
        tickCooldown = 5;
        phase = Phase.PHASE_2_DEPOSIT;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    @SuppressWarnings("null")
    private void clickSlot(Minecraft minecraft, AbstractContainerMenu menu, int slotId, ClickType clickType) {
        minecraft.gameMode.handleInventoryMouseClick(
                menu.containerId,  // container sync ID
                slotId,            // slot index
                0,                 // mouse button (0 = left)
                clickType,         // PICKUP, QUICK_MOVE, SWAP, THROW, etc.
                minecraft.player   // the player
        );
    }


    /**
     * Returns true if a non-player container is currently open.
     */
    @SuppressWarnings("null")
    private boolean isContainerOpen(Minecraft minecraft) {
        AbstractContainerMenu menu = minecraft.player.containerMenu;
        // inventoryMenu is the player's default inventory — anything else is an external container
        return menu != null && menu != minecraft.player.inventoryMenu && menu.slots.size() >= 49;
    }

    /**
     * Returns the number of slots belonging to the chest (not the player inventory).
     * ChestMenu exposes getRowCount(); other menus fall back to 27.
     */
    private int getChestSize(AbstractContainerMenu menu) {
        if (menu instanceof ChestMenu chestMenu) {
            return chestMenu.getRowCount() * 9;
        }
        return 27; // fallback for other container types
    }

    /**
 * Reads the lore of an ItemStack and finds the price from a line like "$66 each".
 * Returns -1 if no price line is found.
 */
private double parseOrderPrice(ItemStack stack) {
    ItemLore lore = stack.get(DataComponents.LORE);
    if (lore == null) return -1;

    List<Component> lines = lore.lines();
    for (Component line : lines) {
        String text = line.getString(); // e.g. "$66 each"
        if (text.startsWith("$") && text.contains(" each")) {
            try {
                // Strip the "$" and everything from " each" onward
                String priceStr = text.substring(1, text.indexOf(" each"));
                int mult = 1;
                if (priceStr.endsWith("K")) {
                    mult = 1_000;
                    priceStr = priceStr.replace("K", "");
                } else if (priceStr.endsWith("M")) {
                    mult = 1_000_000;
                    priceStr = priceStr.replace("M", "");
                } else if (priceStr.endsWith("B")) {
                    mult = 1_000_000_000;
                    priceStr = priceStr.replace("B", "");
                }
                return Double.parseDouble(priceStr) * mult;
            } catch (NumberFormatException e) {
                Ordersniper.LOGGER.warn("Failed to parse price from lore line: {}", text);
            }
        }
    }
    return -1;
}

    private void _displayClientMessage(Minecraft client, String message) {
        if(client.player != null && message != null) {
            client.player.displayClientMessage(Component.literal("[ORS] " + message), false);
        }
    }

    
}