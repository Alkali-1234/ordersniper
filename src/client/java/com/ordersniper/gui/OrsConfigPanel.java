package com.ordersniper.gui;

import com.ordersniper.config.OrsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class OrsConfigPanel {

    private static final int W       = 170;
    private static final int H       = 90;
    private static final int PADDING = 6;

    private EditBox itemField;
    private EditBox priceField;

    private int panelX, panelY;
    private boolean initialised = false;

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    public void init(Screen containerScreen, Minecraft mc) {
        Font font = mc.font;

        panelX = Math.max(2, (containerScreen.width / 2) - 230);
        panelY = (containerScreen.height - H) / 2;

        int fieldW = W - PADDING * 2;
        int fieldX = panelX + PADDING;

        itemField = new EditBox(font, fieldX, panelY + 22, fieldW, 14,
                Component.literal("Target Item"));
        itemField.setMaxLength(128);
        itemField.setValue(OrsConfig.get().targetItem);

        priceField = new EditBox(font, fieldX, panelY + 55, fieldW, 14,
                Component.literal("Min Price"));
        priceField.setMaxLength(32);
        priceField.setValue(String.valueOf(OrsConfig.get().minPrice));

        initialised = true;
    }

    public void render(GuiGraphics gfx, int mouseX, int mouseY, float delta) {
        if (!initialised) return;

        gfx.fill(panelX, panelY, panelX + W, panelY + H, 0xCC1A1A2E);
        gfx.renderOutline(panelX, panelY, W, H, 0xFF5555FF);

        Font font = Minecraft.getInstance().font;

        gfx.drawString(font, "§b[ORS] Config", panelX + PADDING, panelY + PADDING, 0xFFFFFF, false);
        gfx.drawString(font, "Item ID:",   panelX + PADDING, panelY + 13, 0xAAAAAA, false);
        gfx.drawString(font, "Min Price:", panelX + PADDING, panelY + 46, 0xAAAAAA, false);

        // render() handles cursor blinking internally — no tick() needed
        itemField.render(gfx, mouseX, mouseY, delta);
        priceField.render(gfx, mouseX, mouseY, delta);

        int btnX1 = panelX + PADDING;
        int btnX2 = panelX + W - PADDING;
        int btnY1 = panelY + H - 16;
        int btnY2 = panelY + H - 4;
        boolean hovered = mouseX >= btnX1 && mouseX <= btnX2 && mouseY >= btnY1 && mouseY <= btnY2;
        gfx.fill(btnX1, btnY1, btnX2, btnY2, hovered ? 0xFF5555FF : 0xFF333366);
        gfx.drawCenteredString(font, "Save", panelX + W / 2, btnY1 + 3, 0xFFFFFF);
    }

    // ── Input forwarding ──────────────────────────────────────────────────────

    public boolean mouseClicked(double mx, double my, int button) {
        if (!initialised) return false;

        int btnX1 = panelX + PADDING;
        int btnX2 = panelX + W - PADDING;
        int btnY1 = panelY + H - 16;
        int btnY2 = panelY + H - 4;
        if (mx >= btnX1 && mx <= btnX2 && my >= btnY1 && my <= btnY2) {
            saveConfig();
            return true;
        }

        // setFocus drives which field accepts keyboard input
        boolean hitItem  = isInBox(itemField,  mx, my);
        boolean hitPrice = isInBox(priceField, mx, my);
        itemField.setFocused(hitItem);
        priceField.setFocused(hitPrice);
        return hitItem || hitPrice;
    }

    /** keyPressed — EditBox.keyPressed(int,int,int) exists and is correct to call directly. */
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!initialised) return false;
        if (itemField.isFocused())  return itemField.keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
        if (priceField.isFocused()) return priceField.keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
        return false;
    }

    /**
     * charTyped — EditBox has no charTyped(char,int).
     * Insert typed characters via insertText(String) instead.
     */
    public boolean charTyped(char chr, int modifiers) {
        if (!initialised) return false;
        if (itemField.isFocused()) {
            itemField.insertText(String.valueOf(chr));
            return true;
        }
        if (priceField.isFocused()) {
            priceField.insertText(String.valueOf(chr));
            return true;
        }
        return false;
    }

    /** No-op — kept so the mixin compiles; EditBox doesn't need an external tick. */
    public void tick() { }

    public void reset() {
        initialised = false;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean isInBox(EditBox box, double mx, double my) {
        // EditBox stores x/y/width/height as fields accessible via getX() etc. in 1.21
        return mx >= box.getX() && mx <= box.getX() + box.getWidth()
            && my >= box.getY() && my <= box.getY() + box.getHeight();
    }

    private void saveConfig() {
        OrsConfig cfg = OrsConfig.get();
        cfg.targetItem = itemField.getValue().trim();
        try {
            cfg.minPrice = Double.parseDouble(priceField.getValue().trim());
        } catch (NumberFormatException ignored) { }
        OrsConfig.save();

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("§a[ORS] Config saved!"), true);
        }
    }
}