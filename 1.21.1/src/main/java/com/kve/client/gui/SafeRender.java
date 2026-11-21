package com.kve.client.gui;

import com.kve.CraftEditorMod;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Dibujo protegido de cosas que vienen de otros mods (items, mobs). Si el render de un mod
 * lanza una excepción a mitad de camino, deja la pila de poses y los buffers a medio usar y
 * lo siguiente que se dibuja crashea el juego. Acá se restaura ese estado, se marca el
 * objeto como roto para no reintentarlo cada fotograma y se deja en el log a qué mod culpar.
 */
@OnlyIn(Dist.CLIENT)
public final class SafeRender {
    private SafeRender() {}

    private static final Set<String> BROKEN_ENTITIES = Collections.synchronizedSet(new HashSet<>());

    /** Pose actual; pasarla a {@link #recover} para volver a este punto si el render falla. */
    public static PoseStack.Pose mark(GuiGraphics g) {
        return g.pose().last();
    }

    /** Deja el estado de dibujo como estaba en {@code mark}. Nunca lanza. */
    public static void recover(GuiGraphics g, PoseStack.Pose mark) {
        try {
            PoseStack pose = g.pose();
            while (pose.last() != mark && !pose.clear()) pose.popPose();
        } catch (Throwable ignored) {
        }
        try {
            g.flush();
        } catch (Throwable ignored) {
        }
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(true);
            Lighting.setupFor3DItems();
        } catch (Throwable ignored) {
        }
    }

    /** Los errores de la JVM (memoria, stack) no se atrapan: no hay forma segura de seguir. */
    static boolean recoverable(Throwable t) {
        return !(t instanceof VirtualMachineError);
    }

    public static boolean isEntityBroken(String entityId) { return BROKEN_ENTITIES.contains(entityId); }

    public static Set<String> brokenEntityIds() { return Set.copyOf(BROKEN_ENTITIES); }

    /**
     * Mismo dibujo que {@code InventoryScreen.renderEntityInInventoryFollowsAngle}, sin su scissor
     * (si el render falla entre su enable y su disable, la pila de scissor queda descuadrada).
     * Devuelve false si el mob está roto; en ese caso se dibuja un marcador.
     */
    public static boolean entity(GuiGraphics g, int cx, int feetY, int scale, float offX, float offY, LivingEntity e) {
        if (e == null) return false;
        String id = entityId(e);
        if (BROKEN_ENTITIES.contains(id)) { drawMarker(g, cx, feetY); return false; }

        float angleX = (float) Math.atan(offX / 40.0F);
        float angleY = (float) Math.atan(offY / 40.0F);
        float centerY = feetY - e.getBbHeight() * e.getScale() * scale / 2f;

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(angleY * 20.0F * (float) (Math.PI / 180.0));
        pose.mul(camera);
        float bodyRot = e.yBodyRot, yRot = e.getYRot(), xRot = e.getXRot(), headRotO = e.yHeadRotO, headRot = e.yHeadRot;

        PoseStack.Pose mark = mark(g);
        try {
            e.yBodyRot = 180.0F + angleX * 20.0F;
            e.setYRot(180.0F + angleX * 40.0F);
            e.setXRot(-angleY * 20.0F);
            e.yHeadRot = e.getYRot();
            e.yHeadRotO = e.getYRot();
            float entityScale = e.getScale();
            Vector3f offset = new Vector3f(0.0F, e.getBbHeight() / 2.0F, 0.0F);
            InventoryScreen.renderEntityInInventory(g, cx, centerY, scale / entityScale, offset, pose, camera, e);
            return true;
        } catch (Throwable t) {
            if (!recoverable(t)) throw t;
            recover(g, mark);
            markBroken(BROKEN_ENTITIES, id, "mob", t);
            drawMarker(g, cx, feetY);
            return false;
        } finally {
            e.yBodyRot = bodyRot;
            e.setYRot(yRot);
            e.setXRot(xRot);
            e.yHeadRotO = headRotO;
            e.yHeadRot = headRot;
        }
    }

    static void markBroken(Set<String> broken, String id, String kind, Throwable t) {
        if (!broken.add(id)) return;
        String mod = id.contains(":") ? id.substring(0, id.indexOf(':')) : "?";
        CraftEditorMod.LOGGER.error("[Shovel JS] El {} '{}' (mod '{}') no se pudo dibujar y se muestra como marcador. "
                        + "Si el crash o el error viene de ahí, el culpable es el mod '{}', no Shovel JS. Causa: {}",
                kind, id, mod, mod, t.toString());
    }

    private static void drawMarker(GuiGraphics g, int cx, int feetY) {
        int x = cx - 8, y = feetY - 18;
        g.fill(x, y, x + 16, y + 16, KveGuiStyle.th(0xFF3A1820));
        KveGuiStyle.drawTextSafe(g, "?", x + 5, y + 4, 12, 0xFFFF6B6B);
    }

    private static String entityId(LivingEntity e) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return key == null ? "?:unknown" : key.toString();
    }
}
