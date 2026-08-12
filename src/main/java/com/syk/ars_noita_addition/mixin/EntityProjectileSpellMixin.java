package com.syk.ars_noita_addition.mixin;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.setup.registry.DamageTypesRegistry;
import com.syk.ars_noita_addition.api.damage.EnhanceContext;
import com.syk.ars_noita_addition.api.damage.IDamageEnhancer;
import com.syk.ars_noita_addition.api.damage.INoitaDamageProvider;
import com.syk.ars_noita_addition.api.damage.NoitaDamageProperty;
import com.syk.ars_noita_addition.api.damage.NoitaDamageRegistry;
import com.syk.ars_noita_addition.spell.effect.EffectBloodthirsty;
import com.syk.ars_noita_addition.spell.effect.EffectHeavyStrike;
import com.syk.ars_noita_addition.spell.effect.EffectRebound;
import com.syk.ars_noita_addition.spell.effect.EffectSawblade;
import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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

    @Shadow
    public SpellResolver spellResolver;

    @Shadow
    public int pierceLeft;

    @Inject(
        method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at = @At("RETURN")
    )
    private void onProjectileCreated(EntityType<? extends EntityProjectileSpell> entityType, Level world, SpellResolver resolver, CallbackInfo ci) {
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
        float playerSpellPower = 0f;
        float spellPowerBonus = 0f;
        boolean hasSpellToPower = false;

        LivingEntity caster = spellResolver.spellContext.getUnwrappedCaster();
        if (caster != null) {
            try {
                playerSpellPower = (float) caster.getAttributeValue(PerkAttributes.SPELL_DAMAGE_BONUS.get());
            } catch (Exception e) {
                playerSpellPower = 0f;
            }
        }

        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof IDamageEnhancer enhancer) {
                EnhanceContext context = new EnhanceContext(
                        null, null, caster,
                        null, null, spellResolver,
                        0, 0
                );
                spellPowerBonus += enhancer.calculateDamageBonus(context);
            }
        }

        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSpellToPower) {
                hasSpellToPower = true;
                continue;
            }

            if (part instanceof EffectHeavyStrike) {
                continue;
            }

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
                totalDamage += baseDamage + playerSpellPower + spellPowerBonus;
                damageSourceCount++;
            }
        }

        if (hasSpellToPower && damageSourceCount == 0) {
            NoitaDamageProperty placeholder = new NoitaDamageProperty(0f, "physical");
            CompoundTag extra = new CompoundTag();
            extra.putBoolean("spell_to_power_placeholder", true);
            placeholder.setExtraData(extra);
            self.getPersistentData().put("noita_damage", placeholder.serializeNBT());
            return;
        }

        if (damageSourceCount == 0) {
            return;
        }

        NoitaDamageProperty damage = new NoitaDamageProperty(totalDamage, "physical");
        CompoundTag extra = new CompoundTag();
        extra.putInt("damage_source_count", damageSourceCount);
        extra.putFloat("player_spell_power", playerSpellPower);
        extra.putFloat("spell_power_bonus", spellPowerBonus);
        extra.putFloat("total_damage", totalDamage);
        damage.setExtraData(extra);

        self.getPersistentData().put("noita_damage", damage.serializeNBT());
    }

    private void checkAndMarkEffects(EntityProjectileSpell self) {
        if (self.getPersistentData().getBoolean("effects_marked")) {
            return;
        }
        self.getPersistentData().putBoolean("effects_marked", true);

        if (spellResolver == null) return;

        Spell spell = spellResolver.spellContext.getSpell();
        if (spell == null || spell.recipe == null) return;

        boolean hasSawblade = false;
        boolean hasRebound = false;
        int reboundCount = 0;
        boolean hasBloodthirsty = false;
        LivingEntity caster = spellResolver.spellContext.getUnwrappedCaster();

        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSawblade) {
                hasSawblade = true;
            }
            if (part instanceof EffectRebound) {
                hasRebound = true;
                reboundCount += EffectRebound.DEFAULT_BOUNCE_COUNT;
            }
            if (part instanceof EffectBloodthirsty) {
                hasBloodthirsty = true;
            }
        }

        if (hasSawblade || hasBloodthirsty) {
            self.getPersistentData().putBoolean(EffectSawblade.KEY_SELF_DAMAGE, true);
        }

        if (hasSawblade && caster != null) {
            EffectSawblade.markProjectile(self, caster);
        }

        if (hasSawblade && caster != null) {
            EffectRebound.setBounceProperties(self, caster, 2, true);
        }

        if (hasRebound && caster != null) {
            int currentBounces = EffectRebound.getRemainingBounces(self);
            int newBounces = currentBounces + reboundCount;
            EffectRebound.setBounceProperties(self, caster, newBounces,
                    hasSawblade || EffectRebound.isMalicious(self));
        }

        if (EffectRebound.hasRebound(self)) {
            int bounceCount = EffectRebound.getRemainingBounces(self);
            self.pierceLeft = bounceCount;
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

        CompoundTag data = self.getPersistentData();
        boolean hasNoitaDamage = data.contains("noita_damage");
        boolean isSpellToPowerMain = data.getBoolean("spell_to_power_is_main") &&
                data.getBoolean("spell_to_power_active");

        boolean damageHandled = false;
        
        if (hasNoitaDamage && !isSpellToPowerMain && result instanceof EntityHitResult entityResult) {
            CompoundTag propTag = data.getCompound("noita_damage");
            NoitaDamageProperty prop = NoitaDamageProperty.deserializeNBT(propTag);
            float damage = prop.getDamage();
            boolean isPlaceholder = prop.getExtraData().getBoolean("spell_to_power_placeholder");

            if (damage > 0 && !isPlaceholder) {
                if (entityResult.getEntity() instanceof LivingEntity target) {
                    LivingEntity caster = EffectSpellToPower.getCasterFromProjectile(self);
                    DamageSource source = DamageUtil.source(
                            self.level(),
                            DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
                            caster instanceof Player ? (Player) caster : null
                    );
                    target.hurt(source, damage);
                    damageHandled = true;
                }
            }
        }

        if (EffectRebound.hasRebound(self)) {
            int bounceResult = EffectRebound.handleHit(self, result);

            if (bounceResult == EffectRebound.BOUNCE_RESULT_SUCCESS) {
                ci.cancel();
                self.getPersistentData().remove("rebound_should_damage");
                return;
            }
        }

        if (isSpellToPowerMain) {
            if (data.contains("noita_damage") && !damageHandled) {
                CompoundTag propTag = data.getCompound("noita_damage");
                NoitaDamageProperty prop = NoitaDamageProperty.deserializeNBT(propTag);
                float damage = prop.getDamage();

                if (damage > 0 && result instanceof EntityHitResult entityResult) {
                    if (entityResult.getEntity() instanceof LivingEntity target) {
                        LivingEntity caster = EffectSpellToPower.getCasterFromProjectile(self);
                        DamageSource source = DamageUtil.source(
                                self.level(),
                                DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
                                caster instanceof Player ? (Player) caster : null
                        );
                        target.hurt(source, damage);
                        damageHandled = true;
                    }
                }
            }

            ci.cancel();
            self.remove(Entity.RemovalReason.DISCARDED);
            return;
        }

        if (data.getBoolean("spell_to_power_active")) {
            boolean handled = EffectSpellToPower.handleProjectileHit(self, result);
            if (handled) {
                ci.cancel();
                return;
            }
        }

        boolean hasSelfDamage = data.getBoolean(EffectSawblade.KEY_SELF_DAMAGE);
        if (hasSelfDamage && result instanceof EntityHitResult entityResult) {
            if (entityResult.getEntity() instanceof LivingEntity living) {
                Entity owner = self.getOwner();
                if (owner != null && owner.equals(living)) {
                    float selfDamage = 0f;
                    if (data.getBoolean("sawblade_active")) {
                        selfDamage = EffectSawblade.BASE_DAMAGE * EffectSawblade.SELF_DAMAGE_MULTIPLIER;
                    } else {
                        selfDamage = EffectBloodthirsty.SPELL_POWER_BONUS;
                    }
                    
                    if (selfDamage > 0) {
                        LivingEntity caster = EffectSpellToPower.getCasterFromProjectile(self);
                        DamageSource source = DamageUtil.source(
                                self.level(),
                                DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
                                caster instanceof Player ? (Player) caster : null
                        );
                        living.hurt(source, selfDamage);
                    }
                    
                    ci.cancel();
                    self.remove(Entity.RemovalReason.DISCARDED);
                    return;
                }
            }
        }

        if (EffectRebound.hasRebound(self) && EffectRebound.getRemainingBounces(self) <= 0) {
            ci.cancel();
            self.remove(Entity.RemovalReason.DISCARDED);
            return;
        }

        if (hasNoitaDamage && !isSpellToPowerMain) {
            ci.cancel();
            self.remove(Entity.RemovalReason.DISCARDED);
            return;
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
    }
}