package com.ordersniper.mixin.client;

import com.ordersniper.gui.OrsConfigPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin<T extends AbstractContainerMenu> implements ContainerScreenAccessor {

    @Unique
    private final OrsConfigPanel ors$panel = new OrsConfigPanel();

    @Override
    public OrsConfigPanel ordersniper$getPanel() {
        return ors$panel;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void ors$init(CallbackInfo ci) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        ors$panel.init(self, Minecraft.getInstance());
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void ors$render(GuiGraphics gfx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ors$panel.render(gfx, mouseX, mouseY, delta);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void ors$mouseClicked(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
        if (ors$panel.mouseClicked(mx, my, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void ors$keyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (ors$panel.keyPressed(keyCode, scanCode, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void ors$charTyped(char chr, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (ors$panel.charTyped(chr, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void ors$onClose(CallbackInfo ci) {
        ors$panel.reset();
    }
}