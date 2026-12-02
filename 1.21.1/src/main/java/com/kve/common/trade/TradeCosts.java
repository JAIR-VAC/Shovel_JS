package com.kve.common.trade;

import com.kve.common.util.ItemExtraDataCodec;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.Optional;

/** 1.21: a {@link MerchantOffer}'s prices are {@link ItemCost} (item + count + component predicate), not ItemStack, and the offer is saved with {@link MerchantOffer#CODEC} instead of createTag()/new MerchantOffer(tag). */
public final class TradeCosts {
    private TradeCosts() {}

    public static ItemCost of(ItemStack stack) {
        DataComponentPredicate.Builder b = DataComponentPredicate.builder();
        for (var e : stack.getComponentsPatch().entrySet()) {
            e.getValue().ifPresent(v -> expect(b, e.getKey(), v));
        }
        return new ItemCost(stack.getItemHolder(), stack.getCount(), b.build());
    }

    @SuppressWarnings("unchecked")
    private static <T> void expect(DataComponentPredicate.Builder b, DataComponentType<T> type, Object value) {
        b.expect(type, (T) value);
    }

    /** Optional second price: empty if the stack is empty. */
    public static Optional<ItemCost> optional(ItemStack stack) {
        return stack == null || stack.isEmpty() ? Optional.empty() : Optional.of(of(stack));
    }

    public static MerchantOffer offer(ItemStack costA, ItemStack costB, ItemStack result, int maxUses, int xp, float priceMultiplier) {
        return new MerchantOffer(of(costA), optional(costB), result, maxUses, xp, priceMultiplier);
    }

    /** Offer -> NBT (null if it couldn't be encoded). */
    public static CompoundTag save(MerchantOffer offer) {
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, ItemExtraDataCodec.registryAccess());
        return MerchantOffer.CODEC.encodeStart(ops, offer).result()
                .filter(t -> t instanceof CompoundTag).map(t -> (CompoundTag) t).orElse(null);
    }

    /** NBT -> offer (null if it couldn't be read). */
    public static MerchantOffer load(CompoundTag tag) {
        if (tag == null) return null;
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, ItemExtraDataCodec.registryAccess());
        return MerchantOffer.CODEC.parse(ops, tag).result().orElse(null);
    }
}
