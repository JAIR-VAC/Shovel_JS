package com.kve.client.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Draws {@link StructureWorldBuildSession}'s tracked box as a wireframe in the real world, with the same
 * {@code LevelRenderer.renderLineBox()}/{@code RenderLevelStageEvent} setup as
 * {@link StructureGhostPreviewRenderer}. There are no translucent blocks here: inside an armed
 * world-build box the blocks are REAL and render themselves; this only draws the outline.
 * <p>
 * Amber/orange instead of the ghost preview's cyan, so both can be told apart if armed at once.
 */
@OnlyIn(Dist.CLIENT)
public final class StructureWorldBuildRenderer {

    private StructureWorldBuildRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (!StructureWorldBuildSession.isEnabled()) return;

        BlockPos origin = StructureWorldBuildSession.getOrigin();
        int[] size = StructureWorldBuildSession.getSize();
        if (origin == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(origin.getX() - camPos.x, origin.getY() - camPos.y, origin.getZ() - camPos.z);

        MultiBufferSource.BufferSource buffers = net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource();
        AABB box = new AABB(0, 0, 0, size[0], size[1], size[2]);
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(poseStack, lines, box, 1.00f, 0.65f, 0.15f, 0.85f);
        buffers.endBatch(RenderType.lines());

        poseStack.popPose();
    }
}
