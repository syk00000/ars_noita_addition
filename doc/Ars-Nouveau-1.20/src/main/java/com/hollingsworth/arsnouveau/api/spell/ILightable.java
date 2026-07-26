package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * 可被照亮接口，实现此接口的方块或实体可以响应光照法术。
 */
public interface ILightable {

    /**
     * 当光照法术施放到此方块或实体上时调用。
     * 
     * @param rayTraceResult 命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param augments 法术统计（增强信息）
     * @param spellContext 法术上下文
     */
    void onLight(HitResult rayTraceResult, Level world, LivingEntity shooter, SpellStats augments, SpellContext spellContext);
}