package com.ordersniper.handler;

import com.ordersniper.Ordersniper;
import com.ordersniper.config.OrsConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

public class OrderAutomationHandler {

    // ── Constants ─────────────────────────────────────────────────────────────

    /** Slot index of the "Refresh" button in the ORDER LIST chest */
    private static final int REFRESH_BUTTON_SLOT = 49;

    /** Ticks between refresh clicks when no matching order is found */
    private static final int REFRESH_COOLDOWN_TICKS = 1;

    // ── State ─────────────────────────────────────────────────────────────────

    private boolean enabled = false;

    private enum Phase {
        IDLE,
        PHASE_1_REFRESH,
        PHASE_1_CLICK,
        PHASE_2_DEPOSIT,
        AWAIT_CONFIRM,
        AUTO_EXIT
    }

    private Phase phase = Phase.IDLE;
    private int tickCooldown = 0;

    /** Slot index of the matching order found during Phase 1; used by Phase 1 Click. */
    private int targetSlot = -1;

    // ── Public API ────────────────────────────────────────────────────────────

    public void toggle(Minecraft client) {
        enabled = !enabled;
        phase = Phase.IDLE;
        tickCooldown = 0;
        targetSlot = -1;
        Ordersniper.LOGGER.info("OrderBot is now: " + (enabled ? "ENABLED" : "DISABLED"));

        if (client.player != null) {
            client.player.displayClientMessage(
                    Component.literal("[ORS] " + (enabled ? "§aEnabled" : "§cDisabled")), false);
        }
    }

    public void tick(Minecraft client) {
        if (!enabled || client.player == null) return;
        if (tickCooldown > 0) { tickCooldown--; return; }

        switch (phase) {
            case IDLE          -> { if (isContainerOpen(client)) { phase = Phase.PHASE_1_REFRESH; } }
            case PHASE_1_REFRESH -> handlePhase1(client);
            case PHASE_1_CLICK   -> handlePhase1Click(client);
            case PHASE_2_DEPOSIT -> handlePhase2(client);
            case AWAIT_CONFIRM   -> handleConfirm(client);
            case AUTO_EXIT -> autoExit();
        }
    }

    // ── Phase handlers ────────────────────────────────────────────────────────

    /**
     * Phase 1 — Refresh the order list and scan ALL chest slots for an item
     * whose registry ID matches {@link OrsConfig#targetItem} and whose lore
     * price is ≥ {@link OrsConfig#minPrice}.
     */
    @SuppressWarnings("null")
    private void handlePhase1(Minecraft mc) {
        if (!isContainerOpen(mc)) { phase = Phase.IDLE; return; }

        AbstractContainerMenu menu = mc.player.containerMenu;
        int chestSize = getChestSize(menu);

        // 1. Click refresh every cycle
        clickSlot(mc, menu, REFRESH_BUTTON_SLOT, ClickType.PICKUP);

        // 2. Resolve the configured target item type (once per call is fine)
        OrsConfig cfg = OrsConfig.get();
        double minPrice = cfg.minPrice;

        // 3. Scan all chest slots
        int foundSlot = -1;
        for (int i = 0; i < chestSize; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (stack.isEmpty()) continue;

            // Compare the item's registry key string directly, e.g. "minecraft:stone"
            Identifier stackId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (stackId == null || !stackId.toString().equals(cfg.targetItem)) continue;

            double price = parseOrderPrice(stack);
            Ordersniper.LOGGER.info("Slot {}: item={} price={}", i, cfg.targetItem, price);

            if (price >= minPrice) {
                foundSlot = i;
                _displayClientMessage(mc, String.format(
                        "Match at slot %d — %s @ %.2f", i, cfg.targetItem, price));
                break; // take the first qualifying slot
            }
        }

        if (foundSlot >= 0) {
            targetSlot = foundSlot;
            phase = Phase.PHASE_1_CLICK;
            tickCooldown = 2;
        } else {
            // No match found — refresh again after cooldown
            tickCooldown = REFRESH_COOLDOWN_TICKS;
        }
    }

    /** Phase 1 Click — click the slot where the matching order was found. */
    @SuppressWarnings("null")
    private void handlePhase1Click(Minecraft mc) {
        if (!isContainerOpen(mc)) { phase = Phase.IDLE; return; }
        AbstractContainerMenu menu = mc.player.containerMenu;
        clickSlot(mc, menu, targetSlot, ClickType.PICKUP);
        targetSlot = -1;
        tickCooldown = 1;
        phase = Phase.PHASE_2_DEPOSIT;
    }

    /**
     * Phase 2 — Deposit all player inventory items into the newly opened chest
     * (the order deposit chest), then close it.
     */
    @SuppressWarnings("null")
    private void handlePhase2(Minecraft mc) {
        // Wait for the new container to open; slot 1 should be empty in a fresh deposit chest.
        if (!isContainerOpen(mc) || mc.player.containerMenu.getSlot(1).hasItem() || mc.player.containerMenu.getSlot(0).hasItem()) {
            tickCooldown = 0;
            return;
        }

        AbstractContainerMenu menu = mc.player.containerMenu;
        int chestSize = getChestSize(menu);

        for (int i = chestSize; i < menu.slots.size(); i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) {
                clickSlot(mc, menu, i, ClickType.QUICK_MOVE);
            }
        }

        _displayClientMessage(mc, "§aAll items deposited. Awaiting confirmation…");
        mc.player.closeContainer();
        phase = Phase.AWAIT_CONFIRM;
    }

    /** Wait for the confirmation GUI to appear, then click the confirm button (slot 15). */
    @SuppressWarnings("null")
    private void handleConfirm(Minecraft mc) {
        if (!isContainerOpen(mc)) { tickCooldown = 1; return; }

        ItemLore lore = mc.player.containerMenu.getSlot(15).getItem().get(DataComponents.LORE);
        if (lore != null && !lore.lines().isEmpty()) {
            clickSlot(mc, mc.player.containerMenu, 15, ClickType.PICKUP);
            tickCooldown = 20;
            _displayClientMessage(mc, "§aOrder completed!");
            //* If auto on then continue */
            if (OrsConfig.get().automaticRestart) {
                phase = Phase.AUTO_EXIT;
            } else {
                phase = Phase.IDLE;
                toggle(mc);
            }
        }
        // else: keep waiting
    }

    // Helper for the autoExit function
    private int exitStatus = 0;

    private void autoExit() {
        Minecraft instance = Minecraft.getInstance();
        if (isContainerOpen(instance) && exitStatus == 0) {
            instance.player.closeContainer();
            phase = Phase.AUTO_EXIT;
            exitStatus = 1;
            tickCooldown = 5;
            return;
        }
        if (isContainerOpen(instance) && exitStatus == 1) {
            clickSlot(instance, instance.player.containerMenu, REFRESH_BUTTON_SLOT, ClickType.PICKUP);
            phase = Phase.IDLE;
            tickCooldown = 5;
            exitStatus = 0;
            return;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    @SuppressWarnings("null")
    private void clickSlot(Minecraft mc, AbstractContainerMenu menu, int slotId, ClickType type) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slotId, 0, type, mc.player);
    }

    @SuppressWarnings("null")
    private boolean isContainerOpen(Minecraft mc) {
        AbstractContainerMenu menu = mc.player.containerMenu;
        return menu != null
                && menu != mc.player.inventoryMenu
                && menu.slots.size() >= 49;
    }

    private int getChestSize(AbstractContainerMenu menu) {
        if (menu instanceof ChestMenu cm) return cm.getRowCount() * 9;
        return 27;
    }

    /**
    /**
     * Parses a price from an item's lore.  Looks for a line like {@code "$66 each"},
     * {@code "$1.5K each"}, {@code "$2M each"}, etc.
     *
     * @return the numeric price, or {@code -1} if no price line is found.
     */
    private double parseOrderPrice(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return -1;

        List<Component> lines = lore.lines();
        for (Component line : lines) {
            String text = line.getString(); // e.g. "$1.5K each"
            if (text.startsWith("$") && text.contains(" each")) {
                try {
                    String priceStr = text.substring(1, text.indexOf(" each"));
                    int mult = 1;
                    if (priceStr.endsWith("K")) { mult = 1_000;         priceStr = priceStr.replace("K", ""); }
                    else if (priceStr.endsWith("M")) { mult = 1_000_000;     priceStr = priceStr.replace("M", ""); }
                    else if (priceStr.endsWith("B")) { mult = 1_000_000_000; priceStr = priceStr.replace("B", ""); }
                    return Double.parseDouble(priceStr) * mult;
                } catch (NumberFormatException e) {
                    Ordersniper.LOGGER.warn("Failed to parse price from lore line: {}", text);
                }
            }
        }
        return -1;
    }

    private void _displayClientMessage(Minecraft mc, String msg) {
        if (mc.player != null && msg != null)
            mc.player.displayClientMessage(Component.literal("[ORS] " + msg), false);
    }
}