package com.kve.common.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Immutable holder of ONE block-entity {@code CompoundTag} (chest contents, spawner config, sign text...),
 * kept in memory gzip-compressed instead of the live {@link CompoundTag}.
 * <p>
 * {@link StructureVoxelGrid#blockEntityNbt} is an unbounded {@code BlockPos -> nbt} map: a structure with
 * thousands of chests/spawners (a large scanned dungeon) can hold thousands of live tag trees in client
 * memory, and a chest full of items with NBT can take several KB as Java objects. Gzip (the codec
 * {@code NbtIo.writeCompressed()} uses for .nbt files) shrinks that to a fraction, at the cost of
 * (de)compressing on each read/write.
 * <p>
 * It always compresses, regardless of count: that way {@link StructureVoxelGrid} doesn't need to know how
 * many entries an editing session will end up with, and gzip on a few KB is negligible next to a
 * render/edit frame.
 */
public final class CompressedBlockEntity {

    private final byte[] gzipped;

    private CompressedBlockEntity(byte[] gzipped) {
        this.gzipped = gzipped;
    }

    /** Compresses {@code tag} (never null: callers handle "no nbt" by removing the map entry, not by storing an empty tag). */
    public static CompressedBlockEntity of(CompoundTag tag) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(64);
        try {
            NbtIo.writeCompressed(tag, baos);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new CompressedBlockEntity(baos.toByteArray());
    }

    /** Decompresses and returns a NEW tag instance; each call decodes from scratch, so callers never share the returned instance. */
    public CompoundTag get() {
        try {
            return NbtIo.readCompressed(new ByteArrayInputStream(gzipped), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Compressed size in bytes, for diagnostics/logging only. */
    public int compressedSizeBytes() {
        return gzipped.length;
    }
}
