package com.kve.client.mixin;

import com.kve.client.gui.KveGuiStyle;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Editor screens don't need hundreds of FPS (without vsync they reached 400+ with the GPU at full
 * load on a still interface). With "Resource saving" on they are capped at EDITOR_FPS_CAP (120), like
 * Minecraft caps its own menus without a world loaded. It only lowers the cap, never raises it.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftFramerateMixin {

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void kve$capEditorFramerate(CallbackInfoReturnable<Integer> cir) {
        Minecraft self = (Minecraft) (Object) this;
        if (KveGuiStyle.shouldCapEditorFps(self.screen)) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), KveGuiStyle.EDITOR_FPS_CAP));
        }
    }
}
