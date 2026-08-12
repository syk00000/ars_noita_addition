package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class EffectRebound extends AbstractEffect {

    public static final EffectRebound INSTANCE = new EffectRebound();
    public static final int DEFAULT_BOUNCE_COUNT = 3;

    // 弹跳结果常量
    public static final int BOUNCE_RESULT_NO_REBOUND = 0;      // 无弹跳属性
    public static final int BOUNCE_RESULT_SUCCESS = 1;         // 弹跳成功
    public static final int BOUNCE_RESULT_FAILED = 2;          // 弹跳失败（无剩余次数）
    public static final int BOUNCE_RESULT_NO_TARGET = 3;       // 无法计算目标方向

    private static final ConcurrentHashMap<Integer, Integer> BOUNCE_COUNTS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, Boolean> MALICIOUS_BOUNCE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, Double> ORIGINAL_CASTER_X = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, Double> ORIGINAL_CASTER_Y = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, Double> ORIGINAL_CASTER_Z = new ConcurrentHashMap<>();

    private EffectRebound() {
        super(ArsNoitaAddition.prefix("effect_rebound"), "Rebound");
    }

    @Override
    public int getDefaultManaCost() {
        return 80;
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

    public static void setBounceProperties(EntityProjectileSpell projectile, LivingEntity caster,
                                            int bounceCount, boolean malicious) {
        if (projectile == null) return;

        int id = projectile.getId();
        BOUNCE_COUNTS.put(id, bounceCount);
        MALICIOUS_BOUNCE.put(id, malicious);

        if (caster != null) {
            ORIGINAL_CASTER_X.put(id, caster.getX());
            ORIGINAL_CASTER_Y.put(id, caster.getY() + 1.0);
            ORIGINAL_CASTER_Z.put(id, caster.getZ());
        }

        projectile.getPersistentData().putBoolean("rebound_active", true);
        projectile.getPersistentData().putInt("rebound_bounces", bounceCount);
        projectile.getPersistentData().putBoolean("rebound_malicious", malicious);
    }

    public static void addBounceCount(EntityProjectileSpell projectile, int additionalBounces) {
        if (projectile == null || additionalBounces <= 0) return;
        if (!hasRebound(projectile)) return;

        int id = projectile.getId();
        int current = BOUNCE_COUNTS.getOrDefault(id, 0);
        int newCount = current + additionalBounces;
        BOUNCE_COUNTS.put(id, newCount);
        projectile.getPersistentData().putInt("rebound_bounces", newCount);
    }

    public static boolean hasRebound(EntityProjectileSpell projectile) {
        return projectile != null && projectile.getPersistentData().getBoolean("rebound_active");
    }

    public static int getRemainingBounces(EntityProjectileSpell projectile) {
        if (projectile == null) return 0;
        return BOUNCE_COUNTS.getOrDefault(projectile.getId(), 0);
    }

    public static boolean isMalicious(EntityProjectileSpell projectile) {
        if (projectile == null) return false;
        return MALICIOUS_BOUNCE.getOrDefault(projectile.getId(), false);
    }

    /**
     * 处理弹跳逻辑 - 返回弹跳结果状态码
     * @param projectile 弹射物
     * @param hitResult 命中结果
     * @return 弹跳结果状态码
     */
    public static int handleHit(EntityProjectileSpell projectile, HitResult hitResult) {
        if (projectile == null || !hasRebound(projectile)) {
            return BOUNCE_RESULT_NO_REBOUND;
        }

        int id = projectile.getId();
        int remaining = BOUNCE_COUNTS.getOrDefault(id, 0);

        // 如果没有剩余弹跳次数，返回失败
        if (remaining <= 0) {
            clearBounceData(id);
            return BOUNCE_RESULT_FAILED;
        }

        // 减少剩余弹跳次数
        int newRemaining = remaining - 1;
        BOUNCE_COUNTS.put(id, newRemaining);
        projectile.getPersistentData().putInt("rebound_bounces", newRemaining);

        // 减少 pierceLeft
        if (projectile.pierceLeft > 0) {
            projectile.pierceLeft--;
        }

        boolean malicious = isMalicious(projectile);

        // 计算弹跳方向
        Vec3 direction = calculateBounceDirection(projectile, hitResult, malicious);
        if (direction == null) {
            clearBounceData(id);
            return BOUNCE_RESULT_NO_TARGET;
        }

        // 应用弹跳速度
        double speed = projectile.getDeltaMovement().length();
        if (speed < 0.1) {
            speed = 0.5;
        }
        projectile.setDeltaMovement(direction.scale(speed));

        // 如果还有剩余弹跳次数，设置标记表示后续处理应该继续造成伤害
        if (newRemaining > 0) {
            // 标记弹跳成功，但需要继续造成伤害
            projectile.getPersistentData().putBoolean("rebound_should_damage", true);
        }

        return BOUNCE_RESULT_SUCCESS;
    }

    private static Vec3 calculateBounceDirection(EntityProjectileSpell projectile, HitResult hitResult, boolean malicious) {
        if (malicious) {
            int id = projectile.getId();
            Double targetX = ORIGINAL_CASTER_X.get(id);
            Double targetY = ORIGINAL_CASTER_Y.get(id);
            Double targetZ = ORIGINAL_CASTER_Z.get(id);

            if (targetX == null || targetY == null || targetZ == null) return null;

            Vec3 toCaster = new Vec3(targetX - projectile.getX(), targetY - projectile.getY(), targetZ - projectile.getZ());
            double len = toCaster.length();
            if (len < 0.001) return null;

            return toCaster.scale(1.0 / len);
        }

        if (hitResult == null || hitResult.getLocation() == null) return null;

        Vec3 normal;
        if (hitResult instanceof BlockHitResult blockHit) {
            normal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
        } else if (hitResult instanceof EntityHitResult) {
            normal = new Vec3(
                    projectile.getX() - hitResult.getLocation().x,
                    projectile.getY() - hitResult.getLocation().y,
                    projectile.getZ() - hitResult.getLocation().z
            );
            double len = normal.length();
            if (len < 0.001) return null;
            normal = normal.scale(1.0 / len);

            normal = new Vec3(
                normal.x,
                Math.max(-0.5, Math.min(0.5, normal.y)),
                normal.z
            );
            double newLen = normal.length();
            if (newLen < 0.001) return null;
            normal = normal.scale(1.0 / newLen);
        } else {
            return null;
        }

        Vec3 velocity = projectile.getDeltaMovement();
        double dot = velocity.dot(normal);
        Vec3 reflected = velocity.subtract(normal.scale(2 * dot));

        double rLen = reflected.length();
        if (rLen < 0.001) return null;

        return reflected.scale(1.0 / rLen);
    }

    public static void clearBounceData(int id) {
        BOUNCE_COUNTS.remove(id);
        MALICIOUS_BOUNCE.remove(id);
        ORIGINAL_CASTER_X.remove(id);
        ORIGINAL_CASTER_Y.remove(id);
        ORIGINAL_CASTER_Z.remove(id);
    }

    public static void cleanupProjectile(EntityProjectileSpell projectile) {
        if (projectile == null) return;
        clearBounceData(projectile.getId());
    }
}