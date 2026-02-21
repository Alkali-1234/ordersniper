package com.ordersniper.mixin.client;

import com.ordersniper.gui.OrsConfigPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin<T extends AbstractContainerMenu> {

    @Unique
    private final OrsConfigPanel ors$panel = new OrsConfigPanel();

    @Inject(method = "init", at = @At("TAIL"))
    private void ors$init(CallbackInfo ci) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        ors$panel.init(self, Minecraft.getInstance());
    }

    @Inject(method = "renderBackground", at = @At("TAIL"))
    private void ors$render(GuiGraphics gfx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ors$panel.render(gfx, mouseX, mouseY, delta);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void ors$mouseClicked(MouseButtonEvent event, boolean bl, CallbackInfoReturnable<Boolean> cir) {
        if (ors$panel.mouseClicked(event.x(), event.y(), event.button())) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Inject at HEAD with cancellable=true so that when a field is focused we
     * can return true (consumed) before the vanilla code runs — this prevents
     * E and other hotkeys from closing the container or triggering actions.
     */
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void ors$keyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ors$panel.keyPressed(event)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void ors$onClose(CallbackInfo ci) {
        ors$panel.reset();
    }
}