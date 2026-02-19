package com.ordersniper;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;
import com.ordersniper.handler.OrderAutomationHandler;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class OrdersniperClient implements ClientModInitializer {
	public static final String MOD_ID = Ordersniper.MOD_ID;
	private static Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    //* Key bindings */
    private final OrderAutomationHandler handler = new OrderAutomationHandler();
	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as rendering.
		LOGGER.info("Hello Fabric world from the client!!!");

        //* Register a toggle keybind (default: G)
        KeyMapping.Category CATEGORY = new KeyMapping.Category(
		    Identifier.fromNamespaceAndPath(MOD_ID, "order_sniper"));
        
        KeyMapping toggleSniperKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                "key.ordersniper.toggle-snipe",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                CATEGORY
            )
        );
        
        //* React to key */
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleSniperKey.consumeClick()) {
                handler.toggle(client);
            }
            // Run automation logic every tick
            handler.tick(client);
        });
    }
}