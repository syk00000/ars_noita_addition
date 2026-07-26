package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.ANFakePlayer;
import com.hollingsworth.arsnouveau.api.entity.ISummon;
import com.hollingsworth.arsnouveau.api.event.SummonEvent;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.util.BlockUtil;
import com.hollingsworth.arsnouveau.common.spell.augment.*;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;


/**
 * 效果魔符的抽象基类，继承自魔符基类。
 * 效果魔符负责造成实际效果，如伤害、治疗、召唤、放置方块等。
 */
public abstract class AbstractEffect extends AbstractSpellPart {

    public AbstractEffect(String tag, String description) {
        super(tag, description);
    }

    public AbstractEffect(ResourceLocation tag, String description) {
        super(tag, description);
    }

    /**
     * 获取类型索引，效果魔符为10
     * @return 类型索引：10
     */
    @Override
    public Integer getTypeIndex() {
        return 10;
    }

    /**
     * 解析效果，根据命中结果分发到对应的方法。
     * 命中方块调用onResolveBlock，命中实体调用onResolveEntity。
     * 
     * @param rayTraceResult 命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     */
    public void onResolve(HitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        if (rayTraceResult instanceof BlockHitResult blockHitResult) {
            onResolveBlock(blockHitResult, world, shooter, spellStats, spellContext, resolver);
        } else if (rayTraceResult instanceof EntityHitResult entityHitResult) {
            onResolveEntity(entityHitResult, world, shooter, spellStats, spellContext, resolver);
        }
    }

    /**
     * 解析实体命中，子类应重写此方法以实现对实体的效果。
     * 
     * @param rayTraceResult 实体命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     */
    public void onResolveEntity(EntityHitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
    }

    /**
     * 解析方块命中，子类应重写此方法以实现对方块的效果。
     * 
     * @param rayTraceResult 方块命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param spellStats 法术统计
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     */
    public void onResolveBlock(BlockHitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
    }

    /**
     * 判断玩家是否可以召唤生物（检查是否有召唤病效果）
     * @param playerEntity 玩家实体
     * @return 是否可以召唤
     */
    public boolean canSummon(LivingEntity playerEntity) {
        return isRealPlayer(playerEntity) && (playerEntity.getEffect(ModPotions.SUMMONING_SICKNESS_EFFECT.get()) == null || (playerEntity instanceof Player player && player.isCreative()));
    }

    /**
     * 给玩家应用召唤病效果
     * @param playerEntity 玩家实体
     * @param time 效果时长（tick）
     */
    public void applySummoningSickness(LivingEntity playerEntity, int time) {
        playerEntity.addEffect(new MobEffectInstance(ModPotions.SUMMONING_SICKNESS_EFFECT.get(), time));
    }

    /**
     * 召唤生物实体的便捷方法
     * 
     * @param rayTraceResult 命中结果
     * @param world 世界对象
     * @param shooter 施法者
     * @param augments 法术统计（增强信息）
     * @param spellContext 法术上下文
     * @param resolver 法术解析器
     * @param summon 召唤物接口
     */
    public void summonLivingEntity(HitResult rayTraceResult, Level world, @NotNull LivingEntity shooter, SpellStats augments, SpellContext spellContext, @Nullable SpellResolver resolver, ISummon summon) {
        if (isRealPlayer(shooter))
            summon.setOwnerID(shooter.getUUID());
        LivingEntity summonLivingEntity = summon.getLivingEntity();
        if (summonLivingEntity != null) {
            world.addFreshEntity(summon.getLivingEntity());
            if (resolver != null && resolver.hasFocus(ItemsRegistry.SUMMONING_FOCUS.get())) {
                SpellContext newContext = resolver.spellContext.makeChildContext();
                EntitySpellResolver spellResolver = new EntitySpellResolver(newContext.withWrappedCaster(new LivingCaster(summonLivingEntity)));
                spellResolver.onResolveEffect(world, new EntityHitResult(summonLivingEntity));
            }
        }

        MinecraftForge.EVENT_BUS.post(new SummonEvent(rayTraceResult, world, shooter, augments, spellContext, summon));
    }

    /**
     * 获取玩家对象，如果不是真实玩家则返回假玩家
     * @param entity 实体
     * @param world 服务器世界
     * @return 玩家对象
     */
    public Player getPlayer(LivingEntity entity, ServerLevel world) {
        return entity instanceof Player player ? player : ANFakePlayer.getPlayer(world);
    }

    /**
     * 获取基础挖掘等级
     * @param stats 法术统计
     * @return 挖掘等级
     */
    public int getBaseHarvestLevel(SpellStats stats) {
        return (int) (3 + stats.getAmpMultiplier());
    }

    /**
     * 判断方块是否可以被挖掘
     * @param stats 法术统计
     * @param world 世界对象
     * @param pos 方块位置
     * @return 是否可以挖掘
     */
    public boolean canBlockBeHarvested(SpellStats stats, Level world, BlockPos pos) {
        return BlockUtil.canBlockBeHarvested(stats, world, pos);
    }

    /**
     * 安全获取命中位置
     * @param result 命中结果
     * @return 命中位置向量
     */
    public Vec3 safelyGetHitPos(HitResult result) {
        return result instanceof EntityHitResult entityHitResult ? entityHitResult.getEntity().position() : result.getLocation();
    }

    /**
     * 判断是否为真实玩家（非假玩家）
     * @param entity 实体
     * @return 是否为真实玩家
     */
    public boolean isRealPlayer(Entity entity) {
        return entity instanceof Player && isNotFakePlayer(entity);
    }

    /**
     * 判断是否不是假玩家
     * @param entity 实体
     * @return 是否不是假玩家
     */
    public boolean isNotFakePlayer(Entity entity) {
        return !(entity instanceof FakePlayer);
    }

    /**
     * 应用附魔效果到物品栈
     * @param stats 法术统计
     * @param stack 物品栈
     */
    public void applyEnchantments(SpellStats stats, ItemStack stack) {

        if (stats.hasBuff(AugmentExtract.INSTANCE)) {
            stack.enchant(Enchantments.SILK_TOUCH, 1);
        }

        if (stats.hasBuff(AugmentFortune.INSTANCE)) {
            stack.enchant(Enchantments.BLOCK_FORTUNE, stats.getBuffCount(AugmentFortune.INSTANCE));
        }
    }

    /** 伤害配置 */
    public ForgeConfigSpec.DoubleValue DAMAGE;
    /** 增幅伤害配置 */
    public ForgeConfigSpec.DoubleValue AMP_VALUE;
    /** 药水时长配置（秒） */
    public ForgeConfigSpec.IntValue POTION_TIME;
    /** 延长时长配置 */
    public ForgeConfigSpec.IntValue EXTEND_TIME;
    /** 缩短时长配置 */
    public ForgeConfigSpec.IntValue DURATION_DOWN_TIME;
    /** 通用整数配置 */
    public ForgeConfigSpec.IntValue GENERIC_INT;
    /** 通用浮点数配置 */
    public ForgeConfigSpec.DoubleValue GENERIC_DOUBLE;
    /** 随机化概率配置 */
    public ForgeConfigSpec.DoubleValue RANDOMIZE_CHANCE;

    @Override
    public void buildConfig(ForgeConfigSpec.Builder builder) {
        super.buildConfig(builder);
        Map<ResourceLocation, Integer> defaultAugmentLimits = new HashMap<>();
        addDefaultAugmentLimits(defaultAugmentLimits);
        buildAugmentLimitsConfig(builder, defaultAugmentLimits);

        Map<ResourceLocation, Integer> defaultAugmentCosts = new HashMap<>();
        addAugmentCostOverrides(defaultAugmentCosts);
        buildAugmentCostOverrideConfig(builder, defaultAugmentCosts);
        super.buildAugmentLimitsConfig(builder, getDefaultAugmentLimits(new HashMap<>()));
        super.buildInvalidCombosConfig(builder, getDefaultInvalidCombos(new HashSet<>()));
    }

    /**
     * 添加伤害配置项
     * @param builder 配置构建器
     * @param defaultValue 默认值
     */
    public void addDamageConfig(ForgeConfigSpec.Builder builder, double defaultValue) {
        DAMAGE = builder.defineInRange("damage", defaultValue, 0, Integer.MAX_VALUE);
    }

    /**
     * 添加增幅配置项
     * @param builder 配置构建器
     * @param defaultValue 默认值
     */
    public void addAmpConfig(ForgeConfigSpec.Builder builder, double defaultValue) {
        AMP_VALUE = builder.defineInRange("amplify", defaultValue, 0, Integer.MAX_VALUE);
    }

    /**
     * 添加药水时长配置项（秒）
     * @param builder 配置构建器
     * @param defaultTime 默认时长
     */
    public void addPotionConfig(ForgeConfigSpec.Builder builder, int defaultTime) {
        POTION_TIME = builder.comment("药水时长（秒）").defineInRange("potion_time", defaultTime, 0, Integer.MAX_VALUE);
    }

    /**
     * 已废弃，使用addExtendTimeTicksConfig代替
     */
    @Deprecated(forRemoval = true)
    public void addExtendTimeConfig(ForgeConfigSpec.Builder builder, int defaultTime) {
        EXTEND_TIME = builder.comment("延长时长（秒）").defineInRange("extend_time", defaultTime, 0, Integer.MAX_VALUE);
    }

    /**
     * 添加延长时长配置项（tick）
     * @param builder 配置构建器
     * @param defaultTime 默认时长
     */
    public void addExtendTimeTicksConfig(ForgeConfigSpec.Builder builder, int defaultTime) {
        EXTEND_TIME = builder.comment("延长时长（tick）").defineInRange("extend_time", defaultTime, 0, Integer.MAX_VALUE);
    }

    /**
     * 添加缩短时长配置项（tick）
     * @param builder 配置构建器
     * @param defaultTime 默认时长
     */
    public void addDurationDownConfig(ForgeConfigSpec.Builder builder, int defaultTime) {
        DURATION_DOWN_TIME = builder.comment("缩短时长（tick）").defineInRange("duration_down_time", defaultTime, 0, Integer.MAX_VALUE);
    }

    /**
     * 添加随机化概率配置项
     * @param builder 配置构建器
     * @param defaultChance 默认概率（0-1 = 0%-100%）
     */
    public void addRandomizeConfig(ForgeConfigSpec.Builder builder, float defaultChance) {
        RANDOMIZE_CHANCE = builder.comment("随机化概率（0-1 = 0%-100%）").defineInRange("extend_time", defaultChance, 0.0f, Integer.MAX_VALUE);
    }

    /**
     * 添加通用整数配置项
     * @param builder 配置构建器
     * @param val 默认值
     * @param comment 注释
     * @param path 配置路径
     */
    public void addGenericInt(ForgeConfigSpec.Builder builder, int val, String comment, String path) {
        GENERIC_INT = builder.comment(comment).defineInRange(path, val, 0, Integer.MAX_VALUE);
    }

    /**
     * 添加通用浮点数配置项
     * @param builder 配置构建器
     * @param val 默认值
     * @param comment 注释
     * @param path 配置路径
     */
    public void addGenericDouble(ForgeConfigSpec.Builder builder, double val, String comment, String path) {
        GENERIC_DOUBLE = builder.comment(comment).defineInRange(path, val, 0.0, Double.MAX_VALUE);
    }

    /**
     * 添加默认药水配置（药水时长30秒，延长时长8秒）
     * @param builder 配置构建器
     */
    public void addDefaultPotionConfig(ForgeConfigSpec.Builder builder) {
        addPotionConfig(builder, 30);
        addExtendTimeConfig(builder, 8);
    }

    /**
     * 获取药水类效果魔符的默认增强集合
     * @return 增强集合（延长时间、缩短时间、增幅）
     */
    protected Set<AbstractAugment> getPotionAugments() {
        return augmentSetOf(AugmentExtendTime.INSTANCE, AugmentDurationDown.INSTANCE,
                AugmentAmplify.INSTANCE);
    }

    /**
     * 获取召唤类效果魔符的默认增强集合
     * @return 增强集合（延长时间、缩短时间）
     */
    protected Set<AbstractAugment> getSummonAugments() {
        return augmentSetOf(AugmentExtendTime.INSTANCE, AugmentDurationDown.INSTANCE);
    }
}
