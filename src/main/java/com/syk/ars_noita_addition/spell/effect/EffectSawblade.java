package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import com.syk.ars_noita_addition.api.damage.INoitaDamageProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class EffectSawblade extends AbstractEffect implements IDamageEffect, INoitaDamageProvider {

    public static final EffectSawblade INSTANCE = new EffectSawblade();
    public static final float BASE_DAMAGE = 20.0f;
    public static final float SELF_DAMAGE_MULTIPLIER = 1.0f;

    private EffectSawblade() {
        super(ArsNoitaAddition.prefix("effect_sawblade"), "Sawblade");
    }

    @Override
    public void onResolveEntity(EntityHitResult rayTraceResult, Level level, @NotNull LivingEntity shooter,
                                SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        if (!(rayTraceResult.getEntity() instanceof ItemEntity)) {
            attemptDamage(level, shooter, spellStats, spellContext, resolver,
                    rayTraceResult.getEntity(),
                    buildDamageSource(level, getPlayer(shooter, (ServerLevel) level)),
                    BASE_DAMAGE);
        }
    }

    @Override
    public float getNoitaBaseDamage() {
        return BASE_DAMAGE;
    }

    @Override
    public void buildConfig(ForgeConfigSpec.Builder builder) {
        super.buildConfig(builder);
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

    public static void markProjectile(EntityProjectileSpell projectile, LivingEntity caster) {
        if (projectile == null) return;

        projectile.getPersistentData().putBoolean("sawblade_active", true);
        projectile.getPersistentData().putBoolean("sawblade_self_damage", true);

        // 锯片：恶意弹跳 = true，弹跳次数 = 1
        EffectRebound.setBounceProperties(projectile, caster, 1, true);
    }

    public static boolean isSawbladeProjectile(EntityProjectileSpell projectile) {
        return projectile != null && projectile.getPersistentData().getBoolean("sawblade_active");
    }

    public static boolean handleSelfDamage(EntityProjectileSpell projectile, LivingEntity victim) {
        if (projectile == null || victim == null) return false;
        if (!isSawbladeProjectile(projectile)) return false;
        if (!projectile.getPersistentData().getBoolean("sawblade_self_damage")) return false;

        LivingEntity caster = getCasterFromProjectile(projectile);
        if (caster == null || !caster.equals(victim)) {
            return false;
        }

        float selfDamage = BASE_DAMAGE * SELF_DAMAGE_MULTIPLIER;
        victim.hurt(projectile.damageSources().magic(), selfDamage);

        return true;
    }

    private static LivingEntity getCasterFromProjectile(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.spellContext.getUnwrappedCaster();
    }

    public static void cleanupProjectile(EntityProjectileSpell projectile) {
        if (projectile == null) return;
    }
}