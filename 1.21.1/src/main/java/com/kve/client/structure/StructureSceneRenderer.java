package com.kve.client.structure;

import com.kve.common.structure.StructureVoxelGrid;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class StructureSceneRenderer {

    private StructureSceneRenderer() {}

    /**
     * Cache of {@link #buildPreviewBlockEntity()} instances. {@code cachedGrid}/{@code cachedGridVersion}
     * identify which grid+version the cache was built for; {@link #ensureBeCacheFresh()} clears and
     * rebuilds it whenever either changes. An identity comparison on {@code cachedGrid} is enough: only one
     * structure editor (one live grid) is open at a time.
     */
    private static StructureVoxelGrid cachedGrid;
    private static int cachedGridVersion = -1;
    private static final Map<BlockPos, BlockEntity> BE_RENDER_CACHE = new HashMap<>();

    /**
     * Block geometry baked into VertexBuffers, with the same cache-by-version pattern as
     * {@link #cachedGrid}/{@link #cachedGridVersion} uses for BlockEntities, in separate fields: both are
     * invalidated by the grid's version() changing but are independent caches.
     */
    private static StructureVoxelGrid blockGeoBakedGrid;
    private static int blockGeoBakedVersion = -1;
    private static final java.util.LinkedHashMap<RenderType, VertexBuffer> bakedByType = new java.util.LinkedHashMap<>();
    private static VertexBuffer bakedPlaceholderVbo;
    /** Same initial size StructureGhostPreviewRenderer uses for its own bake; see that class for why. */
    private static final int BUILD_BUFFER_CAPACITY = 786432;

    private static final int SPAWN_CAP_OUTLINE_ARGB = 0xFFFF3355;

    private static int lastLoggedVersion = -2;

    private static MultiBufferSource.BufferSource localBuffers;

    private static MultiBufferSource.BufferSource localBufferSource() {
        if (localBuffers == null) {
            localBuffers = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.ByteBufferBuilder(786432));
        }
        return localBuffers;
    }

    private static void ensureBeCacheFresh(StructureVoxelGrid grid) {
        if (cachedGrid == grid && cachedGridVersion == grid.version()) return;
        BE_RENDER_CACHE.clear();
        cachedGrid = grid;
        cachedGridVersion = grid.version();
    }

    /**
     * Drops every cached preview {@link BlockEntity} and forgets which grid they belonged to. Each cached
     * entry holds a strong reference to the {@link net.minecraft.client.multiplayer.ClientLevel} active when
     * it was built (see {@link #buildPreviewBlockEntity()}'s {@code be.setLevel(mc.level)}), so keeping it
     * across a disconnect would pin that unloaded level in memory. Called from
     * {@link com.kve.client.events.WorldChangeListener#onLoggedOut}, like
     * {@link com.kve.client.structure.StructureWorldBuildSession#clear()}: client render state tied to a
     * world must not outlive it.
     */
    public static void resetCache() {
        BE_RENDER_CACHE.clear();
        cachedGrid = null;
        cachedGridVersion = -1;
        freeBlockGeometryBuffers();
        blockGeoBakedGrid = null;
        blockGeoBakedVersion = -1;
    }

    private static void freeBlockGeometryBuffers() {
        for (VertexBuffer vbo : bakedByType.values()) vbo.close();
        bakedByType.clear();
        if (bakedPlaceholderVbo != null) { bakedPlaceholderVbo.close(); bakedPlaceholderVbo = null; }
    }

    /**
     * Bakes every visible cell's block geometry into static VertexBuffers (two buckets by render type plus
     * a third for cells whose model threw), only when {@code grid} or its
     * {@link StructureVoxelGrid#version()} differs from what is baked: the same identity+version contract
     * as {@link #ensureBeCacheFresh()}, and the same baking technique as
     * {@code StructureGhostPreviewRenderer#ensureBaked}.
     * <p>
     * Unlike the hologram, which bakes at the grid's local origin and reapplies an anchor translate every
     * frame, here the structure never moves and {@link OrbitCamera} orbits around it: the baked vertices
     * already sit at each cell's grid coordinate, and the caller's view matrix ({@code poseStack}) is the
     * only transform applied at draw time.
     * <p>
     * The hologram forces a translucent ghost tint; this is an editor preview, so the main bucket uses
     * {@link RenderType#solid()}. Accepted trade-off: genuinely translucent blocks (glass, ice...) preview
     * as opaque.
     * <p>
     * Block ENTITIES (chests, signs, banners...) are NOT baked: {@link #render} draws each cached
     * {@link BlockEntity} live every frame through its real {@code BlockEntityRenderer}, because they can
     * be animated and read {@code partialTick}.
     */
    private static void ensureBlockGeometryBaked(Minecraft mc, StructureVoxelGrid grid) {
        if (blockGeoBakedGrid == grid && blockGeoBakedVersion == grid.version()) return;

        freeBlockGeometryBuffers();
        int targetVersion = grid.version();

        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        int fullbright = LightTexture.pack(15, 15);

        java.util.LinkedHashMap<RenderType, KveMeshBuilder> buildersByType = new java.util.LinkedHashMap<>();
        MultiBufferSource singleSink = rt -> buildersByType.computeIfAbsent(rt,
                t -> new KveMeshBuilder(BUILD_BUFFER_CAPACITY, t.mode(), t.format())).buffer;

        KveMeshBuilder placeholderBuf = null;
        int failCount = 0;

        for (BlockPos p : grid.visibleCellPositions()) {
            BlockState state = grid.get(p);
            if (state.isAir()) continue;
            if (isDrawnByBlockEntityRenderer(state)) continue;

            PoseStack cellPose = new PoseStack();
            cellPose.translate(p.getX(), p.getY(), p.getZ());
            try {
                FluidState fluidState = state.getFluidState();
                if (!fluidState.isEmpty()) {
                    renderFluidCube(fluidState, cellPose, singleSink, fullbright);
                } else {
                    dispatcher.renderSingleBlock(state, cellPose, singleSink, fullbright, OverlayTexture.NO_OVERLAY);
                }
            } catch (Exception | LinkageError ex) {
                // Two-step fallback for shader-pack setups (Oculus/Embeddium): try the block's ItemStack first, and
                // a magenta wireframe if there is none or it fails too.
                PoseStack fallbackPose = new PoseStack();
                fallbackPose.translate(p.getX(), p.getY(), p.getZ());
                boolean drewItem;
                try {
                    drewItem = renderBlockItemFallback(mc, state, fallbackPose, singleSink, fullbright);
                } catch (Exception ignored) {
                    drewItem = false;
                }
                if (!drewItem) {
                    failCount++;
                    com.kve.CraftEditorMod.LOGGER.warn(
                            "[Shovel JS] structure scene: fallo al renderizar {} en {} (preview GUI): {}",
                            state, p, ex.toString());
                    if (placeholderBuf == null) {
                        RenderType lines = RenderType.lines();
                        placeholderBuf = new KveMeshBuilder(4096, lines.mode(), lines.format());
                    }
                    PoseStack placeholderPose = new PoseStack();
                    placeholderPose.translate(p.getX(), p.getY(), p.getZ());
                    LevelRenderer.renderLineBox(placeholderPose, placeholderBuf.buffer, 0, 0, 0, 1, 1, 1, 1f, 0f, 1f, 1f);
                }
            }
        }

        if (failCount > 0) {
            com.kve.CraftEditorMod.LOGGER.warn(
                    "[Shovel JS] structure scene: {} celda(s) no se pudieron renderizar en el preview GUI y se muestran como wireframe magenta.",
                    failCount);
        }

        // build() returns null if the builder has no vertices: that buffer is closed and not drawn.
        if (placeholderBuf != null) {
            VertexBuffer pvbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
            pvbo.bind();
            boolean ok = placeholderBuf.uploadTo(pvbo);
            VertexBuffer.unbind();
            if (ok) bakedPlaceholderVbo = pvbo;
            else pvbo.close();
        }

        for (var entry : buildersByType.entrySet()) {
            VertexBuffer vbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
            vbo.bind();
            boolean ok = entry.getValue().uploadTo(vbo);
            VertexBuffer.unbind();
            if (ok) bakedByType.put(entry.getKey(), vbo);
            else vbo.close();
        }

        blockGeoBakedGrid = grid;
        blockGeoBakedVersion = targetVersion;
    }

    private static final Map<BlockState, Boolean> BER_DRAWN_CACHE = new HashMap<>();

    static boolean isDrawnByBlockEntityRenderer(BlockState state) {
        if (state.getRenderShape() != net.minecraft.world.level.block.RenderShape.ENTITYBLOCK_ANIMATED) return false;
        if (!(state.getBlock() instanceof EntityBlock eb)) return false;
        return BER_DRAWN_CACHE.computeIfAbsent(state, s -> {
            try {
                BlockEntity be = eb.newBlockEntity(BlockPos.ZERO, s);
                return be != null && Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be) != null;
            } catch (Exception | LinkageError ex) {
                return false;
            }
        });
    }

    static BlockEntity buildPreviewBlockEntityFor(Minecraft mc, StructureVoxelGrid grid, BlockPos pos, BlockState state) {
        return buildPreviewBlockEntity(mc, grid, pos, state);
    }

    private static BlockEntity buildPreviewBlockEntity(Minecraft mc, StructureVoxelGrid grid, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof EntityBlock eb)) return null;
        BlockEntity be;
        try {
            be = eb.newBlockEntity(pos, state);
        } catch (Exception | LinkageError ex) {
            return null;
        }
        if (be == null) return null;
        CompoundTag nbt = grid.getBlockEntityNbt(pos);
        if (nbt != null) {
            try {
                be.loadWithComponents(nbt, com.kve.common.util.ItemExtraDataCodec.registryAccess());
            } catch (Exception | LinkageError ex) {
            }
        }
        if (mc.level != null) {
            try {
                be.setLevel(mc.level);
            } catch (Exception | LinkageError ex) {
                // Some block entities assume their level is the one they're actually placed in; render without one
                // rather than crash the preview over it.
            }
        }
        return be;
    }

    /**
     * @param vpX/vpY/vpW/vpH viewport rectangle in GUI (logical) pixel space
     * @param highlight       currently ray-picked cell (for a wireframe outline), or null
     */
    public static void render(int vpX, int vpY, int vpW, int vpH,
                               StructureVoxelGrid grid, OrbitCamera camera,
                               BlockPos highlight, boolean showGrid) {
        render(vpX, vpY, vpW, vpH, grid, camera, highlight, showGrid, null, null);
    }

    /**
     * Overload adding the box/line tool preview: while the player has placed the first corner of a
     * box/line fill but not the second, {@code previewA}/{@code previewB} (both non-null, or both null for
     * no preview) draw a live wireframe box from the anchor to the cell under the cursor, so the fill's
     * extent is visible before committing it.
     */
    public static void render(int vpX, int vpY, int vpW, int vpH,
                               StructureVoxelGrid grid, OrbitCamera camera,
                               BlockPos highlight, boolean showGrid,
                               BlockPos previewA, BlockPos previewB) {
        if (vpW <= 0 || vpH <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        double scale = window.getGuiScale();

        int fbX = (int) Math.round(vpX * scale);
        int fbW = (int) Math.round(vpW * scale);
        int fbH = (int) Math.round(vpH * scale);
        int fbY = window.getHeight() - (int) Math.round((vpY + vpH) * scale);

        mc.renderBuffers().bufferSource().endBatch();

        boolean prevScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int[] prevBox = new int[4];
        int sx = fbX, sy = fbY, sw = fbW, sh = fbH;
        if (prevScissor) {
            GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, prevBox);
            int x0 = Math.max(sx, prevBox[0]), y0 = Math.max(sy, prevBox[1]);
            int x1 = Math.min(sx + sw, prevBox[0] + prevBox[2]), y1 = Math.min(sy + sh, prevBox[1] + prevBox[3]);
            if (x1 <= x0 || y1 <= y0) return;
            sx = x0; sy = y0; sw = x1 - x0; sh = y1 - y0;
        }

        RenderSystem.enableScissor(sx, sy, sw, sh);
        GL11.glViewport(fbX, fbY, fbW, fbH);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);

        Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting savedSorting = RenderSystem.getVertexSorting();
        Matrix4f projection = camera.projectionMatrix((float) vpW / (float) Math.max(1, vpH));
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);

        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        // The identity above only touches the in-memory PoseStack; the modelview uniform the shader uses is
        // not updated until applyModelViewMatrix() is called. Without it the frame can draw with a uniform
        // out of sync with the PoseStack built by hand below, which can look like nothing is drawn.
        RenderSystem.applyModelViewMatrix();

        try {
            PoseStack poseStack = new PoseStack();
            Matrix4f viewMatrix = camera.viewMatrix();
            poseStack.last().pose().mul(viewMatrix);

            // Shader-pack compatibility (Oculus/Embeddium): see localBufferSource(). Do NOT use
            // mc.renderBuffers().bufferSource() here; that is the shared instance the shader pack hooks.
            MultiBufferSource.BufferSource buffers = localBufferSource();
            int fullbright = LightTexture.pack(15, 15);
            float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(true);

            // Block RenderTypes sample the game's lightmap texture (texture unit 2) with the packed light above.
            // The world render loop binds it once per frame; a GUI screen never does, so without turning the
            // light layer on here every block face samples black (while the wireframes still show, since their
            // color is in the line vertices).
            //
            // turnOnLightLayer() alone is not enough: it only binds the lightmap texture as it is in memory;
            // updateLightTexture(partialTick) uploads the light values first. Without it the lightmap can be
            // stale or uninitialized the first time this screen opens in a session (no world frame has filled it
            // yet), with the same black faces.
            mc.gameRenderer.lightTexture().updateLightTexture(partialTick);
            mc.gameRenderer.lightTexture().turnOnLightLayer();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.setShaderTexture(0, net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
            ensureBeCacheFresh(grid);
            List<BlockPos> visible = grid.visibleCellPositions();
            if (lastLoggedVersion != grid.version()) {
                lastLoggedVersion = grid.version();
                com.kve.CraftEditorMod.LOGGER.debug("[Shovel JS] structure render: cellCount={} visibleCellPositions={}",
                        grid.cellCount(), visible.size());
            }
            ensureBlockGeometryBaked(mc, grid);

            try {
                for (var entry : bakedByType.entrySet()) {
                    RenderType type = entry.getKey();
                    VertexBuffer vbo = entry.getValue();
                    type.setupRenderState();
                    vbo.bind();
                    vbo.drawWithShader(poseStack.last().pose(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
                    VertexBuffer.unbind();
                    type.clearRenderState();
                }
                if (bakedPlaceholderVbo != null) {
                    RenderType linesType = RenderType.lines();
                    linesType.setupRenderState();
                    bakedPlaceholderVbo.bind();
                    bakedPlaceholderVbo.drawWithShader(poseStack.last().pose(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
                    VertexBuffer.unbind();
                    linesType.clearRenderState();
                }

                // Block entities stay live every frame (real animation/state) - see the end of the
                // ensureBlockGeometryBaked() Javadoc on why they are NEVER baked.
                for (BlockPos p : visible) {
                    BlockState state = grid.get(p);
                    if (state.isAir()) continue;
                    BlockEntity be = BE_RENDER_CACHE.computeIfAbsent(p, pp -> buildPreviewBlockEntity(mc, grid, pp, state));
                    if (be != null) {
                        BlockEntityRenderer<BlockEntity> renderer = mc.getBlockEntityRenderDispatcher().getRenderer(be);
                        if (renderer != null) {
                            try {
                                PoseStack bePose = new PoseStack();
                                bePose.last().pose().mul(viewMatrix);
                                bePose.translate(p.getX(), p.getY(), p.getZ());
                                renderer.render(be, partialTick, bePose, buffers, fullbright, OverlayTexture.NO_OVERLAY);
                            } catch (Exception | LinkageError ex) {
                                // one broken modded block-entity renderer must never take down the whole preview
                            }
                        }
                    }
                }
                buffers.endBatch();
            } finally {
                mc.gameRenderer.lightTexture().turnOffLightLayer();
            }

            if (showGrid) {
                drawBoundsWire(poseStack, grid);
            }
            if (!grid.spawnCapsView().isEmpty()) {
                for (BlockPos capPos : grid.spawnCapsView().keySet()) {
                    drawCellOutline(poseStack, capPos, SPAWN_CAP_OUTLINE_ARGB);
                }
            }
            if (highlight != null) {
                drawCellOutline(poseStack, highlight, 0xFFFFFFFF);
            }
            if (previewA != null && previewB != null) {
                drawToolPreviewBox(poseStack, previewA, previewB);
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
            if (prevScissor) RenderSystem.enableScissor(prevBox[0], prevBox[1], prevBox[2], prevBox[3]);
            else RenderSystem.disableScissor();
            GL11.glViewport(0, 0, window.getWidth(), window.getHeight());
        }
    }

    /**
     * Draws a unit cube (0,0,0)-(1,1,1) for a cell with a {@link FluidState} (water/lava placed by
     * {@link com.kve.client.gui.recipe.MachineStationPreview}'s MULTIBLOCK_OVERRIDES, e.g. create:splashing's
     * water) using the fluid's real "still" texture and tint via {@link IClientFluidTypeExtensions};
     * {@code renderSingleBlock()} draws nothing for these cells (see the call site in the bake loop).
     * <p>
     * Doesn't use {@link net.minecraft.client.renderer.LiquidBlockRenderer}: it needs a
     * {@code BlockAndTintGetter} with real neighbors for AO/surface height, and this is an isolated cell. A
     * plain cube with the still sprite + tint looks the same for a single decorative cell (like any Forge
     * fluid tank GUI), without the flowing-surface ripple.
     */
    private static void renderFluidCube(FluidState fluidState, PoseStack poseStack,
                                         MultiBufferSource buffers, int packedLight) {
        var fluidType = fluidState.getType().getFluidType();
        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluidType);
        net.minecraft.resources.ResourceLocation stillTexture = ext.getStillTexture();
        if (stillTexture == null) return;
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(stillTexture);

        int tint = ext.getTintColor();
        float a = ((tint >>> 24) & 0xFF) / 255f;
        if (a <= 0f) a = 1f;
        float r = ((tint >> 16) & 0xFF) / 255f;
        float g = ((tint >> 8) & 0xFF) / 255f;
        float b = (tint & 0xFF) / 255f;

        VertexConsumer vc = buffers.getBuffer(RenderType.translucent());
        Matrix4f m = poseStack.last().pose();
        float u0 = sprite.getU0(), u1 = sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();

        // 6 faces of the unit cube, normals outward, the still sprite UV repeated on each face (enough for
        // a decorative cell; the chunk mesher varies UV by fluid column height, irrelevant for a full
        // isolated cube).
        quadFace(vc, m, r, g, b, a, packedLight, u0, v0, u1, v1,
                0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0);
        quadFace(vc, m, r, g, b, a, packedLight, u0, v0, u1, v1,
                0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 0, -1, 0);
        quadFace(vc, m, r, g, b, a, packedLight, u0, v0, u1, v1,
                0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0, -1);
        quadFace(vc, m, r, g, b, a, packedLight, u0, v0, u1, v1,
                0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1);
        quadFace(vc, m, r, g, b, a, packedLight, u0, v0, u1, v1,
                0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, -1, 0, 0);
        quadFace(vc, m, r, g, b, a, packedLight, u0, v0, u1, v1,
                1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0);
    }

    private static void quadFace(VertexConsumer vc, Matrix4f m, float r, float g, float b, float a, int packedLight,
                                  float u0, float v0, float u1, float v1,
                                  float x1, float y1, float z1, float x2, float y2, float z2,
                                  float x3, float y3, float z3, float x4, float y4, float z4,
                                  float nx, float ny, float nz) {
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(nx, ny, nz);
        vc.addVertex(m, x4, y4, z4).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(nx, ny, nz);
    }

    private static boolean renderBlockItemFallback(Minecraft mc, BlockState state, PoseStack poseStack,
                                                     MultiBufferSource buffers, int packedLight) {
        Item item = state.getBlock().asItem();
        if (item == null || item == Items.AIR) return false;
        try {
            ItemStack stack = new ItemStack(item);
            poseStack.pushPose();
            poseStack.translate(0.5, 0.5, 0.5);
            poseStack.scale(0.9f, 0.9f, 0.9f);
            mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, packedLight,
                    OverlayTexture.NO_OVERLAY, poseStack, buffers, mc.level, 0);
            poseStack.popPose();
            return true;
        } catch (Exception | LinkageError ex) {
            return false;
        }
    }

    private static void drawBoundsWire(PoseStack poseStack, StructureVoxelGrid grid) {
        BlockPos[] bounds = grid.computeBounds();
        if (bounds == null) return;
        AABB box = new AABB(
                bounds[0].getX(), bounds[0].getY(), bounds[0].getZ(),
                bounds[1].getX() + 1, bounds[1].getY() + 1, bounds[1].getZ() + 1);
        drawLineBox(poseStack, box, 0.30f, 0.70f, 1.00f, 0.85f);
    }

    private static void drawToolPreviewBox(PoseStack poseStack, BlockPos a, BlockPos b) {
        int minX = Math.min(a.getX(), b.getX()), maxX = Math.max(a.getX(), b.getX());
        int minY = Math.min(a.getY(), b.getY()), maxY = Math.max(a.getY(), b.getY());
        int minZ = Math.min(a.getZ(), b.getZ()), maxZ = Math.max(a.getZ(), b.getZ());
        AABB box = new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        drawLineBox(poseStack, box, 1.00f, 0.75f, 0.20f, 0.9f);
    }

    private static void drawCellOutline(PoseStack poseStack, BlockPos pos, int argb) {
        AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float gg = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        drawLineBox(poseStack, box, r, gg, b, a);
    }

    private static void drawLineBox(PoseStack poseStack, AABB box, float r, float g, float b, float a) {
        // Shader-pack compatibility (Oculus/Embeddium), same reason as in render(): this draws the bounds
        // wireframe and cell outline inside the same 3D preview pass, so it must use the own BufferSource,
        // not the shared one.
        MultiBufferSource.BufferSource buffers = localBufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(poseStack, consumer, box, r, g, b, a);
        buffers.endBatch(RenderType.lines());
    }

    /** Utility for the screen: projects a world-space point to GUI pixel coords, for click-testing UI chrome vs. the 3D viewport. */
    public static Vector3f worldToScreen(Vector3f world, Matrix4f view, Matrix4f proj, int vpX, int vpY, int vpW, int vpH) {
        Vector3f clip = view.transformPosition(new Vector3f(world));
        proj.transformProject(clip);
        float sx = vpX + (clip.x * 0.5f + 0.5f) * vpW;
        float sy = vpY + (1f - (clip.y * 0.5f + 0.5f)) * vpH;
        return new Vector3f(sx, sy, clip.z);
    }
}
