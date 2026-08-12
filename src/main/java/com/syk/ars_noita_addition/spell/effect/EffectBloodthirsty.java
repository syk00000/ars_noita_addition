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

public class EffectBloodthirsty extends AbstractEffect implements IDamageEnhancer {

    public static final EffectBloodthirsty INSTANCE = new EffectBloodthirsty();

    public static final float SPELL_POWER_BONUS = 7.5f;

    private EffectBloodthirsty() {
        super(ArsNoitaAddition.prefix("effect_bloodthirsty"), "Bloodthirsty");
    }

    @Override
    public int getDefaultManaCost() {
        return 60;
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
        return SPELL_POWER_BONUS;
    }

    @Override
    public int getPriority() {
        return 0;
    }
}