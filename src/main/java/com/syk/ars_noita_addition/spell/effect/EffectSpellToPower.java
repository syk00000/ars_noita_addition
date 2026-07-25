package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.setup.registry.DamageTypesRegistry;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class EffectSpellToPower extends AbstractEffect implements IDamageEffect {

    public static final EffectSpellToPower INSTANCE = new EffectSpellToPower();
    
    private static final Map<Integer, List<WeakReference<EntityProjectileSpell>>> TICK_PROJECTILES = new ConcurrentHashMap<>();
    private static final Set<Integer> PROCESSED_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> MAIN_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Integer> PROJECTILE_SPAWN_TICK = new ConcurrentHashMap<>();
    
    private static int CLEANUP_COUNTER = 0;
    private static final int CLEANUP_INTERVAL = 100;

    private static Field DAMAGE_MODIFIER_FIELD;
    private static boolean REFLECTION_INITIALIZED = false;

    private EffectSpellToPower() {
        super(ArsNoitaAddition.prefix("effect_spell_to_power"), "Spell to Power");
    }

    @Override
    public int getDefaultManaCost() {
        return 220;
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.THREE;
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
        
        Level level = event.getLevel();
        int currentTick = level.getServer() != null ? level.getServer().getTickCount() : 0;
        
        PROJECTILE_SPAWN_TICK.put(projectile.getId(), currentTick);
        
        LivingEntity caster = getCasterFromProjectile(projectile);
        if (caster == null) {
            return;
        }
        
        TICK_PROJECTILES.computeIfAbsent(currentTick, k -> Collections.synchronizedList(new ArrayList<>()))
                       .add(new WeakReference<>(projectile));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        
        int currentTick = event.getServer().getTickCount();
        int previousTick = currentTick - 1;
        
        CLEANUP_COUNTER++;
        if (CLEANUP_COUNTER >= CLEANUP_INTERVAL) {
            CLEANUP_COUNTER = 0;
            cleanupExpiredData(currentTick);
        }
        
        List<WeakReference<EntityProjectileSpell>> refs = TICK_PROJECTILES.remove(previousTick);
        if (refs == null || refs.isEmpty()) {
            return;
        }
        
        List<EntityProjectileSpell> projectiles = new ArrayList<>();
        Iterator<WeakReference<EntityProjectileSpell>> refIt = refs.iterator();
        while (refIt.hasNext()) {
            WeakReference<EntityProjectileSpell> ref = refIt.next();
            EntityProjectileSpell p = ref.get();
            if (p == null || PROCESSED_PROJECTILES.contains(p.getId()) || !p.isAlive()) {
                refIt.remove();
                continue;
            }
            Integer spawnTick = PROJECTILE_SPAWN_TICK.get(p.getId());
            if (spawnTick != null && spawnTick != previousTick) {
                refIt.remove();
                continue;
            }
            projectiles.add(p);
        }
        
        if (projectiles.isEmpty()) {
            return;
        }
        
        projectiles.sort(Comparator.comparingInt(Entity::getId));
        
        EntityProjectileSpell mainProjectile = null;
        for (EntityProjectileSpell p : projectiles) {
            if (MAIN_PROJECTILES.contains(p.getId()) && p.isAlive()) {
                mainProjectile = p;
                break;
            }
        }
        
        if (mainProjectile == null) {
            mainProjectile = projectiles.stream().filter(Entity::isAlive).findFirst().orElse(null);
        }
        
        if (mainProjectile == null) {
            return;
        }
        
        List<EntityProjectileSpell> toAbsorb = new ArrayList<>();
        for (EntityProjectileSpell p : projectiles) {
            if (p.getId() != mainProjectile.getId() && p.isAlive()) {
                toAbsorb.add(p);
            }
        }
        
        float totalDamage = calculateAbsorbedDamage(mainProjectile, toAbsorb);
        
        for (EntityProjectileSpell p : toAbsorb) {
            PROCESSED_PROJECTILES.add(p.getId());
            p.remove(Entity.RemovalReason.DISCARDED);
        }
        
        PROCESSED_PROJECTILES.add(mainProjectile.getId());
        MAIN_PROJECTILES.remove(mainProjectile.getId());
        
        if (totalDamage > 0) {
            mainProjectile.getPersistentData().putFloat("spell_to_power_damage", totalDamage);
            mainProjectile.getPersistentData().putBoolean("spell_to_power_active", true);
            mainProjectile.getPersistentData().putBoolean("spell_to_power_damage_done", false);
        }
        
        PROJECTILE_SPAWN_TICK.keySet().removeAll(PROCESSED_PROJECTILES);
    }

    private void cleanupExpiredData(int currentTick) {
        int expireThreshold = currentTick - 100;
        PROJECTILE_SPAWN_TICK.entrySet().removeIf(entry -> entry.getValue() < expireThreshold);
        
        if (PROCESSED_PROJECTILES.size() > 1000) {
            PROCESSED_PROJECTILES.clear();
        }
        if (MAIN_PROJECTILES.size() > 100) {
            MAIN_PROJECTILES.clear();
        }
        
        TICK_PROJECTILES.keySet().removeIf(tick -> tick < expireThreshold);
    }

    private float calculateAbsorbedDamage(EntityProjectileSpell main, List<EntityProjectileSpell> toAbsorb) {
        initReflection();
        
        int totalDamageGlyphs = 0;
        float baseDamagePerGlyph = 5.0f;
        
        SpellStats mainStats = getStatsStatic(main);
        if (mainStats != null) {
            float reflectedBase = getDamageModifier(mainStats);
            if (reflectedBase > 0) {
                baseDamagePerGlyph = reflectedBase;
            }
        }
        
        totalDamageGlyphs += getDamageGlyphCount(main);
        
        for (EntityProjectileSpell p : toAbsorb) {
            totalDamageGlyphs += getDamageGlyphCount(p);
        }
        
        if (totalDamageGlyphs == 0) {
            return 5.0f;
        }
        
        return Math.max(0, baseDamagePerGlyph * totalDamageGlyphs);
    }

    private int getDamageGlyphCount(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) {
            return 0;
        }
        
        Spell spell = projectile.spellResolver.spell;
        if (spell == null || spell.recipe == null) {
            return 0;
        }
        
        int count = 0;
        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSpellToPower) {
                continue;
            }
            if (part instanceof IDamageEffect) {
                count++;
            }
        }
        return count;
    }

    private LivingEntity getCasterFromProjectile(EntityProjectileSpell projectile) {
        if (projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.spellContext.getUnwrappedCaster();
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

    private static void initReflection() {
        if (REFLECTION_INITIALIZED) return;
        try {
            DAMAGE_MODIFIER_FIELD = SpellStats.class.getDeclaredField("damageModifier");
            DAMAGE_MODIFIER_FIELD.setAccessible(true);
        } catch (NoSuchFieldException e) {
            ArsNoitaAddition.LOGGER.warn("反射初始化失败: {}", e.getMessage());
        }
        REFLECTION_INITIALIZED = true;
    }

    private static float getDamageModifier(SpellStats stats) {
        if (stats == null || DAMAGE_MODIFIER_FIELD == null) return 0f;
        try {
            Object value = DAMAGE_MODIFIER_FIELD.get(stats);
            if (value instanceof Double) return ((Double) value).floatValue();
            if (value instanceof Float) return (float) value;
            if (value instanceof Integer) return ((Integer) value).floatValue();
            return 0f;
        } catch (Exception e) {
            return 0f;
        }
    }

    public static boolean handleProjectileHit(EntityProjectileSpell projectile, HitResult result) {
        if (!projectile.getPersistentData().getBoolean("spell_to_power_active")) {
            return false;
        }
        
        if (projectile.getPersistentData().getBoolean("spell_to_power_damage_done")) {
            return true;
        }
        
        float targetDamage = projectile.getPersistentData().getFloat("spell_to_power_damage");
        if (targetDamage <= 0) {
            return false;
        }
        
        if (!(result instanceof EntityHitResult entityResult)) {
            return false;
        }
        
        Entity target = entityResult.getEntity();
        if (!(target instanceof LivingEntity livingTarget)) {
            return false;
        }
        
        Level level = projectile.level();
        LivingEntity shooter = getCasterStatic(projectile);
        
        if (shooter == null) {
            return false;
        }
        
        projectile.getPersistentData().putBoolean("spell_to_power_damage_done", true);
        
        SpellStats stats = getStatsStatic(projectile);
        DamageSource source = DamageUtil.source(
            level,
            DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
            shooter instanceof Player ? shooter : null
        );
        
        boolean success = false;
        
        if (stats != null && projectile.spellResolver != null) {
            try {
                success = INSTANCE.attemptDamage(
                    level, shooter, stats,
                    projectile.spellResolver.spellContext,
                    projectile.spellResolver,
                    target, source, targetDamage
                );
            } catch (Exception e) {
                success = false;
            }
        }
        
        if (!success) {
            success = livingTarget.hurt(source, targetDamage);
        }
        
        if (!success) {
            projectile.getPersistentData().putBoolean("spell_to_power_damage_done", false);
            return false;
        }
        
        return true;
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