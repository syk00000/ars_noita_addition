package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * 形态魔符的抽象基类，继承自魔符基类。
 * 形态魔符决定法术的施放方式，如创建弹射物、触碰效果、自我效果等。
 * 每个法术必须以形态魔符开头。
 */
public abstract class AbstractCastMethod extends AbstractSpellPart {

    public AbstractCastMethod(String tag, String description) {
        super(tag, description);
    }

    public AbstractCastMethod(ResourceLocation tag, String description) {
        super(tag, description);
    }

    /**
     * 获取类型索引，形态魔符为1
     * @return 类型索引：1
     */
    @Override
    public Integer getTypeIndex() {
        return 1;
    }


    /**
     * 当法术在空气中施放时调用。在物品上下文，这是玩家右键空气时调用。
     * 
     * @param stack 物品栈（可能为null）
     * @param playerEntity 施法者
     * @param world 世界对象
     * @param spellStats 法术统计
     * @param context 法术上下文
     * @param resolver 法术解析器
     * @return 施法结果类型
     */
    public abstract CastResolveType onCast(@Nullable ItemStack stack, LivingEntity playerEntity, Level world, SpellStats spellStats, SpellContext context, SpellResolver resolver);

    /**
     * 当法术在方块上施放时调用（使用UseOnContext）。
     * 
     * @param context 使用上下文
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     * @return 施法结果类型
     */
    public abstract CastResolveType onCastOnBlock(UseOnContext context, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver);

    /**
     * 当法术在方块上施放时调用（使用BlockHitResult）。
     * 
     * @param blockRayTraceResult 方块命中结果
     * @param caster 施法者
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     * @return 施法结果类型
     */
    public abstract CastResolveType onCastOnBlock(BlockHitResult blockRayTraceResult, LivingEntity caster, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver);

    /**
     * 当法术在实体上施放时调用。
     * 
     * @param stack 物品栈（可能为null）
     * @param caster 施法者
     * @param target 目标实体
     * @param hand 交互手
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     * @return 施法结果类型
     */
    public abstract CastResolveType onCastOnEntity(@Nullable ItemStack stack, LivingEntity caster, Entity target, InteractionHand hand, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver);

    @Override
    public void buildConfig(ForgeConfigSpec.Builder builder) {
        super.buildConfig(builder);
        Map<ResourceLocation, Integer> defaultAugmentLimits = new HashMap<>();
        addDefaultAugmentLimits(defaultAugmentLimits);
        buildAugmentLimitsConfig(builder, defaultAugmentLimits);

        Map<ResourceLocation, Integer> defaultAugmentCosts = new HashMap<>();
        addAugmentCostOverrides(defaultAugmentCosts);
        buildAugmentCostOverrideConfig(builder, defaultAugmentCosts);
    }
}
