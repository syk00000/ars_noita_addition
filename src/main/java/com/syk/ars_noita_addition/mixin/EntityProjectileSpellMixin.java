package com.syk.ars_noita_addition.mixin;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.setup.registry.DamageTypesRegistry;
import com.syk.ars_noita_addition.api.damage.INoitaDamageProvider;
import com.syk.ars_noita_addition.api.damage.NoitaDamageProperty;
import com.syk.ars_noita_addition.api.damage.NoitaDamageRegistry;
import com.syk.ars_noita_addition.spell.effect.EffectHeavyStrike;
import com.syk.ars_noita_addition.spell.effect.EffectRebound;
import com.syk.ars_noita_addition.spell.effect.EffectSawblade;
import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(EntityProjectileSpell.class)
public class EntityProjectileSpellMixin {

    private static final Set<Integer> HEAVY_STRIKE_APPLIED = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> BOUNCE_PROCESSED_THIS_TICK = ConcurrentHashMap.newKeySet();

    @Shadow
    public SpellResolver spellResolver;

    @Shadow
    public int pierceLeft;

    @Inject(
        method = "<init>(Lnet/minecraft/world/level/Level;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at = @At("RETURN")
    )
    private void onProjectileCreated(Level world, SpellResolver resolver, CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        if (self.level().isClientSide()) return;

        storeNoitaDamageProperty(self);
        checkAndMarkEffects(self);
    }

    @Inject(
        method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at = @At("RETURN")
    )
    private void onProjectileCreatedWithType(EntityType<? extends EntityProjectileSpell> entityType, Level world, SpellResolver resolver, CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        if (self.level().isClientSide()) return;

        storeNoitaDamageProperty(self);
        checkAndMarkEffects(self);
    }

    private void storeNoitaDamageProperty(EntityProjectileSpell self) {
        if (spellResolver == null) return;

        Spell spell = spellResolver.spellContext.getSpell();
        if (spell == null || spell.recipe == null) return;

        float totalDamage = 0f;
        int damageSourceCount = 0;
        int heavyStrikeCount = 0;
        float playerSpellPower = 0f;

        LivingEntity caster = spellResolver.spellContext.getUnwrappedCaster();
        if (caster != null) {
            try {
                playerSpellPower = (float) caster.getAttributeValue(PerkAttributes.SPELL_DAMAGE_BONUS.get());
            } catch (Exception e) {
                playerSpellPower = 0f;
            }
        }

        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSpellToPower) continue;

            float baseDamage = 5.0f;
            boolean isDamageSource = false;

            try {
                if (part instanceof INoitaDamageProvider provider) {
                    baseDamage = provider.getNoitaBaseDamage();
                    isDamageSource = true;
                } else if (part instanceof IDamageEffect) {
                    baseDamage = NoitaDamageRegistry.getBaseDamage(part);
                    isDamageSource = true;
                }
            } catch (Exception e) {
                baseDamage = 5.0f;
                if (part instanceof INoitaDamageProvider || part instanceof IDamageEffect) {
                    isDamageSource = true;
                }
            }

            if (isDamageSource) {
                totalDamage += baseDamage + playerSpellPower;
                damageSourceCount++;
            }

            if (part instanceof EffectHeavyStrike) {
                heavyStrikeCount++;
            }
        }

        if (damageSourceCount == 0) {
            return;
        }

        if (heavyStrikeCount > 0) {
            float damagePerSource = totalDamage / damageSourceCount;
            float heavyStrikeBonus = damagePerSource * 10.0f * heavyStrikeCount;
            totalDamage += heavyStrikeBonus;
        }

        NoitaDamageProperty damage = new NoitaDamageProperty(totalDamage, "physical");
        CompoundTag extra = new CompoundTag();
        extra.putInt("damage_source_count", damageSourceCount);
        extra.putInt("heavy_strike_count", heavyStrikeCount);
        extra.putFloat("player_spell_power", playerSpellPower);
        extra.putFloat("total_damage", totalDamage);
        damage.setExtraData(extra);

        self.getPersistentData().put("noita_damage", damage.serializeNBT());
    }

    private void checkAndMarkEffects(EntityProjectileSpell self) {
        if (spellResolver == null) return;

        Spell spell = spellResolver.spellContext.getSpell();
        if (spell == null || spell.recipe == null) return;

        boolean hasSawblade = false;
        boolean hasRebound = false;
        int reboundCount = 0;
        LivingEntity caster = spellResolver.spellContext.getUnwrappedCaster();

        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSawblade) {
                hasSawblade = true;
            }
            if (part instanceof EffectRebound) {
                hasRebound = true;
                reboundCount += EffectRebound.DEFAULT_BOUNCE_COUNT;
            }
        }

        if (hasSawblade && caster != null) {
            EffectSawblade.markProjectile(self, caster);
        }

        if (hasRebound && caster != null) {
            if (!hasSawblade) {
                EffectRebound.setBounceProperties(self, caster, 0, false);
            }
            EffectRebound.addBounceCount(self, reboundCount);
        }

        if (EffectRebound.hasRebound(self)) {
            int bounceCount = EffectRebound.getRemainingBounces(self);
            self.pierceLeft = bounceCount + 1;
        }
    }

    @Inject(
        method = "tick",
        at = @At("HEAD")
    )
    private void onTick(CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;

        if (self.level().isClientSide()) return;

        int id = self.getId();

        BOUNCE_PROCESSED_THIS_TICK.remove(id);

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

        int id = self.getId();

        boolean isSpellToPower = self.getPersistentData().getBoolean(EffectSpellToPower.KEY_ACTIVE);

        if (isSpellToPower) {
            float damage = self.getPersistentData().getFloat(EffectSpellToPower.KEY_DAMAGE);
            if (damage > 0 && !self.getPersistentData().getBoolean(EffectSpellToPower.KEY_DAMAGE_DONE)) {
                if (result instanceof EntityHitResult entityResult) {
                    if (entityResult.getEntity() instanceof LivingEntity target) {
                        LivingEntity caster = EffectSpellToPower.getCasterFromProjectile(self);
                        DamageSource source = DamageUtil.source(
                            self.level(),
                            DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
                            caster instanceof Player ? (Player) caster : null
                        );
                        target.hurt(source, damage);
                        self.getPersistentData().putBoolean(EffectSpellToPower.KEY_DAMAGE_DONE, true);
                    }
                }
            }
        }

        if (EffectRebound.hasRebound(self)) {
            if (BOUNCE_PROCESSED_THIS_TICK.contains(id)) {
                return;
            }

            EffectRebound.handleHit(self, result);

            int afterBounce = EffectRebound.getRemainingBounces(self);
            if (afterBounce > 0) {
                self.pierceLeft = afterBounce + 1;
            } else {
                self.pierceLeft = 0;
            }

            BOUNCE_PROCESSED_THIS_TICK.add(id);
        }
    }

    @Inject(
        method = "onHit",
        at = @At(
            value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/common/entity/EntityProjectileSpell;attemptRemoval()V",
            shift = At.Shift.BEFORE
        ),
        cancellable = true
    )
    private void onAttemptRemoval(CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;

        if (EffectRebound.hasRebound(self)) {
            int remaining = EffectRebound.getRemainingBounces(self);
            if (remaining > 0) {
                ci.cancel();
            }
        }
    }

    @Inject(
        method = "setRemoved",
        at = @At("HEAD")
    )
    private void onSetRemoved(CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        int id = self.getId();

        EffectSpellToPower.cleanupProjectile(self);
        EffectRebound.cleanupProjectile(self);
        EffectSawblade.cleanupProjectile(self);

        HEAVY_STRIKE_APPLIED.remove(id);
        BOUNCE_PROCESSED_THIS_TICK.remove(id);
    }
}