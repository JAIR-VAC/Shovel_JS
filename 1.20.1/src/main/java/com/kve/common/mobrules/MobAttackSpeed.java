package com.kve.common.mobrules;

import com.kve.common.kubejs.KubeJSMobExporter;
import net.minecraft.world.entity.LivingEntity;

/**
 * Mob Editor attack speed. {@code generic.attack_speed} is only used by players: mob AI attacks at a fixed
 * interval ({@code MeleeAttackGoal} = 20 ticks, {@code RangedBowAttackGoal} = whatever the mob passes it),
 * so setting the attribute does nothing. Melee: MeleeAttackGoal mixin; bow:
 * {@link #applyToRangedGoals()} (public API).
 */
public final class MobAttackSpeed {
    private MobAttackSpeed() {}

    /** Attacks per second -> ticks between attacks (minimum 1); -1 if there is no value. */
    public static int intervalTicks(double attacksPerSecond) {
        if (Double.isNaN(attacksPerSecond) || attacksPerSecond <= 0) return -1;
        return Math.max(1, (int) Math.round(20.0 / attacksPerSecond));
    }

    static void applyToRangedGoals(net.minecraft.world.entity.Mob mob, double attacksPerSecond) {
        int t = intervalTicks(attacksPerSecond);
        if (t <= 0) return;
        for (var wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof net.minecraft.world.entity.ai.goal.RangedBowAttackGoal<?> bow) bow.setMinAttackInterval(t);
        }
    }

    /** Interval set in the Mob Editor for this mob, or -1 if none. */
    public static int configuredInterval(LivingEntity living) {
        KubeJSMobExporter.MobEntry e = MobTypeIds.entryFor(living);
        return e == null ? -1 : intervalTicks(e.attackSpeed);
    }
}
