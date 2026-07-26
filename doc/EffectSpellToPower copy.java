package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.setup.registry.DamageTypesRegistry;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class EffectSpellToPower extends AbstractEffect implements IDamageEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger(ArsNoitaAddition.MODID + "/SpellToPower");

    public static final EffectSpellToPower INSTANCE = new EffectSpellToPower();
    
    private static final Map<Integer, List<EntityProjectileSpell>> TICK_PROJECTILES = new ConcurrentHashMap<>();
    private static final Set<Integer> PROCESSED_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> MAIN_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Integer> PROJECTILE_SPAWN_TICK = new ConcurrentHashMap<>();

    // 反射缓存
    private static Field DAMAGE_MODIFIER_FIELD;
    private static Field AMP_MULTIPLIER_FIELD;
    private static boolean REFLECTION_INITIALIZED = false;

    private EffectSpellToPower() {
        super(ArsNoitaAddition.prefix("effect_spell_to_power"), "Spell to Power");
    }

    @Override
    public String getBookDescription() {
        return "将首个生成的魔弹延后到tick末尾生成，吸收半径3格内所有魔弹的伤害，" +
               "独立计算法术强度并整合为单次伤害。支持新生魔艺和元素魔艺的弹射物。";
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
        return augmentSetOf(AugmentAmplify.INSTANCE);
    }

    @Override
    public void onResolve(HitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, 
                          SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        // 不在这里处理，由事件处理
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        
        Entity entity = event.getEntity();
        if (!(entity instanceof EntityProjectileSpell projectile)) {
            return;
        }
        
        if (!containsSpellToPower(projectile)) {
            return;
        }
        
        LOGGER.info("=== SpellToPower projectile detected: id={} ===", projectile.getId());
        
        Level level = event.getLevel();
        int currentTick = level.getServer() != null ? level.getServer().getTickCount() : 0;
        
        PROJECTILE_SPAWN_TICK.put(projectile.getId(), currentTick);
        LOGGER.info("Registered projectile {} at tick {}", projectile.getId(), currentTick);
        
        LivingEntity caster = getCasterFromProjectile(projectile);
        if (caster == null) {
            LOGGER.warn("Projectile {} has no caster, skipping", projectile.getId());
            return;
        }
        
        LOGGER.info("Caster for projectile {}: {}", projectile.getId(), caster.getName().getString());
        
        List<EntityProjectileSpell> allProjectiles = getProjectilesFromCaster(level, caster, currentTick);
        LOGGER.info("Found {} projectiles from caster at tick {}", allProjectiles.size(), currentTick);
        
        allProjectiles.sort((a, b) -> Integer.compare(b.age, a.age));
        
        if (!allProjectiles.isEmpty() && allProjectiles.get(0).getId() == projectile.getId()) {
            MAIN_PROJECTILES.add(projectile.getId());
            projectile.setNoGravity(true);
            projectile.setDeltaMovement(0, 0, 0);
            LOGGER.info("Projectile {} marked as MAIN projectile", projectile.getId());
        } else {
            LOGGER.info("Projectile {} marked as secondary projectile", projectile.getId());
        }
        
        TICK_PROJECTILES.computeIfAbsent(currentTick, k -> new ArrayList<>()).add(projectile);
        LOGGER.info("Added projectile {} to tick {} list. Total in tick: {}", 
            projectile.getId(), currentTick, TICK_PROJECTILES.get(currentTick).size());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        
        int currentTick = event.getServer().getTickCount();
        int previousTick = currentTick - 1;
        
        List<EntityProjectileSpell> projectiles = TICK_PROJECTILES.remove(previousTick);
        if (projectiles == null || projectiles.isEmpty()) {
            return;
        }
        
        LOGGER.info("=== Processing tick {}: {} projectiles found ===", previousTick, projectiles.size());
        
        for (EntityProjectileSpell p : projectiles) {
            LOGGER.info("  Projectile in list: id={}, alive={}, age={}", p.getId(), p.isAlive(), p.age);
        }
        
        projectiles.removeIf(p -> {
            if (PROCESSED_PROJECTILES.contains(p.getId())) {
                LOGGER.info("  Projectile {} already processed, removing", p.getId());
                return true;
            }
            if (!p.isAlive()) {
                LOGGER.info("  Projectile {} is dead, removing", p.getId());
                return true;
            }
            return false;
        });
        
        if (projectiles.isEmpty()) {
            LOGGER.warn("No valid projectiles after filtering for tick {}", previousTick);
            return;
        }
        
        LOGGER.info("After filtering: {} projectiles remaining", projectiles.size());
        
        projectiles.sort((a, b) -> Integer.compare(b.age, a.age));
        
        EntityProjectileSpell mainProjectile = null;
        for (EntityProjectileSpell p : projectiles) {
            if (MAIN_PROJECTILES.contains(p.getId()) && p.isAlive()) {
                mainProjectile = p;
                LOGGER.info("Found MAIN projectile: id={}", p.getId());
                break;
            }
        }
        
        if (mainProjectile == null) {
            LOGGER.warn("No MAIN projectile found, picking first alive as fallback");
            mainProjectile = projectiles.stream().filter(Entity::isAlive).findFirst().orElse(null);
            if (mainProjectile != null) {
                LOGGER.info("Fallback main projectile: id={}", mainProjectile.getId());
            }
        }
        
        if (mainProjectile == null) {
            LOGGER.error("No main projectile available, aborting");
            return;
        }
        
        List<EntityProjectileSpell> toAbsorb = new ArrayList<>();
        for (EntityProjectileSpell p : projectiles) {
            if (p.getId() != mainProjectile.getId() && p.isAlive()) {
                toAbsorb.add(p);
                LOGGER.info("  Marking projectile {} for absorption", p.getId());
            }
        }
        
        LOGGER.info("Absorbing {} projectiles", toAbsorb.size());
        
        float totalDamage = calculateAbsorbedDamage(mainProjectile, toAbsorb);
        LOGGER.info("Total calculated damage: {}", totalDamage);
        
        for (EntityProjectileSpell p : toAbsorb) {
            PROCESSED_PROJECTILES.add(p.getId());
            p.remove(Entity.RemovalReason.DISCARDED);
            LOGGER.info("  Removed absorbed projectile: id={}", p.getId());
        }
        
        PROCESSED_PROJECTILES.add(mainProjectile.getId());
        MAIN_PROJECTILES.remove(mainProjectile.getId());
        LOGGER.info("Marked main projectile {} as processed", mainProjectile.getId());
        
        if (totalDamage > 0) {
            mainProjectile.getPersistentData().putFloat("spell_to_power_damage", totalDamage);
            mainProjectile.getPersistentData().putBoolean("spell_to_power_active", true);
            LOGGER.info("Applied damage {} to main projectile {}", totalDamage, mainProjectile.getId());
        } else {
            LOGGER.warn("Total damage is <= 0, not activating damage");
        }
        
        PROJECTILE_SPAWN_TICK.keySet().removeAll(PROCESSED_PROJECTILES);
        LOGGER.info("=== Finished processing tick {} ===", previousTick);
    }

    /**
     * 计算吸收的总伤害
     * 公式：最终伤害 = (基础伤害 + 法强) × (伤害魔符数量 - 1)
     * 其中：基础伤害 = 单个伤害魔符的基础值（从反射获取）
     *       法强 = 所有强化魔符提供的法强总和
     */
    private float calculateAbsorbedDamage(EntityProjectileSpell main, List<EntityProjectileSpell> toAbsorb) {
        LOGGER.info("Calculating absorbed damage for main projectile {}", main.getId());
        
        initReflection();
        
        // 统计所有魔弹的伤害魔符信息
        int totalDamageGlyphs = 0;
        float totalAmplifyBonus = 0f;
        float baseDamagePerGlyph = 5.0f;  // 默认值
        
        // 从主魔弹获取基础伤害值（单个伤害魔符的基础值）
        SpellStats mainStats = getStatsStatic(main);
        if (mainStats != null) {
            float reflectedBase = getDamageModifier(mainStats);
            if (reflectedBase > 0) {
                baseDamagePerGlyph = reflectedBase;
            }
        }
        LOGGER.info("Base damage per glyph: {}", baseDamagePerGlyph);
        
        // 处理主魔弹
        DamageGlyphInfo mainInfo = getDamageGlyphInfo(main);
        totalDamageGlyphs += mainInfo.count;
        totalAmplifyBonus += mainInfo.amplifyBonus;
        LOGGER.info("Main projectile: {} damage glyphs, amplify bonus: {}", 
            mainInfo.count, mainInfo.amplifyBonus);
        
        // 处理被吸收的魔弹
        for (EntityProjectileSpell p : toAbsorb) {
            DamageGlyphInfo info = getDamageGlyphInfo(p);
            if (info.count > 0) {
                totalDamageGlyphs += info.count;
                totalAmplifyBonus += info.amplifyBonus;
                LOGGER.info("  Absorbed projectile {}: {} damage glyphs, amplify bonus: {}", 
                    p.getId(), info.count, info.amplifyBonus);
            } else {
                LOGGER.info("  Absorbed projectile {}: no damage glyphs", p.getId());
            }
        }
        
        if (totalDamageGlyphs == 0) {
            LOGGER.warn("No damage glyphs found, using default damage 5.0");
            return 5.0f;
        }
        
        // 最终伤害 = (基础伤害 + 法强) × (伤害魔符数量 - 1)
        float finalDamage = (baseDamagePerGlyph + totalAmplifyBonus) * (totalDamageGlyphs - 1);
        
        LOGGER.info("Final damage: ({} + {}) × ({} - 1) = {}", 
            baseDamagePerGlyph, totalAmplifyBonus, totalDamageGlyphs, finalDamage);
        
        return Math.max(0, finalDamage);
    }

    /**
     * 获取魔弹中伤害魔符的信息
     */
    private DamageGlyphInfo getDamageGlyphInfo(EntityProjectileSpell projectile) {
        DamageGlyphInfo info = new DamageGlyphInfo();
        
        if (projectile.spellResolver == null) {
            return info;
        }
        
        Spell spell = projectile.spellResolver.spell;
        if (spell == null || spell.recipe == null) {
            return info;
        }
        
        float amplifyBonus = 0f;
        int damageGlyphCount = 0;
        
        // 遍历法术配方
        for (AbstractSpellPart part : spell.recipe) {
            // 检查是否是伤害魔符（IDamageEffect）
            if (part instanceof IDamageEffect) {
                damageGlyphCount++;
            }
            
            // 检查是否是强化魔符
            if (part instanceof AugmentAmplify) {
                // 法强加成：每个强化 +1.0 法强
                amplifyBonus += 1.0f;
            }
        }
        
        info.count = damageGlyphCount;
        info.amplifyBonus = amplifyBonus;
        
        return info;
    }

    /**
     * 伤害魔符信息
     */
    private static class DamageGlyphInfo {
        int count = 0;           // 伤害魔符数量
        float amplifyBonus = 0f; // 法强总和（所有强化魔符）
    }

    private LivingEntity getCasterFromProjectile(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.spellContext.getUnwrappedCaster();
    }

    private List<EntityProjectileSpell> getProjectilesFromCaster(Level level, LivingEntity caster, int tick) {
        AABB bounds = new AABB(
            caster.getX() - 3, caster.getY() - 3, caster.getZ() - 3,
            caster.getX() + 3, caster.getY() + 3, caster.getZ() + 3
        );
        
        List<EntityProjectileSpell> result = new ArrayList<>();
        List<EntityProjectileSpell> all = level.getEntitiesOfClass(EntityProjectileSpell.class, bounds);
        
        for (EntityProjectileSpell p : all) {
            if (!p.isAlive()) continue;
            if (!containsSpellToPower(p)) continue;
            
            LivingEntity pCaster = getCasterFromProjectile(p);
            if (pCaster == null || !pCaster.equals(caster)) continue;
            
            Integer spawnTick = PROJECTILE_SPAWN_TICK.get(p.getId());
            if (spawnTick != null && spawnTick == tick) {
                result.add(p);
            }
        }
        return result;
    }

    private boolean containsSpellToPower(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) return false;
        Spell spell = projectile.spellResolver.spell;
        if (spell == null || spell.recipe == null) return false;
        
        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSpellToPower) {
                return true;
            }
        }
        return false;
    }

    /**
     * 初始化反射
     */
    private static void initReflection() {
        if (REFLECTION_INITIALIZED) return;
        try {
            DAMAGE_MODIFIER_FIELD = SpellStats.class.getDeclaredField("damageModifier");
            DAMAGE_MODIFIER_FIELD.setAccessible(true);
            
            AMP_MULTIPLIER_FIELD = SpellStats.class.getDeclaredField("ampMultiplier");
            AMP_MULTIPLIER_FIELD.setAccessible(true);
            
            REFLECTION_INITIALIZED = true;
            LOGGER.info("Reflection initialized successfully");
        } catch (NoSuchFieldException e) {
            LOGGER.error("Failed to initialize reflection", e);
        }
    }

    /**
     * 获取 SpellStats 的基础伤害
     */
    private static float getDamageModifier(SpellStats stats) {
        if (stats == null) return 0f;
        try {
            return (float) DAMAGE_MODIFIER_FIELD.get(stats);
        } catch (Exception e) {
            LOGGER.error("Failed to get damageModifier", e);
            return 0f;
        }
    }

    /**
     * 修改 SpellStats 的法强值
     */
    private static double setAmpMultiplier(SpellStats stats, double newValue) {
        if (stats == null) return 0;
        try {
            double oldValue = (double) AMP_MULTIPLIER_FIELD.get(stats);
            AMP_MULTIPLIER_FIELD.set(stats, newValue);
            return oldValue;
        } catch (Exception e) {
            LOGGER.error("Failed to set ampMultiplier", e);
            return 0;
        }
    }

    /**
     * 处理魔弹命中事件
     */
    public static boolean handleProjectileHit(EntityProjectileSpell projectile, HitResult result) {
        LOGGER.info("=== handleProjectileHit called for projectile {} ===", projectile.getId());
        
        initReflection();
        
        if (!projectile.getPersistentData().getBoolean("spell_to_power_active")) {
            LOGGER.debug("Projectile {} not active, skipping", projectile.getId());
            return false;
        }
        LOGGER.info("Projectile {} is active", projectile.getId());
        
        if (projectile.getPersistentData().getBoolean("spell_to_power_damage_done")) {
            LOGGER.info("Projectile {} already dealt damage, blocking", projectile.getId());
            return true;
        }
        
        float targetDamage = projectile.getPersistentData().getFloat("spell_to_power_damage");
        LOGGER.info("Projectile {} target damage: {}", projectile.getId(), targetDamage);
        
        if (targetDamage <= 0 || !(result instanceof EntityHitResult entityResult)) {
            LOGGER.warn("Invalid damage or result for projectile {}", projectile.getId());
            return false;
        }
        
        Entity target = entityResult.getEntity();
        LOGGER.info("Projectile {} hit entity: {}", projectile.getId(), target.getName().getString());
        
        Level level = projectile.level();
        LivingEntity shooter = getCasterStatic(projectile);
        
        if (shooter == null) {
            LOGGER.warn("Projectile {} has no shooter", projectile.getId());
            return false;
        }
        
        if (!(target instanceof LivingEntity livingTarget)) {
            LOGGER.warn("Target is not a LivingEntity");
            return false;
        }
        
        SpellStats stats = getStatsStatic(projectile);
        if (stats == null || projectile.spellResolver == null) {
            LOGGER.warn("No SpellStats, falling back to direct damage");
            DamageSource source = DamageUtil.source(
                level,
                DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
                shooter instanceof Player ? shooter : null
            );
            return livingTarget.hurt(source, targetDamage);
        }
        
        DamageSource source = DamageUtil.source(
            level,
            DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
            shooter instanceof Player ? shooter : null
        );
        
        // 核心：通过修改法强让 attemptDamage 输出目标伤害
        // 伤害公式：最终伤害 = damageModifier + ampMultiplier
        // 所以：ampMultiplier = targetDamage - damageModifier
        double originalAmp = 0;
        boolean modified = false;
        
        try {
            float baseDamage = getDamageModifier(stats);
            if (baseDamage <= 0) baseDamage = 5.0f;
            
            double requiredAmp = targetDamage - baseDamage;
            if (requiredAmp < 0) requiredAmp = 0;
            
            originalAmp = setAmpMultiplier(stats, requiredAmp);
            modified = true;
            
            LOGGER.info("Modified ampMultiplier: {} -> {} (baseDamage: {}, target: {})", 
                originalAmp, requiredAmp, baseDamage, targetDamage);
            
            boolean success = INSTANCE.attemptDamage(
                level, shooter, stats,
                projectile.spellResolver.spellContext,
                projectile.spellResolver,
                target, source, targetDamage
            );
            
            LOGGER.info("attemptDamage result: {}", success);
            
            if (success) {
                projectile.getPersistentData().putBoolean("spell_to_power_damage_done", true);
                LOGGER.info("Successfully dealt {} damage via attemptDamage", targetDamage);
                return true;
            }
            
        } catch (Exception e) {
            LOGGER.error("Failed to modify ampMultiplier", e);
        } finally {
            // 恢复原始法强
            if (modified) {
                setAmpMultiplier(stats, originalAmp);
                LOGGER.info("Restored ampMultiplier to {}", originalAmp);
            }
        }
        
        // 如果 attemptDamage 失败，直接伤害
        LOGGER.info("Falling back to direct damage: {}", targetDamage);
        return livingTarget.hurt(source, targetDamage);
    }

    private static LivingEntity getCasterStatic(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.spellContext.getUnwrappedCaster();
    }

    private static SpellStats getStatsStatic(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.getCastStats();
    }
}