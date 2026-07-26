package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.ANFakePlayer;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;
import com.hollingsworth.arsnouveau.api.util.SpellUtil;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.block.tile.ScribesTile;
import com.hollingsworth.arsnouveau.common.datagen.BlockTagProvider;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentSensitive;
import com.hollingsworth.arsnouveau.common.util.PortUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * 法术施法者接口，用于处理与可施法物品相关的NBT数据。
 * 实现类请参考 SpellCaster。
 */
public interface ISpellCaster {

    /**
     * 获取当前槽位的法术
     * @return 当前槽位的法术
     */
    @NotNull
    Spell getSpell();

    /**
     * 获取指定槽位的法术
     * @param slot 槽位索引
     * @return 指定槽位的法术
     */
    @NotNull
    Spell getSpell(int slot);

    /**
     * 获取最大槽位数量
     * @return 最大槽位数量
     */
    int getMaxSlots();

    /**
     * 获取当前槽位索引
     * @return 当前槽位索引
     */
    int getCurrentSlot();

    /**
     * 设置当前槽位索引
     * @param slot 槽位索引
     */
    void setCurrentSlot(int slot);

    /**
     * 切换到下一个槽位（循环）
     */
    default void setNextSlot() {
        int slot = getCurrentSlot() + 1;
        if (slot >= getMaxSlots()) {
            slot = 0;
        }
        setCurrentSlot(slot);
    }

    /**
     * 切换到上一个槽位（循环）
     */
    default void setPreviousSlot() {
        int slot = getCurrentSlot() - 1;
        if (slot < 0)
            slot = getMaxSlots() - 1;
        setCurrentSlot(slot);
    }

    /**
     * 在指定槽位设置法术
     * @param spell 法术
     * @param slot 槽位索引
     */
    void setSpell(Spell spell, int slot);

    /**
     * 在当前槽位设置法术
     * @param spell 法术
     */
    void setSpell(Spell spell);

    /**
     * 获取指定槽位的粒子颜色
     * @param slot 槽位索引
     * @return 粒子颜色
     */
    @NotNull
    ParticleColor getColor(int slot);

    /**
     * 获取当前槽位的粒子颜色
     * @return 粒子颜色
     */
    @NotNull
    ParticleColor getColor();

    /**
     * 设置当前槽位的粒子颜色
     * @param color 粒子颜色
     */
    void setColor(ParticleColor color);

    /**
     * 设置指定槽位的粒子颜色
     * @param color 粒子颜色
     * @param slot 槽位索引
     */
    void setColor(ParticleColor color, int slot);

    /**
     * 获取指定槽位的施法音效
     * @param slot 槽位索引
     * @return 配置的施法音效
     */
    @NotNull
    ConfiguredSpellSound getSound(int slot);

    /**
     * 设置当前槽位的施法音效
     * @param sound 配置的施法音效
     */
    void setSound(ConfiguredSpellSound sound);

    /**
     * 设置指定槽位的施法音效
     * @param sound 配置的施法音效
     * @param slot 槽位索引
     */
    void setSound(ConfiguredSpellSound sound, int slot);

    /**
     * 获取当前槽位的施法音效
     * @return 当前槽位的施法音效
     */
    default ConfiguredSpellSound getCurrentSound() {
        return getSound(getCurrentSlot());
    }

    /**
     * 设置风味文本（法术描述）
     * @param str 风味文本
     */
    void setFlavorText(String str);

    /**
     * 获取指定槽位的法术名称
     * @param slot 槽位索引
     * @return 法术名称
     */
    String getSpellName(int slot);

    /**
     * 获取当前槽位的法术名称
     * @return 法术名称
     */
    String getSpellName();

    /**
     * 设置当前槽位的法术名称
     * @param name 法术名称
     */
    void setSpellName(String name);

    /**
     * 设置指定槽位的法术名称
     * @param name 法术名称
     * @param slot 槽位索引
     */
    void setSpellName(String name, int slot);

    /**
     * 设置法术是否隐藏
     * @param hidden 是否隐藏
     */
    void setSpellHidden(boolean hidden);

    /**
     * 判断法术是否隐藏
     * @return 是否隐藏
     */
    boolean isSpellHidden();

    /**
     * 设置隐藏的法术配方
     * @param recipe 隐藏配方字符串
     */
    void setHiddenRecipe(String recipe);

    /**
     * 获取隐藏的法术配方
     * @return 隐藏配方字符串
     */
    String getHiddenRecipe();

    /**
     * 获取风味文本
     * @return 风味文本
     */
    String getFlavorText();

    /**
     * 获取所有槽位的法术映射
     * @return 法术映射（槽位索引 -> 法术）
     */
    Map<Integer, Spell> getSpells();

    /**
     * 获取法术（兼容旧版接口）
     * @param world 世界对象
     * @param playerEntity 施法者实体
     * @param hand 交互手
     * @param caster 法术施法者
     * @return 当前法术
     */
    @NotNull
    default Spell getSpell(Level world, LivingEntity playerEntity, InteractionHand hand, ISpellCaster caster) {
        return caster.getSpell();
    }

    /**
     * 在施法前修改法术
     * @param worldIn 世界对象
     * @param playerIn 施法者实体
     * @param handIn 交互手
     * @param spell 原始法术
     * @return 修改后的法术
     */
    default Spell modifySpellBeforeCasting(Level worldIn, @Nullable Entity playerIn, @Nullable InteractionHand handIn, Spell spell) {
        return spell;
    }

    /**
     * 施放法术
     * 
     * @param worldIn 世界对象
     * @param entity 施法者实体
     * @param handIn 交互手
     * @param invalidMessage 无效法术消息
     * @param spell 要施放的法术
     * @return 交互结果
     */
    default InteractionResultHolder<ItemStack> castSpell(Level worldIn, LivingEntity entity, InteractionHand handIn, @Nullable Component invalidMessage, @NotNull Spell spell) {
        ItemStack stack = entity.getItemInHand(handIn);

        if (worldIn.isClientSide)
            return InteractionResultHolder.pass(entity.getItemInHand(handIn));
        spell = modifySpellBeforeCasting(worldIn, entity, handIn, spell);
        if (!spell.isValid() && invalidMessage != null) {
            PortUtil.sendMessageNoSpam(entity, invalidMessage);
            return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
        }
        Player player = entity instanceof Player thisPlayer ? thisPlayer : ANFakePlayer.getPlayer((ServerLevel) worldIn);
        IWrappedCaster wrappedCaster = entity instanceof Player pCaster ? new PlayerCaster(pCaster) : new LivingCaster(entity);
        SpellResolver resolver = getSpellResolver(new SpellContext(worldIn, spell, entity, wrappedCaster, stack), worldIn, player, handIn);
        boolean isSensitive = resolver.spell.getBuffsAtIndex(0, entity, AugmentSensitive.INSTANCE) > 0;
        HitResult result = SpellUtil.rayTrace(entity, 0.5 + player.getBlockReach(), 0, isSensitive);
        if (result instanceof BlockHitResult blockHit) {
            BlockEntity tile = worldIn.getBlockEntity(blockHit.getBlockPos());
            if (tile instanceof ScribesTile)
                return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);

            if (!entity.isShiftKeyDown() && tile != null && !(worldIn.getBlockState(blockHit.getBlockPos()).is(BlockTagProvider.IGNORE_TILE))) {
                return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
            }
        }

        if (result instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() instanceof LivingEntity) {
            if (resolver.onCastOnEntity(stack, entityHitResult.getEntity(), handIn))
                playSound(entity.getOnPos(), worldIn, entity, spell.sound, SoundSource.PLAYERS);
            return new InteractionResultHolder<>(InteractionResult.CONSUME, stack);
        }

        if (result instanceof BlockHitResult blockHitResult && (result.getType() == HitResult.Type.BLOCK || isSensitive)) {
            if (entity instanceof Player) {
                UseOnContext context = new UseOnContext(player, handIn, (BlockHitResult) result);
                if (resolver.onCastOnBlock(context))
                    playSound(entity.getOnPos(), worldIn, entity, spell.sound, SoundSource.PLAYERS);
            } else if (resolver.onCastOnBlock(blockHitResult)) {
                playSound(entity.getOnPos(), worldIn, entity, spell.sound, SoundSource.NEUTRAL);
            }
            return new InteractionResultHolder<>(InteractionResult.CONSUME, stack);
        }

        if (resolver.onCast(stack, worldIn))
            playSound(entity.getOnPos(), worldIn, entity, spell.sound, SoundSource.PLAYERS);
        return new InteractionResultHolder<>(InteractionResult.CONSUME, stack);
    }

    /**
     * 施放当前槽位的法术
     * @param worldIn 世界对象
     * @param playerIn 施法者实体
     * @param handIn 交互手
     * @param invalidMessage 无效法术消息
     * @return 交互结果
     */
    default InteractionResultHolder<ItemStack> castSpell(Level worldIn, LivingEntity playerIn, InteractionHand handIn, Component invalidMessage) {
        return castSpell(worldIn, playerIn, handIn, invalidMessage, getSpell(worldIn, playerIn, handIn, this));
    }

    /**
     * 从另一个施法者复制法术数据
     * @param other 另一个施法者
     */
    default void copyFromCaster(ISpellCaster other) {
        for (int i = 0; i < getMaxSlots() && i < other.getMaxSlots(); i++) {
            setSpell(other.getSpell(i), i);
            setFlavorText(other.getFlavorText());
        }
    }

    /**
     * 获取法术解析器
     * @param context 法术上下文
     * @param worldIn 世界对象
     * @param playerIn 施法者实体
     * @param handIn 交互手
     * @return 法术解析器
     */
    default SpellResolver getSpellResolver(SpellContext context, Level worldIn, LivingEntity playerIn, InteractionHand handIn) {
        return new SpellResolver(context);
    }

    /**
     * 播放施法音效
     * @param pos 播放位置
     * @param worldIn 世界对象
     * @param playerIn 施法者实体
     * @param configuredSound 配置的音效
     * @param source 音效源类型
     */
    default void playSound(BlockPos pos, Level worldIn, @Nullable Entity playerIn, ConfiguredSpellSound configuredSound, SoundSource source) {
        if (configuredSound == null || configuredSound.sound == null || configuredSound.sound.getSoundEvent() == null || configuredSound.equals(ConfiguredSpellSound.EMPTY))
            return;
        worldIn.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, configuredSound.sound.getSoundEvent(), source, configuredSound.volume, configuredSound.pitch);
    }

    /**
     * 获取标签ID，用于NBT数据存储
     * @return 标签ID
     */
    ResourceLocation getTagID();
}