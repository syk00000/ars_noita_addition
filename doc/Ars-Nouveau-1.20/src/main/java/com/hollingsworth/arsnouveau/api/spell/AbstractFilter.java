package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * 过滤器魔符的抽象基类，继承自效果魔符并实现过滤器接口。
 * 用于从附属模组接口过滤器魔符以及创建自定义过滤器魔符。
 * 基于 TooManyGlyphs 模组实现。
 */
public abstract class AbstractFilter extends AbstractEffect implements IFilter {

    public AbstractFilter(ResourceLocation registryName, String name) {
        super(registryName, name);
    }

    /**
     * 获取默认魔力消耗，过滤器魔符不消耗魔力
     * @return 0
     */
    @Override
    public int getDefaultManaCost() {
        return 0;
    }

    /**
     * 获取兼容的增强魔符集合，过滤器魔符不兼容任何增强魔符
     * @return 空集合
     */
    @NotNull
    @Override
    protected Set<AbstractAugment> getCompatibleAugments() {
        return Set.of();
    }


    /**
     * 解析实体命中，检查过滤器条件。如果条件不满足则取消法术上下文。
     * 
     * @param rayTraceResult 实体命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     */
    @Override
    public void onResolveEntity(EntityHitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        if (!shouldResolveOnEntity(rayTraceResult, world)) spellContext.setCanceled(true, CancelReason.FILTER_FAILED);
    }

    /**
     * 解析方块命中，检查过滤器条件。如果条件不满足则取消法术上下文。
     * 
     * @param rayTraceResult 方块命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     */
    @Override
    public void onResolveBlock(BlockHitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        if (!shouldResolveOnBlock(rayTraceResult, world)) spellContext.setCanceled(true, CancelReason.FILTER_FAILED);
    }

}
