package com.kve.client.fun;

import com.kve.common.itemrules.ItemIds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/** What differs between Forge 1.20.1 and NeoForge 1.21.1 for the randomizer. */
@OnlyIn(Dist.CLIENT)
final class FunCompat {

    private FunCompat() {}

    record RecipeView(ResourceLocation id, Recipe<?> recipe, ItemStack result, List<Ingredient> ingredients) {}

    static List<RecipeView> recipes() {
        Minecraft mc = Minecraft.getInstance();
        RecipeManager mgr = mc.getConnection() != null ? mc.getConnection().getRecipeManager()
                : mc.level != null ? mc.level.getRecipeManager() : null;
        RegistryAccess access = mc.getConnection() != null ? mc.getConnection().registryAccess()
                : mc.level != null ? mc.level.registryAccess() : RegistryAccess.EMPTY;
        List<RecipeView> out = new ArrayList<>();
        if (mgr == null) return out;
        for (RecipeHolder<?> h : mgr.getRecipes()) {
            Recipe<?> r = h.value();
            ItemStack result;
            try { result = r.getResultItem(access); } catch (Throwable t) { continue; }
            List<Ingredient> ings;
            try { ings = new ArrayList<>(r.getIngredients()); } catch (Throwable t) { ings = List.of(); }
            out.add(new RecipeView(h.id(), r, result == null ? ItemStack.EMPTY : result, ings));
        }
        return out;
    }

    /** Default (summed) value of an item attribute; NaN if it doesn't have it. */
    static double itemAttribute(Item item, String attrKey) {
        ItemStack stack = new ItemStack(item);
        double sum = Double.NaN;
        try {
            ItemAttributeModifiers mods = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            if (mods.modifiers().isEmpty()) mods = item.getDefaultAttributeModifiers(stack);
            for (ItemAttributeModifiers.Entry e : mods.modifiers()) {
                String key = e.attribute().unwrapKey().map(k -> k.location().toString()).orElse("");
                if (!key.equals(attrKey) || e.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) continue;
                sum = (Double.isNaN(sum) ? 0 : sum) + e.modifier().amount();
            }
        } catch (Throwable ignored) {
            return Double.NaN;
        }
        return sum;
    }

    static boolean isArmorSlot(Item item) {
        return ItemIds.naturalSlot(new ItemStack(item)).isArmor();
    }

    static String slotName(Item item) {
        return ItemIds.naturalSlot(new ItemStack(item)).getName();
    }

    /** Progression bonus by tool material (wood 0 ... netherite 4). */
    static int tierBonus(Item item) {
        if (item instanceof TieredItem t) {
            try { return Math.max(0, Math.round(t.getTier().getAttackDamageBonus())); } catch (Throwable ignored) { }
        }
        return 0;
    }

    /** Base value of a mob attribute; NaN if the type lacks that attribute or is not a living entity. */
    @SuppressWarnings("unchecked")
    static double mobBase(EntityType<?> type, String which) {
        try {
            if (!DefaultAttributes.hasSupplier(type)) return Double.NaN;
            AttributeSupplier sup = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
            Holder<Attribute> a = switch (which) {
                case "health" -> Attributes.MAX_HEALTH;
                case "damage" -> Attributes.ATTACK_DAMAGE;
                case "speed" -> Attributes.MOVEMENT_SPEED;
                case "armor" -> Attributes.ARMOR;
                default -> null;
            };
            if (a == null || !sup.hasAttribute(a)) return Double.NaN;
            return sup.getBaseValue(a);
        } catch (Throwable t) {
            return Double.NaN;
        }
    }

    /**
     * What gear suits the mob: 0 none, 1 armor only (it brings its own weapon: skeletons,
     * illagers, piglins), 2 armor and sword (zombies). Creates a loose entity to check its class.
     */
    static int gearKind(EntityType<?> type) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        net.minecraft.world.entity.Entity e;
        try { e = type.create(mc.level); } catch (Throwable t) { return 0; }
        if (e == null) return 0;
        try {
            if (e instanceof net.minecraft.world.entity.monster.Zombie) return 2;
            if (e instanceof net.minecraft.world.entity.monster.AbstractSkeleton
                    || e instanceof net.minecraft.world.entity.monster.AbstractIllager
                    || e instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin) return 1;
            return 0;
        } finally {
            e.discard();
        }
    }

    private static final TagKey<EntityType<?>> C_BOSSES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));
    private static final TagKey<EntityType<?>> FORGE_BOSSES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "bosses"));

    static boolean isBossTagged(EntityType<?> type) {
        try { return type.is(C_BOSSES) || type.is(FORGE_BOSSES); } catch (Throwable t) { return false; }
    }
}
