package com.ordersniper.mixin.client;

// // import com.ordersniper.mixin.client.ContainerScreenAccessor;
// import net.minecraft.client.gui.screens.Screen;
// // import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
// import org.spongepowered.asm.mixin.Mixin;
// import org.spongepowered.asm.mixin.injection.At;
// import org.spongepowered.asm.mixin.injection.Inject;
// import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// @Mixin(Screen.class)
// public abstract class ScreenMixin {

//     @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
//     private void ors$charTyped(char chr, int modifiers, CallbackInfoReturnable<Boolean> cir) {
//         if ((Object) this instanceof ContainerScreenAccessor accessor) {
//             if (accessor.ordersniper$getPanel().charTyped(chr, modifiers)) {
//                 cir.setReturnValue(true);
//             }
//         }
//     }
// }