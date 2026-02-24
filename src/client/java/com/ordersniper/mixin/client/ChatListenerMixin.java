package com.ordersniper.mixin.client;

import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.ordersniper.handler.DiscordWebhook;

@Mixin(ChatComponent.class)
public class ChatListenerMixin {

    private static final Logger LOGGER = LoggerFactory.getLogger("ChatListener");

    @Inject(
        method = "addMessage",
        at = @At("HEAD")
    )
    private void ors$addMessage(Component message, CallbackInfo ci) {
            LOGGER.info("[Chat INTERCEPT] {}", message.getString());
            DiscordWebhook webhook = new DiscordWebhook();
            //* Check order goes here */
            String msg = message.getString();
            if (msg.contains("You delivered")) {
                String value=msg.substring(msg.indexOf("$") + 1,  msg.length());
                int mult = 1;
                    if (value.endsWith("K")) { mult = 1_000;         value = value.replace("K", ""); }
                    else if (value.endsWith("M")) { mult = 1_000_000;     value = value.replace("M", ""); }
                    else if (value.endsWith("B")) { mult = 1_000_000_000; value = value.replace("B", ""); }
                double intval = Double.parseDouble(value) * mult;
                if (intval > 1_000_000) {
                    CompletableFuture.runAsync(() -> {
                        try {
                            webhook.sendMessage(String.format("<@838709595161624626> %s", msg));
                        } catch (Exception e) {
                            // TODO Auto-generated catch block
                            e.printStackTrace();
                        }
                    });
                    
                } else {
                    CompletableFuture.runAsync(() -> {
                        try {
                            webhook.sendMessage(msg);
                        } catch (Exception e) {
                            // TODO: handle exception
                            e.printStackTrace();
                            // Minecraft.getInstance().player.displayClientMessage(Component.literal(e.getStackTrace().toString()), false);
                        }
                    });
                    
                }
            }
        }
    
}