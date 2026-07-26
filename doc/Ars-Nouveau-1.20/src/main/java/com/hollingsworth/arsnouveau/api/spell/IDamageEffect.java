package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.ANFakePlayer;
import com.hollingsworth.arsnouveau.api.event.SpellDamageEvent;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentFortune;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentRandomize;
import com.hollingsworth.arsnouveau.setup.registry.DamageTypesRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.NotNull;

/**
 * 伤害效果接口，提供统一的伤害计算和应用方法。
 */
public interface IDamageEffect {

    /**
     * 判断是否可以对目标实体造成伤害
     * @param shooter 施法者
     * @param stats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     * @param entity 目标实体
     * @return 是否可以造成伤害
     */
    default boolean canDamage(LivingEntity shooter, SpellStats stats, SpellContext spellContext, SpellResolver resolver, @NotNull Entity entity) {
        return !(entity instanceof LivingEntity living && living.getHealth() <= 0 || entity.isAlliedTo(shooter));
    }


    /**
     * 尝试对目标实体造成伤害
     * 
     * @param world 世界对象
     * @param shooter 施法者
     * @param stats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     * @param entity 目标实体
     * @param source 伤害来源
     * @param baseDamage 基础伤害
     * @return 是否成功造成伤害
     */
    default boolean attemptDamage(Level world, @NotNull LivingEntity shooter, SpellStats stats, SpellContext spellContext, SpellResolver resolver, Entity entity, DamageSource source, float baseDamage) {
        if (!canDamage(shooter, stats, spellContext, resolver, entity))
            return false;
        ServerLevel server = (ServerLevel) world;
        float totalDamage = (float) (baseDamage + stats.getDamageModifier() + (shooter.getAttributes().hasAttribute(PerkAttributes.SPELL_DAMAGE_BONUS.get()) ?
                shooter.getAttributeValue(PerkAttributes.SPELL_DAMAGE_BONUS.get()) : 0));

        // 随机化伤害增益或减益
        if (stats.isRandomized())
            totalDamage += randomRolls(stats, server);


        int looting = stats.getBuffCount(AugmentFortune.INSTANCE);
        ///确保你的DamageSource是SpellDamageSource的实例，使用[#source(LevelAccessor,ResourceKey)]创建或手动创建，
        ///幸运增强魔符将在战利品生成时使用
        if (source instanceof DamageUtil.SpellDamageSource spellSource) {
            spellSource.setLuckLevel(looting);
        }

        SpellDamageEvent.Pre preDamage = new SpellDamageEvent.Pre(source, shooter, entity, totalDamage, spellContext);
        MinecraftForge.EVENT_BUS.post(preDamage);

        source = preDamage.damageSource;
        totalDamage = preDamage.damage;
        if (totalDamage <= 0 || preDamage.isCanceled())
            return false;

        if (!entity.hurt(source, totalDamage)) {
            return false;
        }

        shooter.setLastHurtMob(entity);

        SpellDamageEvent.Post postDamage = new SpellDamageEvent.Post(source, shooter, entity, totalDamage, spellContext);
        MinecraftForge.EVENT_BUS.post(postDamage);

        return true;
    }

    /**
     * 计算随机伤害增减量
     * @param stats 法术统计
     * @param server 服务器世界
     * @return 随机增减量
     */
    default int randomRolls(SpellStats stats, ServerLevel server) {
        return stats.getBuffCount(AugmentRandomize.INSTANCE) * server.random.nextIntBetweenInclusive(-1, 1);
    }

    /**
     * 构建伤害来源
     * @param world 世界对象
     * @param shooter 施法者
     * @return 基于玩家的伤害来源，如果施法者不是玩家则使用新生魔艺假玩家
     */
    default DamageSource buildDamageSource(Level world, LivingEntity shooter) {
        return DamageUtil.source(world, DamageTypesRegistry.GENERIC_SPELL_DAMAGE, !(shooter instanceof Player player) ? ANFakePlayer.getPlayer((ServerLevel) world) : player);
    }

}