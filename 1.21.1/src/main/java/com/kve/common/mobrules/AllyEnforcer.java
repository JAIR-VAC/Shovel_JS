package com.kve.common.mobrules;

import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.bus.api.SubscribeEvent;

public final class AllyEnforcer {

    private AllyEnforcer() {}

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!AllyRequirements.anyRegistered()) return;

        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget == null) return;

        String entityTypeId = MobTypeIds.idOf(entity);
        String targetTypeId = MobTypeIds.idOf(newTarget);
        if (entityTypeId == null || targetTypeId == null) return;

        if (!AllyRequirements.areAllies(entityTypeId, targetTypeId)) return;

        event.setNewAboutToBeSetTarget(null);
    }

    /**
     * Safety net for attacks against an ally that get past {@link #onChangeTarget()} (see class doc), e.g. a
     * player attacking manually, or modded AI that bypasses vanilla's target selectors. Uses
     * {@link LivingAttackEvent} rather than {@code LivingHurtEvent}: it fires before damage/knockback and
     * is cancelable, so the attack doesn't happen at all (no damage, knockback or hurt sound).
     */
    @SubscribeEvent
    public static void onLivingAttack(LivingIncomingDamageEvent event) {
        if (!AllyRequirements.anyRegistered()) return;

        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        Entity attackerEntity = event.getSource().getEntity();
        if (!(attackerEntity instanceof LivingEntity attacker)) return;

        String attackerTypeId = MobTypeIds.idOf(attacker);
        String victimTypeId = MobTypeIds.idOf(victim);
        if (attackerTypeId == null || victimTypeId == null) return;

        if (!AllyRequirements.areAllies(attackerTypeId, victimTypeId)) return;

        event.setCanceled(true);

        if (attacker instanceof Mob attackerMob && attackerMob.getTarget() == victim) {
            attackerMob.setTarget(null);
        }
        if (victim instanceof Mob victimMob && victimMob.getTarget() == attacker) {
            victimMob.setTarget(null);
        }
    }
}
