package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.setup.registry.DamageTypesRegistry;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import com.syk.ars_noita_addition.api.damage.NoitaDamageProperty;
import com.syk.ars_noita_addition.api.event.NoitaDamageEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class EffectSpellToPower extends AbstractEffect implements IDamageEffect {

    public static final EffectSpellToPower INSTANCE = new EffectSpellToPower();

    private static final Map<Integer, List<WeakReference<EntityProjectileSpell>>> TICK_PROJECTILES = new ConcurrentHashMap<>();
    private static final Set<Integer> PROCESSED_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> MAIN_PROJECTILES = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Integer> PROJECTILE_SPAWN_TICK = new ConcurrentHashMap<>();
    private static final Map<Integer, NoitaDamageProperty> PROJECTILE_NOITA_DAMAGE = new ConcurrentHashMap<>();
    private static final Set<Integer> SPELL_TO_POWER_SETTLED = ConcurrentHashMap.newKeySet();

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

        List<EntityProjectileSpell> allProjectiles = getProjectilesFromCaster(level, caster, currentTick);
        allProjectiles.sort(Comparator.comparingInt(Entity::getId));

        if (!allProjectiles.isEmpty() && allProjectiles.get(0).getId() == projectile.getId()) {
            MAIN_PROJECTILES.add(projectile.getId());
            projectile.getPersistentData().putBoolean("spell_to_power_is_main", true);
            projectile.getPersistentData().putBoolean("spell_to_power_active", true);
            projectile.getPersistentData().putBoolean("spell_to_power_waiting_settle", true);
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

        if (SPELL_TO_POWER_SETTLED.contains(mainProjectile.getId())) {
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
            PROJECTILE_NOITA_DAMAGE.put(mainProjectile.getId(), mergedDamage);
        }

        for (EntityProjectileSpell p : toAbsorb) {
            PROCESSED_PROJECTILES.add(p.getId());
            p.remove(Entity.RemovalReason.DISCARDED);
        }

        PROCESSED_PROJECTILES.add(mainProjectile.getId());
        MAIN_PROJECTILES.remove(mainProjectile.getId());

        SPELL_TO_POWER_SETTLED.add(mainProjectile.getId());

        if (totalDamage > 0) {
            mainProjectile.getPersistentData().putFloat("spell_to_power_damage", totalDamage);
            mainProjectile.getPersistentData().putBoolean("spell_to_power_active", true);
            mainProjectile.getPersistentData().putBoolean("spell_to_power_damage_done", false);
            mainProjectile.getPersistentData().put("noita_damage", mergedDamage.serializeNBT());
            mainProjectile.getPersistentData().remove("spell_to_power_waiting_settle");
            
            if (mainProjectile.getDeltaMovement().lengthSqr() < 0.001) {
                LivingEntity caster = getCasterFromProjectile(mainProjectile);
                if (caster != null) {
                    Vec3 lookVec = caster.getLookAngle();
                    mainProjectile.setDeltaMovement(lookVec.scale(0.5));
                } else {
                    mainProjectile.setDeltaMovement(0, 0.1, 0);
                }
            }
        } else {
            mainProjectile.remove(Entity.RemovalReason.DISCARDED);
        }

        PROJECTILE_SPAWN_TICK.keySet().removeAll(PROCESSED_PROJECTILES);
    }

    private NoitaDamageProperty calculateMergedDamage(EntityProjectileSpell main, List<EntityProjectileSpell> toAbsorb) {
        float totalDamage = 0f;
        boolean hasDamage = false;
        String damageType = "physical";

        NoitaDamageProperty mainProp = readNoitaDamageFromProjectile(main);
        if (mainProp != null && mainProp.getDamage() > 0) {
            boolean isPlaceholder = mainProp.getExtraData().getBoolean("spell_to_power_placeholder");
            if (!isPlaceholder) {
                totalDamage += mainProp.getDamage();
                damageType = mainProp.getDamageType();
                hasDamage = true;
            }
        }

        for (EntityProjectileSpell p : toAbsorb) {
            NoitaDamageProperty prop = readNoitaDamageFromProjectile(p);
            if (prop != null && prop.getDamage() > 0) {
                if (p.getPersistentData().getBoolean("spell_to_power_absorbed")) {
                    continue;
                }
                totalDamage += prop.getDamage();
                hasDamage = true;
                p.getPersistentData().putBoolean("spell_to_power_absorbed", true);
            }
        }

        if (!hasDamage) {
            return null;
        }

        NoitaDamageProperty result = new NoitaDamageProperty(totalDamage, damageType);
        CompoundTag extraData = new CompoundTag();
        extraData.putInt("absorbed_count", toAbsorb.size());
        extraData.putBoolean("spell_to_power", true);
        result.setExtraData(extraData);
        return result;
    }

    private NoitaDamageProperty readNoitaDamageFromProjectile(EntityProjectileSpell projectile) {
        if (projectile == null) return null;
        CompoundTag data = projectile.getPersistentData();
        if (!data.contains("noita_damage")) return null;
        CompoundTag propTag = data.getCompound("noita_damage");
        return NoitaDamageProperty.deserializeNBT(propTag);
    }

    public static boolean handleProjectileHit(EntityProjectileSpell projectile, HitResult result) {
        CompoundTag data = projectile.getPersistentData();

        if (!data.getBoolean("spell_to_power_active")) {
            return false;
        }

        if (data.getBoolean("spell_to_power_damage_done")) {
            return true;
        }

        float totalNoitaDamage = data.getFloat("spell_to_power_damage");
        if (totalNoitaDamage <= 0) {
            return false;
        }

        if (!(result instanceof EntityHitResult entityResult)) {
            return false;
        }

        Entity target = entityResult.getEntity();
        if (!(target instanceof LivingEntity livingTarget)) {
            return false;
        }

        LivingEntity shooter = getCasterFromProjectile(projectile);
        if (shooter == null) {
            return false;
        }

        NoitaDamageProperty noitaProp = PROJECTILE_NOITA_DAMAGE.get(projectile.getId());
        if (noitaProp != null) {
            NoitaDamageEvent event = new NoitaDamageEvent(target, shooter, noitaProp);
            MinecraftForge.EVENT_BUS.post(event);
        }

        data.putBoolean("spell_to_power_damage_done", true);

        DamageSource source = DamageUtil.source(
            projectile.level(),
            DamageTypesRegistry.GENERIC_SPELL_DAMAGE,
            shooter instanceof Player ? (Player) shooter : null
        );
        livingTarget.hurt(source, totalNoitaDamage);

        PROJECTILE_NOITA_DAMAGE.remove(projectile.getId());
        return true;
    }

    public static LivingEntity getCasterFromProjectile(EntityProjectileSpell projectile) {
        if (projectile == null || projectile.spellResolver == null) {
            return null;
        }
        return projectile.spellResolver.spellContext.getUnwrappedCaster();
    }

    private List<EntityProjectileSpell> getProjectilesFromCaster(Level level, LivingEntity caster, int tick) {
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
        if (SPELL_TO_POWER_SETTLED.size() > 100) {
            SPELL_TO_POWER_SETTLED.clear();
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
        SPELL_TO_POWER_SETTLED.remove(id);
    }
}