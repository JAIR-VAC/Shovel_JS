package com.kve.client.customitem;

import com.kve.CraftEditorMod;
import com.kve.common.Lang;
import com.kve.client.gui.properties.TexturePickerScreen;
import com.kve.common.config.KVEConfig;
import com.kve.common.customitem.ImportRoot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Two entry points, chosen by {@link KVEConfig#filePicker}: the OS-native dialog
 * ({@link #openNative()}, LWJGL tinyfd) and the in-game browser ({@link #openInGame()},
 * {@link TexturePickerScreen} anchored to {@link ImportRoot}). Callers outside this package
 * use {@link #open}, which picks one and falls back to the in-game browser the first time
 * tinyfd throws (macOS threading quirks, missing native lib, headless environments).
 * <p>
 * Also owns the live-preview texture lifecycle: it loads an arbitrary PNG from disk into a
 * renderable {@link ResourceLocation} before anything is exported, and releases it again so
 * repeated picks don't leak {@link DynamicTexture}s into video memory.
 */
public final class TexturePicker {

    private TexturePicker() {}

    public static void open(Screen current, Consumer<String> onPicked) {
        ImportRoot.ensureExists();
        if ("ingame".equals(KVEConfig.filePicker)) {
            openInGame(current, onPicked);
        } else {
            openNative(current, onPicked);
        }
    }

    private static void openNative(Screen current, Consumer<String> onPicked) {
        String picked;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer filters = stack.mallocPointer(1);
            filters.put(stack.UTF8("*.png"));
            filters.flip();
            picked = TinyFileDialogs.tinyfd_openFileDialog(
                    Lang.get("gui.kve.itemcreator.picker.native_title"),
                    null,
                    filters,
                    Lang.get("gui.kve.itemcreator.picker.png_filter"),
                    false);
        } catch (Throwable t) {
            CraftEditorMod.LOGGER.warn("[Shovel JS] Native texture picker failed, switching to in-game picker for this session: {}", t.toString());
            KVEConfig.filePicker = "ingame";
            openInGame(current, onPicked);
            return;
        }
        if (picked == null || picked.isBlank()) return;
        onPicked.accept(Path.of(picked).toAbsolutePath().toString());
    }

    private static void openInGame(Screen current, Consumer<String> onPicked) {
        Minecraft.getInstance().setScreen(new TexturePickerScreen(current,
                relPath -> ImportRoot.resolveSafe(ImportRoot.root(), relPath)
                        .ifPresent(p -> onPicked.accept(p.toString()))));
    }

    public static Optional<ResourceLocation> loadPreview(Path pngFile) {
        if (pngFile == null || !Files.isRegularFile(pngFile)) return Optional.empty();
        try (InputStream in = Files.newInputStream(pngFile)) {
            NativeImage img = NativeImage.read(in);
            DynamicTexture tex;
            try {
                tex = new DynamicTexture(img);
            } catch (RuntimeException ex) {
                img.close();
                throw ex;
            }
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(CraftEditorMod.NS, "preview/" + UUID.randomUUID());
            Minecraft.getInstance().getTextureManager().register(loc, tex);
            return Optional.of(loc);
        } catch (IOException | RuntimeException ex) {
            CraftEditorMod.LOGGER.warn("[Shovel JS] Could not load texture preview {}: {}", pngFile, ex.getMessage());
            return Optional.empty();
        }
    }

    public static void releasePreview(ResourceLocation loc) {
        if (loc == null) return;
        try {
            Minecraft.getInstance().getTextureManager().release(loc);
        } catch (Exception ex) {
            CraftEditorMod.LOGGER.warn("[Shovel JS] Could not release texture preview {}: {}", loc, ex.getMessage());
        }
    }
}
