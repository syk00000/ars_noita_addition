package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import com.syk.ars_noita_addition.api.damage.EnhanceContext;
import com.syk.ars_noita_addition.api.damage.IDamageEnhancer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class EffectDamageBoost extends AbstractEffect implements IDamageEnhancer {

    public static final EffectDamageBoost INSTANCE = new EffectDamageBoost();
    public static final float DAMAGE_BONUS_PER_GLYPH = 2.5f;

    private EffectDamageBoost() {
        super(ArsNoitaAddition.prefix("effect_damage_boost"), "Damage Boost");
    }

    public static float getDamageBonusPerGlyph() {
        return DAMAGE_BONUS_PER_GLYPH;
    }

    @Override
    public int getDefaultManaCost() {
        return 40;
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.TWO;
    }

    @NotNull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf();
    }

    @Override
    public void onResolve(HitResult rayTraceResult, Level world, @NotNull LivingEntity shooter,
                          SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
    }

    @Override
    public float calculateDamageBonus(EnhanceContext context) {
        int count = 0;
        for (AbstractSpellPart part : context.resolver.spell.recipe) {
            if (part instanceof EffectDamageBoost) {
                count++;
            }
        }
        if (count == 0) return 0;
        return DAMAGE_BONUS_PER_GLYPH * count;
    }
}