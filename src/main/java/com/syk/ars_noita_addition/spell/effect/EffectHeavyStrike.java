package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import com.syk.ars_noita_addition.api.damage.EnhanceContext;
import com.syk.ars_noita_addition.api.damage.IDamageEnhancer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class EffectHeavyStrike extends AbstractEffect implements IDamageEnhancer {

    public static final EffectHeavyStrike INSTANCE = new EffectHeavyStrike();
    public static final float DAMAGE_BONUS_PER_GLYPH = 10.0f;
    public static final float SPEED_MODIFIER = 0.3f;

    private EffectHeavyStrike() {
        super(ArsNoitaAddition.prefix("effect_heavy_strike"), "Heavy Strike");
    }

    public static float getDamageBonusPerGlyph() {
        return DAMAGE_BONUS_PER_GLYPH;
    }

    public static float getSpeedModifier() {
        return SPEED_MODIFIER;
    }

    @Override
    public int getDefaultManaCost() {
        return 50;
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

    public void onResolveProjectile(EntityProjectileSpell projectile, Level world, @NotNull LivingEntity shooter,
                                    SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        if (world.isClientSide || projectile == null) {
            return;
        }

        projectile.setDeltaMovement(
                projectile.getDeltaMovement().x * SPEED_MODIFIER,
                projectile.getDeltaMovement().y * SPEED_MODIFIER,
                projectile.getDeltaMovement().z * SPEED_MODIFIER
        );
    }

    @Override
    public float calculateDamageBonus(EnhanceContext context) {
        int heavyStrikeCount = 0;
        for (AbstractSpellPart part : context.resolver.spell.recipe) {
            if (part instanceof EffectHeavyStrike) {
                heavyStrikeCount++;
            }
        }
        if (heavyStrikeCount == 0) return 0;
        return DAMAGE_BONUS_PER_GLYPH * heavyStrikeCount;
    }
}