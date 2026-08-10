package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import com.syk.ars_noita_addition.api.damage.NoitaDamageProperty;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class EffectSpellToPower extends AbstractEffect implements IDamageEffect {

    public static final EffectSpellToPower INSTANCE = new EffectSpellToPower();

    // NBT 键名
    public static final String KEY_ACTIVE = "spell_to_power_active";
    public static final String KEY_DAMAGE = "spell_to_power_damage";
    public static final String KEY_DAMAGE_DONE = "spell_to_power_damage_done";
    public static final String KEY_IS_MAIN = "spell_to_power_main";
    public static final String KEY_NOITA_DAMAGE = "spell_to_power_noita_damage";

    // 数据存储
    private static final Map<Integer, List<WeakReference<EntityProjectileSpell>>> TICK_PROJECTILES = new ConcurrentHashMap<>();
    private static final Set<Integer> PROCESSED_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> MAIN_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Integer> PROJECTILE_SPAWN_TICK = new ConcurrentHashMap<>();
    private static final Map<Integer, NoitaDamageProperty> PROJECTILE_NOITA_DAMAGE = new ConcurrentHashMap<>();

    private static int CLEANUP_COUNTER = 0;
    private static final int CLEANUP_INTERVAL = 100;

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
        return augmentSetOf(AugmentAmplify.INSTANCE);
    }

    @Override
    public void onResolve(HitResult rayTraceResult, Level world, @NotNull LivingEntity shooter,
                          SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        // 法转力本身不执行任何效果
    }

    // ==================== 弹射物创建监听 ====================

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

        List<EntityProjectileSpell> allProjectiles = getProjectilesFromCaster(level, caster, currentTick);
        allProjectiles.sort(Comparator.comparingInt(Entity::getId));

        if (!allProjectiles.isEmpty() && allProjectiles.get(0).getId() == projectile.getId()) {
            MAIN_PROJECTILES.add(projectile.getId());
            projectile.setNoGravity(true);
            projectile.setDeltaMovement(0, 0, 0);
            projectile.getPersistentData().putBoolean(KEY_IS_MAIN, true);
            projectile.getPersistentData().putBoolean(KEY_ACTIVE, true);
        }

        TICK_PROJECTILES.computeIfAbsent(currentTick, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(new WeakReference<>(projectile));
    }

    // ==================== 服务端Tick处理 ====================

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
            if (p != null && !PROCESSED_PROJECTILES.contains(p.getId()) && p.isAlive()) {
                Integer spawnTick = PROJECTILE_SPAWN_TICK.get(p.getId());
                if (spawnTick != null && spawnTick != previousTick) {
                    refIt.remove();
                } else {
                    projectiles.add(p);
                }
            } else {
                refIt.remove();
            }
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

        NoitaDamageProperty mergedDamage = calculateMergedDamage(mainProjectile, toAbsorb);
        float totalDamage = 0f;

        if (mergedDamage != null && mergedDamage.getDamage() > 0) {
            totalDamage = mergedDamage.getDamage();
        }

        if (totalDamage <= 0) {
            mainProjectile.remove(Entity.RemovalReason.DISCARDED);
            for (EntityProjectileSpell p : toAbsorb) {
                PROCESSED_PROJECTILES.add(p.getId());
                p.remove(Entity.RemovalReason.DISCARDED);
            }
            PROCESSED_PROJECTILES.add(mainProjectile.getId());
            MAIN_PROJECTILES.remove(mainProjectile.getId());
            PROJECTILE_SPAWN_TICK.keySet().removeAll(PROCESSED_PROJECTILES);
            return;
        }

        CompoundTag data = mainProjectile.getPersistentData();
        data.putFloat(KEY_DAMAGE, totalDamage);
        data.putBoolean(KEY_ACTIVE, true);
        data.putBoolean(KEY_DAMAGE_DONE, false);
        
        if (mergedDamage != null) {
            data.put(KEY_NOITA_DAMAGE, mergedDamage.serializeNBT());
        }

        for (EntityProjectileSpell p : toAbsorb) {
            PROCESSED_PROJECTILES.add(p.getId());
            p.remove(Entity.RemovalReason.DISCARDED);
        }

        PROCESSED_PROJECTILES.add(mainProjectile.getId());
        MAIN_PROJECTILES.remove(mainProjectile.getId());
        PROJECTILE_SPAWN_TICK.keySet().removeAll(PROCESSED_PROJECTILES);
    }

    // ==================== 伤害计算 ====================

    private static NoitaDamageProperty calculateMergedDamage(EntityProjectileSpell main, List<EntityProjectileSpell> toAbsorb) {
        float totalDamage = 0f;
        boolean hasDamage = false;
        String damageType = "physical";

        NoitaDamageProperty mainProp = readNoitaDamageFromProjectile(main);
        if (mainProp != null && mainProp.getDamage() > 0) {
            totalDamage += mainProp.getDamage();
            damageType = mainProp.getDamageType();
            hasDamage = true;
        }

        for (EntityProjectileSpell p : toAbsorb) {
            NoitaDamageProperty prop = readNoitaDamageFromProjectile(p);
            if (prop != null && prop.getDamage() > 0) {
                totalDamage += prop.getDamage();
                hasDamage = true;
            }
        }

        if (!hasDamage) {
            return null;
        }

        NoitaDamageProperty result = new NoitaDamageProperty(totalDamage, damageType);
        
        CompoundTag extraData = new CompoundTag();
        extraData.putInt("absorbed_count", toAbsorb.size());
        extraData.putBoolean("spell_to_power", true);
        
        if (mainProp != null) {
            CompoundTag mainExtra = mainProp.getExtraData();
            for (String key : mainExtra.getAllKeys()) {
                extraData.put(key, mainExtra.get(key));
            }
        }
        
        result.setExtraData(extraData);
        return result;
    }

    private static NoitaDamageProperty readNoitaDamageFromProjectile(EntityProjectileSpell projectile) {
        if (projectile == null) return null;
        CompoundTag data = projectile.getPersistentData();
        if (!data.contains("noita_damage")) return null;
        CompoundTag propTag = data.getCompound("noita_damage");
        return NoitaDamageProperty.deserializeNBT(propTag);
    }

    // ==================== 辅助方法 ====================

    public static LivingEntity getCasterFromProjectile(EntityProjectileSpell projectile) {
        if (projectile == null || projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.spellContext.getUnwrappedCaster();
    }

    private static List<EntityProjectileSpell> getProjectilesFromCaster(Level level, LivingEntity caster, int tick) {
        AABB bounds = new AABB(
                caster.getX() - 15, caster.getY() - 10, caster.getZ() - 15,
                caster.getX() + 15, caster.getY() + 10, caster.getZ() + 15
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

    public static boolean containsSpellToPower(EntityProjectileSpell projectile) {
        if (projectile == null || projectile.spellResolver == null) return false;
        Spell spell = projectile.spellResolver.spell;
        if (spell == null || spell.recipe == null) return false;

        for (AbstractSpellPart part : spell.recipe) {
            if (part instanceof EffectSpellToPower) {
                return true;
            }
        }
        return false;
    }

    private void cleanupExpiredData(int currentTick) {
        int expireThreshold = currentTick - 200;
        PROJECTILE_SPAWN_TICK.entrySet().removeIf(entry -> entry.getValue() < expireThreshold);

        if (PROCESSED_PROJECTILES.size() > 1000) {
            PROCESSED_PROJECTILES.clear();
        }
        if (MAIN_PROJECTILES.size() > 100) {
            MAIN_PROJECTILES.clear();
        }
        TICK_PROJECTILES.keySet().removeIf(tick -> tick < expireThreshold);
        PROJECTILE_NOITA_DAMAGE.keySet().removeIf(id -> {
            return !PROCESSED_PROJECTILES.contains(id);
        });
    }

    public static void cleanupProjectile(EntityProjectileSpell projectile) {
        if (projectile == null) return;
        int id = projectile.getId();
        PROJECTILE_NOITA_DAMAGE.remove(id);
        PROCESSED_PROJECTILES.remove(id);
        MAIN_PROJECTILES.remove(id);
        PROJECTILE_SPAWN_TICK.remove(id);
    }
}