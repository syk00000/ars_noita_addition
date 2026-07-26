package com.hollingsworth.arsnouveau.common.spell.augment;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.common.lib.GlyphLib;

/**
 * 加速增益类，继承自AbstractAugment抽象类
 * 用于增加投射法术的速度
 */
public class AugmentAccelerate extends AbstractAugment {

    // 使用单例模式创建该类的唯一实例
    public static AugmentAccelerate INSTANCE = new AugmentAccelerate();

    // 私有构造函数，防止外部实例化
    private AugmentAccelerate() {
        // 调用父类构造函数，传入增益ID和名称
        super(GlyphLib.AugmentAccelerateID, "Accelerate");
    }

    @Override
    public SpellStats.Builder applyModifiers(SpellStats.Builder builder, AbstractSpellPart spellPart) {
        builder.addAccelerationModifier(1.0F);
        return super.applyModifiers(builder, spellPart);
    }

    @Override
    public int getDefaultManaCost() {
        return 10;
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.TWO;
    }

    @Override
    public String getBookDescription() {
        return "Increases the speed of projectile spells.";
    }
}
