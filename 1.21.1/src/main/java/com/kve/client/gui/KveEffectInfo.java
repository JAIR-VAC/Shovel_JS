package com.kve.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Locale;

@OnlyIn(Dist.CLIENT)
public final class KveEffectInfo {

    private KveEffectInfo() {}

    private static Holder<MobEffect> holder(String id) {
        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
        return rl == null ? null : BuiltInRegistries.MOB_EFFECT.getHolder(rl).orElse(null);
    }

    private static MobEffect get(String id) {
        Holder<MobEffect> h = holder(id);
        return h == null ? null : h.value();
    }

    /** True if the id exists in the registry. */
    public static boolean exists(String id) { return get(id) != null; }

    public static String name(String id) {
        MobEffect e = get(id);
        if (e == null) return id == null ? "" : id;
        String t = Component.translatable(e.getDescriptionId()).getString();
        return t == null || t.isEmpty() || t.equals(e.getDescriptionId()) ? id : t;
    }

    /** Green = beneficial, red = harmful, gray = neutral or unknown. */
    public static int categoryColor(String id) {
        MobEffect e = get(id);
        if (e == null) return KveGuiStyle.TEXT_LABEL;
        MobEffectCategory c = e.getCategory();
        return c == MobEffectCategory.BENEFICIAL ? KveGuiStyle.TEXT_OK
                : c == MobEffectCategory.HARMFUL ? KveGuiStyle.errorSoft() : KveGuiStyle.TEXT_LABEL;
    }

    /** Effect icon scaled to {@code size}px. Draws nothing if it doesn't resolve. */
    public static void drawIcon(GuiGraphics g, String id, int x, int y, int size) {
        Holder<MobEffect> h = holder(id);
        if (h == null) return;
        try {
            TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(h);
            g.blit(x, y, 0, size, size, sprite);
        } catch (Exception ignored) {}
    }

    /** Visible level from the amplifier (0 -> "I"). Roman up to X, a number after that. */
    public static String level(int amplifier) {
        int n = amplifier + 1;
        String[] roman = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n <= roman.length ? roman[n - 1] : String.valueOf(n);
    }

    /** Ticks -> "5s", "1m 30s", "2h 5m". Negative = infinite. */
    public static String duration(int ticks) {
        if (ticks < 0) return "∞";
        double secs = ticks / 20.0;
        if (secs < 60) {
            return (secs == Math.floor(secs) ? String.valueOf((long) secs) : String.format(Locale.ROOT, "%.1f", secs)) + "s";
        }
        long t = Math.round(secs);
        long h = t / 3600, m = (t % 3600) / 60, s = t % 60;
        if (h > 0) return h + "h" + (m > 0 ? " " + m + "m" : "");
        return m + "m" + (s > 0 ? " " + s + "s" : "");
    }

    /** Probability 0..1 -> "50%" / "12.5%". */
    public static String percent(double chance) {
        double pct = Math.round(chance * 1000) / 10.0;
        return (pct == Math.floor(pct) ? String.valueOf((long) pct) : String.valueOf(pct)) + "%";
    }
}
