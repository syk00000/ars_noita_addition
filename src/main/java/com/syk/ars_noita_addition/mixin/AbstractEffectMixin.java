package com.syk.ars_noita_addition.mixin;

import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.syk.ars_noita_addition.api.damage.DamageEnhanceManager;
import com.syk.ars_noita_addition.api.damage.EnhanceContext;
import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

@Mixin(AbstractEffect.class)
public class AbstractEffectMixin {

    private static Method SET_DAMAGE_MODIFIER_METHOD;
    private static boolean REFLECTION_INITIALIZED = false;

    private static void initReflection() {
        if (REFLECTION_INITIALIZED) return;
        try {
            SET_DAMAGE_MODIFIER_METHOD = SpellStats.class.getDeclaredMethod("setDamageModifier", double.class);
            SET_DAMAGE_MODIFIER_METHOD.setAccessible(true);
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        }
        REFLECTION_INITIALIZED = true;
    }

    @Inject(
        method = "onResolve",
        at = @At("HEAD"),
        remap = false
    )
    private void onResolve(HitResult hitResult, Level level, LivingEntity shooter,
                           SpellStats spellStats, SpellContext spellContext,
                           SpellResolver resolver, CallbackInfo ci) {
        Object self = this;

        if (!(self instanceof IDamageEffect)) {
            return;
        }

        if (self instanceof EffectSpellToPower) {
            return;
        }

        if (spellStats == null || resolver == null || resolver.spell == null || resolver.spell.recipe == null) {
            return;
        }

        int damageGlyphCount = 0;
        for (AbstractSpellPart part : resolver.spell.recipe) {
            if (part instanceof IDamageEffect && !(part instanceof EffectSpellToPower)) {
                damageGlyphCount++;
            }
        }

        if (damageGlyphCount == 0) return;

        EnhanceContext context = new EnhanceContext(
            hitResult, level, shooter, spellStats, spellContext, resolver,
            damageGlyphCount, (float) spellStats.getDamageModifier()
        );

        float totalBonus = DamageEnhanceManager.calculateTotalBonus(context);

        if (totalBonus != 0) {
            double current = spellStats.getDamageModifier();
            initReflection();
            if (SET_DAMAGE_MODIFIER_METHOD != null) {
                try {
                    SET_DAMAGE_MODIFIER_METHOD.invoke(spellStats, current + totalBonus);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}