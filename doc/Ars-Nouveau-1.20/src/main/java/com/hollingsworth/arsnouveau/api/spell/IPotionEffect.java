package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * 药水效果接口，提供统一的药水效果应用方法。
 */
public interface IPotionEffect {

    /**
     * 应用配置的药水效果（显示粒子）
     * @param entity 目标实体
     * @param potionEffect 药水效果类型
     * @param spellStats 法术统计
     */
    default void applyConfigPotion(LivingEntity entity, MobEffect potionEffect, SpellStats spellStats) {
        applyConfigPotion(entity, potionEffect, spellStats, true);
    }

    /**
     * 应用配置的药水效果
     * @param entity 目标实体
     * @param potionEffect 药水效果类型
     * @param spellStats 法术统计
     * @param showParticles 是否显示粒子效果
     */
    default void applyConfigPotion(LivingEntity entity, MobEffect potionEffect, SpellStats spellStats, boolean showParticles) {
        applyPotion(entity, potionEffect, spellStats, getBaseDuration(), getExtendTimeDuration(), showParticles);
    }

    /**
     * 应用药水效果
     * @param entity 目标实体
     * @param potionEffect 药水效果类型
     * @param stats 法术统计
     * @param baseDurationSeconds 基础时长（秒）
     * @param durationBuffSeconds 延长时长（秒）
     * @param showParticles 是否显示粒子效果
     */
    default void applyPotion(LivingEntity entity, MobEffect potionEffect, SpellStats stats, int baseDurationSeconds, int durationBuffSeconds, boolean showParticles) {
        if (entity == null)
            return;
        int ticks = baseDurationSeconds * 20 + durationBuffSeconds * stats.getDurationInTicks();
        int amp = (int) stats.getAmpMultiplier();
        entity.addEffect(new MobEffectInstance(potionEffect, ticks, amp, false, showParticles, true));
    }

    /**
     * 获取基础药水时长（秒）
     * @return 基础时长
     */
    int getBaseDuration();

    /**
     * 获取延长时长（秒）
     * @return 延长时长
     */
    int getExtendTimeDuration();
}