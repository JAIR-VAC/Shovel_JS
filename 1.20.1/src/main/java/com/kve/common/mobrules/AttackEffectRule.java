package com.kve.common.mobrules;

/** One attack effect: applied to whatever a configured mob hits in melee. Same fields as {@code KubeJSItemAttrExporter.FoodEffect}, so {@code KubeJSMobExporter} builds it straight from a {@code MobEntry#attackEffects} entry. */
public final class AttackEffectRule {

    public final String effectId;
    public final int durationTicks;
    public final int amplifier;
    public final float chance;

    public AttackEffectRule(String effectId, int durationTicks, int amplifier, float chance) {
        this.effectId = effectId;
        this.durationTicks = durationTicks;
        this.amplifier = amplifier;
        this.chance = chance;
    }
}
