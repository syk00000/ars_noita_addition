package com.syk.ars_noita_addition.mixin;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.syk.ars_noita_addition.api.damage.NoitaDamageProperty;
import com.syk.ars_noita_addition.spell.effect.EffectHeavyStrike;
import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(EntityProjectileSpell.class)
public class EntityProjectileSpellMixin {

    private static final Logger LOGGER = LoggerFactory.getLogger(EntityProjectileSpellMixin.class);
    private static final Set<Integer> HEAVY_STRIKE_APPLIED = ConcurrentHashMap.newKeySet();

    @Shadow
    public SpellResolver spellResolver;

    @Inject(
        method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at = @At("RETURN")
    )
    private void onProjectileCreated(EntityType<? extends EntityProjectileSpell> entityType, Level world, SpellResolver resolver, CallbackInfo ci) {
        storeNoitaDamageProperty();
    }

    @Inject(
        method = "<init>(Lnet/minecraft/world/level/Level;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at = @At("RETURN")
    )
    private void onProjectileCreated(Level world, SpellResolver resolver, CallbackInfo ci) {
        storeNoitaDamageProperty();
    }

    private void storeNoitaDamageProperty() {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        if (self.level().isClientSide()) return;
        if (spellResolver == null) return;
        
        Spell spell = spellResolver.spellContext.getSpell();
        if (spell == null || spell.recipe == null) return;
        
        StringBuilder recipeStr = new StringBuilder();
        int damageGlyphCount = 0;
        int heavyStrikeCount = 0;
        float heavyStrikeBonus = 0f;
        
        for (AbstractSpellPart part : spell.recipe) {
            String name = part.getRegistryName() != null ? part.getRegistryName().getPath() : part.getClass().getSimpleName();
            if (recipeStr.length() > 0) {
                recipeStr.append(" → ");
            }
            recipeStr.append(name);
            
            if (part instanceof IDamageEffect && !(part instanceof EffectSpellToPower)) {
                damageGlyphCount++;
            }
            if (part instanceof EffectHeavyStrike) {
                heavyStrikeCount++;
            }
        }
        
        LOGGER.info("[魔弹生成] ID={}, 当前阶段配方: {}", self.getId(), recipeStr.toString());
        
        if (damageGlyphCount == 0) return;
        
        if (heavyStrikeCount > 0) {
            heavyStrikeBonus = damageGlyphCount * EffectHeavyStrike.getDamageBonusPerGlyph();
        }
        
        LivingEntity caster = spellResolver.spellContext.getUnwrappedCaster();
        float playerSpellPower = 0f;
        if (caster != null) {
            try {
                playerSpellPower = (float) caster.getAttributeValue(PerkAttributes.SPELL_DAMAGE_BONUS.get());
            } catch (Exception e) {
                playerSpellPower = 0f;
            }
        }
        
        float totalDamage = damageGlyphCount * (5.0f + playerSpellPower) + heavyStrikeBonus;
        
        NoitaDamageProperty damage = new NoitaDamageProperty(totalDamage, "physical");
        CompoundTag extra = new CompoundTag();
        extra.putInt("damage_glyph_count", damageGlyphCount);
        extra.putInt("heavy_strike_count", heavyStrikeCount);
        extra.putFloat("base_damage_per_glyph", 5.0f);
        extra.putFloat("heavy_strike_bonus", heavyStrikeBonus);
        extra.putFloat("player_spell_power", playerSpellPower);
        damage.setExtraData(extra);
        
        self.getPersistentData().put("noita_damage", damage.serializeNBT());
    }

    @Inject(
        method = "tick",
        at = @At("HEAD")
    )
    private void onTick(CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        if (self.level().isClientSide()) return;
        
        int id = self.getId();
        
        if (!HEAVY_STRIKE_APPLIED.contains(id)) {
            if (spellResolver != null) {
                Spell spell = spellResolver.spellContext.getSpell();
                if (spell != null && spell.recipe != null) {
                    int heavyStrikeCount = 0;
                    for (AbstractSpellPart part : spell.recipe) {
                        if (part instanceof EffectHeavyStrike) {
                            heavyStrikeCount++;
                        }
                    }
                    if (heavyStrikeCount > 0) {
                        float modifier = (float) Math.pow(EffectHeavyStrike.getSpeedModifier(), heavyStrikeCount);
                        Vec3 currentMotion = self.getDeltaMovement();
                        Vec3 newMotion = currentMotion.scale(modifier);
                        self.setDeltaMovement(newMotion);
                        HEAVY_STRIKE_APPLIED.add(id);
                    }
                }
            }
        }
    }

    @Inject(
        method = "onHit",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onHit(HitResult result, CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        
        if (self.level().isClientSide()) {
            return;
        }
        
        if (self.getPersistentData().getBoolean("spell_to_power_active")) {
            boolean handled = EffectSpellToPower.handleProjectileHit(self, result);
            if (handled) {
                ci.cancel();
            }
        }
    }
}