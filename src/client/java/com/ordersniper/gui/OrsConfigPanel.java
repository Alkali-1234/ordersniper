package com.ordersniper.gui;

import com.ordersniper.Ordersniper;
import com.ordersniper.OrdersniperClient;
import com.ordersniper.config.OrsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class OrsConfigPanel {

    private static final int W       = 170;
    private static final int H       = 90;
    private static final int PADDING = 6;

    private EditBox itemField;
    private EditBox priceField;

    private Button toggleButton;

    private int panelX, panelY;
    private boolean initialised = false;

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    public void init(Screen containerScreen, Minecraft mc) {
        Font font = mc.font;

        panelX = Math.max(2, (containerScreen.width / 3) - 200);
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

        //* Set togglebutton */
        String status = OrsConfig.get().automaticRestart == true ? "§aON" : "§4OFF";
        toggleButton = Button.builder(Component.literal("Auto: " + status), btn -> toggleAuto()).bounds(200, panelX + PADDING, W - PADDING * 2, 20).build();

        initialised = true;
    }

    // Toggle auto
    public void toggleAuto() {
        Ordersniper.LOGGER.debug("Toggled auto!");
        OrsConfig cfg = OrsConfig.get();
        cfg.automaticRestart = !cfg.automaticRestart;
        // String status = OrsConfig.get().automaticRestart == true ? "§aON" : "§4OFF";
        // toggleButton = Button.builder(Component.literal("Auto: " + status), btn -> toggleAuto()).bounds(200, panelX + PADDING, W - PADDING * 2, 12).build();
        OrsConfig.save();
    }

    // ── Render ────────────────────────────────────────────────────────────────

    public void render(GuiGraphics gfx, int mouseX, int mouseY, float delta) {
        if (!initialised) return;

        gfx.fill(panelX, panelY, panelX + W, panelY + H, 0xCC1A1A2E);
        gfx.renderOutline(panelX, panelY, W, H, 0xFF5555FF);

        Font font = Minecraft.getInstance().font;

        gfx.drawString(font, "§b[ORS] Config", panelX + PADDING, panelY + PADDING, 0xFFFFFFFF, false);
        gfx.drawString(font, "Item ID:",   panelX + PADDING, panelY + 13, 0xAAAAAAFF, false);
        gfx.drawString(font, "Min Price:", panelX + PADDING, panelY + 46, 0xAAAAAAFF, false);

        itemField.render(gfx, mouseX, mouseY, delta);
        priceField.render(gfx, mouseX, mouseY, delta);

        int btnX1 = panelX + PADDING;
        int btnX2 = panelX + W - PADDING;
        int btnY1 = panelY + H - 16;
        int btnY2 = panelY + H - 4;
        boolean hovered = mouseX >= btnX1 && mouseX <= btnX2 && mouseY >= btnY1 && mouseY <= btnY2;
        gfx.fill(btnX1, btnY1, btnX2, btnY2, hovered ? 0xFF5555FF : 0xFF333366);
        gfx.drawCenteredString(font, "Save", panelX + W / 2, btnY1 + 3, 0xFFFFFFFF);
        
        //* Toggle button */
        String status = OrsConfig.get().automaticRestart == true ? "§aON" : "§4OFF";
        toggleButton = Button.builder(Component.literal("Auto: " + status), btn -> toggleAuto()).bounds(panelX, 300, W, 20).build();
        toggleButton.render(gfx, mouseX, mouseY, delta);
    }

    // ── Input ─────────────────────────────────────────────────────────────────

    public boolean mouseClicked(double mx, double my, int button) {
        if (!initialised) return false;
        if (toggleButton.mouseClicked(new MouseButtonEvent(mx, my, new MouseButtonInfo(button, 0)), false)) {
            return true;
        };

        int btnX1 = panelX + PADDING;
        int btnX2 = panelX + W - PADDING;
        int btnY1 = panelY + H - 16;
        int btnY2 = panelY + H - 4;
        if (mx >= btnX1 && mx <= btnX2 && my >= btnY1 && my <= btnY2) {
            saveConfig();
            return true;
        }

        boolean hitItem  = isInBox(itemField,  mx, my);
        boolean hitPrice = isInBox(priceField, mx, my);
        itemField.setFocused(hitItem);
        priceField.setFocused(hitPrice);
        return hitItem || hitPrice;
    }

    /**
     * Handles ALL keyboard input when a field is focused:
     *   - Functional keys (backspace, delete, arrows, home/end) via EditBox.keyPressed
     *   - ctrl+A / ctrl+C / ctrl+V / ctrl+X via EditBox.keyPressed
     *   - Printable characters inserted manually with correct case
     *
     * Always returns true if a field is focused, which prevents vanilla from
     * seeing the event and triggering hotkeys like E (close inventory).
     */
    public boolean keyPressed(KeyEvent event) {
        if (!initialised) return false;

        EditBox focused = focusedField();
        // If no field focused, don't consume — let vanilla handle it normally
        if (focused == null) return false;

        int key  = event.key();
        int mods = buildMods(event);
        boolean ctrl = event.hasControlDown();

        // 1. Let EditBox handle all functional / control keys first.
        //    This covers: backspace, delete, left, right, home, end,
        //    ctrl+A, ctrl+C, ctrl+V, ctrl+X, ctrl+Z.
        if (isFunctionalKey(key) || ctrl) {
            // focused.keyPressed(key, 0, mods);
            focused.keyPressed(new KeyEvent(key, 0, mods));
            return true; // consume regardless so vanilla hotkeys don't fire
        }

        // 2. Printable character insertion.
        //    GLFW key codes for letters are their uppercase ASCII values (A=65..Z=90).
        //    Digits and symbols map directly. We apply shift for case/symbols manually.
        char ch = glfwKeyToChar(key, event.hasShiftDown());
        if (ch != 0) {
            focused.insertText(String.valueOf(ch));
        }

        // Always consume when focused — stops E, T, etc. from firing vanilla actions
        return true;
    }

    public void reset() {
        initialised = false;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private EditBox focusedField() {
        if (itemField != null && itemField.isFocused())  return itemField;
        if (priceField != null && priceField.isFocused()) return priceField;
        return null;
    }

    private boolean isInBox(EditBox box, double mx, double my) {
        return mx >= box.getX() && mx <= box.getX() + box.getWidth()
            && my >= box.getY() && my <= box.getY() + box.getHeight();
    }

    private int buildMods(KeyEvent event) {
        int mods = 0;
        if (event.hasControlDown()) mods |= GLFW.GLFW_MOD_CONTROL;
        if (event.hasShiftDown())   mods |= GLFW.GLFW_MOD_SHIFT;
        if (event.hasAltDown())     mods |= GLFW.GLFW_MOD_ALT;
        return mods;
    }

    /** Returns true for keys that EditBox handles internally as control keys. */
    private boolean isFunctionalKey(int key) {
        return key == GLFW.GLFW_KEY_BACKSPACE
            || key == GLFW.GLFW_KEY_DELETE
            || key == GLFW.GLFW_KEY_LEFT
            || key == GLFW.GLFW_KEY_RIGHT
            || key == GLFW.GLFW_KEY_HOME
            || key == GLFW.GLFW_KEY_END
            || key == GLFW.GLFW_KEY_ENTER
            || key == GLFW.GLFW_KEY_KP_ENTER;
    }

    /**
     * Converts a GLFW key code to the printable char it represents.
     * GLFW letter keys equal their uppercase ASCII value; digits and common
     * symbols are mapped explicitly. Returns 0 for non-printable keys.
     */
    private char glfwKeyToChar(int key, boolean shift) {
        // Letters: GLFW_KEY_A = 65 .. GLFW_KEY_Z = 90 (same as ASCII uppercase)
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            return shift ? (char) key : Character.toLowerCase((char) key);
        }

        // Digits row (not numpad)
        if (!shift) {
            if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
                return (char) key; // '0'..'9' ASCII matches GLFW codes
            }
        } else {
            // Shift+digit → symbol (US layout)
            switch (key) {
                case GLFW.GLFW_KEY_1: return '!';
                case GLFW.GLFW_KEY_2: return '@';
                case GLFW.GLFW_KEY_3: return '#';
                case GLFW.GLFW_KEY_4: return '$';
                case GLFW.GLFW_KEY_5: return '%';
                case GLFW.GLFW_KEY_6: return '^';
                case GLFW.GLFW_KEY_7: return '&';
                case GLFW.GLFW_KEY_8: return '*';
                case GLFW.GLFW_KEY_9: return '(';
                case GLFW.GLFW_KEY_0: return ')';
            }
        }

        // Common symbols (unshifted / shifted, US layout)
        switch (key) {
            case GLFW.GLFW_KEY_SPACE:        return ' ';
            case GLFW.GLFW_KEY_MINUS:        return shift ? '_' : '-';
            case GLFW.GLFW_KEY_EQUAL:        return shift ? '+' : '=';
            case GLFW.GLFW_KEY_LEFT_BRACKET: return shift ? '{' : '[';
            case GLFW.GLFW_KEY_RIGHT_BRACKET:return shift ? '}' : ']';
            case GLFW.GLFW_KEY_BACKSLASH:    return shift ? '|' : '\\';
            case GLFW.GLFW_KEY_SEMICOLON:    return shift ? ':' : ';';
            case GLFW.GLFW_KEY_APOSTROPHE:   return shift ? '"' : '\'';
            case GLFW.GLFW_KEY_GRAVE_ACCENT: return shift ? '~' : '`';
            case GLFW.GLFW_KEY_COMMA:        return shift ? '<' : ',';
            case GLFW.GLFW_KEY_PERIOD:       return shift ? '>' : '.';
            case GLFW.GLFW_KEY_SLASH:        return shift ? '?' : '/';
            // Numpad
            case GLFW.GLFW_KEY_KP_0: return '0';
            case GLFW.GLFW_KEY_KP_1: return '1';
            case GLFW.GLFW_KEY_KP_2: return '2';
            case GLFW.GLFW_KEY_KP_3: return '3';
            case GLFW.GLFW_KEY_KP_4: return '4';
            case GLFW.GLFW_KEY_KP_5: return '5';
            case GLFW.GLFW_KEY_KP_6: return '6';
            case GLFW.GLFW_KEY_KP_7: return '7';
            case GLFW.GLFW_KEY_KP_8: return '8';
            case GLFW.GLFW_KEY_KP_9: return '9';
            case GLFW.GLFW_KEY_KP_DECIMAL:  return '.';
            case GLFW.GLFW_KEY_KP_DIVIDE:   return '/';
            case GLFW.GLFW_KEY_KP_MULTIPLY: return '*';
            case GLFW.GLFW_KEY_KP_SUBTRACT: return '-';
            case GLFW.GLFW_KEY_KP_ADD:      return '+';
            default: return 0;
        }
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