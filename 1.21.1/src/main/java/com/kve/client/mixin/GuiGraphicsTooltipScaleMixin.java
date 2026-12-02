package com.kve.client.mixin;

import com.kve.client.gui.KveGuiStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Vanilla-drawn tooltips ({@code Tooltip.create} on buttons and boxes, item tooltips and the truncated
 * text tooltip {@code KveTruncatedTextTooltip}) don't know {@link KveGuiStyle#uiTextScale()}. They all
 * go through {@code renderTooltipInternal}, so they are scaled here, around the mouse, when the open
 * screen belongs to the mod. Signature checked on 1.20.1 (official mappings) and NeoForge 21.1.215.
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsTooltipScaleMixin {

    @Unique
    private final ArrayDeque<Boolean> kve$scaled = new ArrayDeque<>();

    /** The item of the tooltip being drawn (added by Forge/NeoForge; read by tooltip mods). */
    @Shadow
    private ItemStack tooltipStack;

    @Shadow
    private void renderTooltipInternal(Font font, List<ClientTooltipComponent> components, int mouseX, int mouseY,
                                       ClientTooltipPositioner positioner) {}

    @Inject(method = "renderTooltipInternal", at = @At("HEAD"), cancellable = true)
    private void kve$scaleTooltip(Font font, List<ClientTooltipComponent> components, int mouseX, int mouseY,
                                  ClientTooltipPositioner positioner, CallbackInfo ci) {
        // on mod screens the tooltip is drawn at the end of the frame (see KveTooltipDefer)
        if (com.kve.client.gui.KveTooltipDefer.isDeferring()) {
            GuiGraphics self = (GuiGraphics) (Object) this;
            Matrix4f matrix = new Matrix4f(self.pose().last().pose());
            List<ClientTooltipComponent> copy = List.copyOf(components);
            ItemStack stack = tooltipStack;
            com.kve.client.gui.KveTooltipDefer.defer(() -> {
                self.pose().pushPose();
                self.pose().last().pose().set(matrix);
                ItemStack prev = tooltipStack;
                tooltipStack = stack;
                try {
                    renderTooltipInternal(font, copy, mouseX, mouseY, positioner);
                } finally {
                    tooltipStack = prev;
                    self.pose().popPose();
                }
            });
            ci.cancel();
            return;
        }
        float s = KveGuiStyle.tooltipScaleFor(Minecraft.getInstance().screen);
        boolean push = Math.abs(s - 1f) > 0.001f;
        kve$scaled.push(push);
        if (!push) return;
        PoseStack pose = ((GuiGraphics) (Object) this).pose();
        pose.pushPose();
        pose.translate(mouseX, mouseY, 0);
        pose.scale(s, s, 1f);
        pose.translate(-mouseX, -mouseY, 0);
    }

    @Inject(method = "renderTooltipInternal", at = @At("RETURN"))
    private void kve$restoreTooltip(Font font, List<ClientTooltipComponent> components, int mouseX, int mouseY,
                                    ClientTooltipPositioner positioner, CallbackInfo ci) {
        Boolean pushed = kve$scaled.poll();
        if (Boolean.TRUE.equals(pushed)) ((GuiGraphics) (Object) this).pose().popPose();
    }
}
