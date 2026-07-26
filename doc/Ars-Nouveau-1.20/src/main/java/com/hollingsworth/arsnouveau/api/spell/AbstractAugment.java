package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.item.ISpellModifier;
import com.hollingsworth.arsnouveau.common.util.SpellPartConfigUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * 增强魔符的抽象基类，继承自魔符基类并实现法术修饰器接口。
 * 增强魔符不直接造成效果，而是修改形态魔符或效果魔符的行为（如增加伤害、范围等）。
 */
public abstract class AbstractAugment extends AbstractSpellPart implements ISpellModifier {

    public AbstractAugment(String tag, String description) {
        super(tag, description);
    }

    public AbstractAugment(ResourceLocation tag, String description) {
        super(tag, description);
    }

    /**
     * 获取类型索引，增强魔符为5
     * @return 类型索引：5
     */
    @Override
    public Integer getTypeIndex() {
        return 5;
    }

    /**
     * 获取兼容的增强魔符集合，增强魔符默认不兼容任何增强魔符
     * @return 空集合
     */
    @NotNull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf();
    }

    /**
     * 获取此增强魔符应用到指定魔符时的魔力消耗。
     * 
     * 注意：此方法访问的是**其他魔符**的AugmentCosts映射，而非自己的。
     * 这是因为形态魔符和效果魔符存储了增强魔符应用到它们时的消耗配置。
     * 例如，Break效果的增强消耗存储在Break魔符中。
     * 因此，此方法会获取Break魔符的AugmentCosts映射，并查找此增强魔符应用到Break时的消耗。
     * 
     * @param spellPart 被增强的魔符
     * @return 应用此增强魔符的消耗
     */
    public int getCostForPart(AbstractSpellPart spellPart) {
        if(spellPart instanceof AbstractAugment)
            return this.getCastingCost();
        SpellPartConfigUtil.AugmentCosts augmentCosts = spellPart.augmentCosts;
        if(augmentCosts == null){
            return this.getCastingCost();
        }
        return augmentCosts.getAugmentCost(spellPart.getRegistryName(), this.getCastingCost());
    }

    /**
     * 应用修饰器，修改法术统计。
     * 子类应重写此方法以实现具体的修饰逻辑（如增加伤害、范围等）。
     * 
     * @param builder 法术统计构建器
     * @param spellPart 被增强的魔符
     * @param rayTraceResult 命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param spellContext 法术上下文
     * @return 修改后的法术统计构建器
     */
    public SpellStats.Builder applyModifiers(SpellStats.Builder builder, AbstractSpellPart spellPart, HitResult rayTraceResult, Level world, LivingEntity shooter, SpellContext spellContext) {
        return applyModifiers(builder, spellPart);
    }

    /**
     * 已废弃的修饰方法，仅保留兼容性
     */
    @Deprecated
    public SpellStats.Builder applyModifiers(SpellStats.Builder builder, AbstractSpellPart spellPart){
        return builder;
    }
}
