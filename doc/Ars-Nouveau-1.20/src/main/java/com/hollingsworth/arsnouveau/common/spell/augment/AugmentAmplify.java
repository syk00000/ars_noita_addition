package com.hollingsworth.arsnouveau.common.spell.augment;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.common.lib.GlyphLib;

/**
 * 一个继承自AbstractAugment的类，用于实现"Amplify"（增幅）法术强化效果
 */
public class AugmentAmplify extends AbstractAugment {
    // 创建该类的单例实例
    public static AugmentAmplify INSTANCE = new AugmentAmplify();


    /**
     * 私有构造函数，用于初始化AugmentAmplify实例
     * @param id 增强效果的ID，来自GlyphLib类
     * @param name 增强效果的名称
     */
    private AugmentAmplify() {
        super(GlyphLib.AugmentAmplifyID, "Amplify");
    }

    /**
     * 获取此增强效果的默认法力消耗值
     * @return 返回20作为默认法力消耗
     */
    @Override
    public int getDefaultManaCost() {
        return 20;
    }

    /**
     * 获取此增强效果的默认等级
     * @return 返回SpellTier.ONE，表示为一级法术强化
     */
    @Override
    public SpellTier defaultTier() {
        return SpellTier.ONE;
    }

    @Override
    public SpellStats.Builder applyModifiers(SpellStats.Builder builder, AbstractSpellPart spellPart) {
        builder.addAmplification(1.0);
        return super.applyModifiers(builder, spellPart);
    }

    @Override
    public String getBookDescription() {
        return "Additively increases the power of most spell effects. Can increase the harvest level of Break and increases the damage of spells.";
    }
}
