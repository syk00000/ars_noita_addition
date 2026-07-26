package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.ArsNouveauAPI;
import com.hollingsworth.arsnouveau.api.event.*;
import com.hollingsworth.arsnouveau.api.mana.IManaCap;
import com.hollingsworth.arsnouveau.api.util.CuriosUtil;
import com.hollingsworth.arsnouveau.api.util.SpellUtil;
import com.hollingsworth.arsnouveau.common.network.Networking;
import com.hollingsworth.arsnouveau.common.network.NotEnoughManaPacket;
import com.hollingsworth.arsnouveau.common.util.PortUtil;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;

import javax.annotation.Nullable;
import java.util.List;

import static com.hollingsworth.arsnouveau.api.util.ManaUtil.getPlayerDiscounts;

/**
 * 法术解析器，负责解析和执行法术效果。
 * 这是法术系统的核心类，管理法术的验证、消耗计算和效果执行。
 */
public class SpellResolver implements Cloneable {
    /** 形态魔符类型 */
    public AbstractCastMethod castType;
    /** 当前解析的法术 */
    public Spell spell;
    /** 法术上下文 */
    public SpellContext spellContext;
    /** 是否静默施法（不显示错误提示） */
    public boolean silent;
    /** 法术验证器 */
    private final ISpellValidator spellValidator;

    /** 命中结果 */
    public @Nullable HitResult hitResult = null;
    /** 上一个解析器（用于链式法术） */
    public @Nullable SpellResolver previousResolver = null;

    /**
     * 创建法术解析器
     * @param spellContext 法术上下文
     */
    public SpellResolver(SpellContext spellContext) {
        this.spell = spellContext.getSpell();
        this.castType = spellContext.getSpell().getCastMethod();
        this.spellContext = spellContext;
        this.spellValidator = ArsNouveauAPI.getInstance().getSpellCastingSpellValidator();
    }

    /**
     * 设置静默模式
     * @param isSilent 是否静默
     * @return 解析器实例（链式调用）
     */
    public SpellResolver withSilent(boolean isSilent) {
        this.silent = isSilent;
        return this;
    }

    /**
     * 判断是否可以施放法术（验证+魔力检查）
     * @param entity 施法者
     * @return 是否可以施放
     */
    public boolean canCast(LivingEntity entity) {
        List<SpellValidationError> validationErrors = spellValidator.validate(spell.recipe);

        if (validationErrors.isEmpty()) {
            return enoughMana(entity);
        } else {
            if (!silent && !entity.getCommandSenderWorld().isClientSide) {
                PortUtil.sendMessageNoSpam(entity, validationErrors.get(0).makeTextComponentExisting());
            }
            return false;
        }
    }

    /**
     * 检查魔力是否足够
     * @param entity 施法者
     * @return 是否足够
     */
    protected boolean enoughMana(LivingEntity entity) {
        int totalCost = getResolveCost();
        IManaCap manaCap = CapabilityRegistry.getMana(entity).orElse(null);
        if (manaCap == null)
            return false;
        boolean canCast = totalCost <= manaCap.getCurrentMana() || (entity instanceof Player player && player.isCreative());
        if (!canCast && !entity.getCommandSenderWorld().isClientSide && !silent) {
            PortUtil.sendMessageNoSpam(entity, Component.translatable("ars_nouveau.spell.no_mana"));
            if (entity instanceof ServerPlayer serverPlayer)
                Networking.sendToPlayerClient(new NotEnoughManaPacket(totalCost), serverPlayer);
        }
        return canCast;
    }

    /**
     * 发布法术施放事件
     * @return 事件是否被取消
     */
    public boolean postEvent() {
        return SpellUtil.postEvent(new SpellCastEvent(spell, spellContext));
    }

    /**
     * 获取施法统计（增强信息+物品修饰）
     * @return 法术统计对象
     */
    public SpellStats getCastStats() {
        LivingEntity caster = spellContext.getUnwrappedCaster();
        return new SpellStats.Builder()
                .setAugments(spell.getAugments(0, caster))
                .addItemsFromEntity(caster)
                .build(castType, this.hitResult, caster.level, caster, spellContext);
    }

    /**
     * 在空气中施放法术
     * @param stack 物品栈
     * @param level 世界对象
     * @return 是否成功
     */
    public boolean onCast(ItemStack stack, Level level) {
        if (canCast(spellContext.getUnwrappedCaster()) && !postEvent()) {
            this.hitResult = null;
            CastResolveType resolveType = castType.onCast(stack, spellContext.getUnwrappedCaster(), level, getCastStats(), spellContext, this);
            if (resolveType == CastResolveType.SUCCESS) {
                expendMana();
            }
            return resolveType.wasSuccess;
        }
        return false;
    }

    /**
     * 在方块上施放法术（使用BlockHitResult）
     * @param blockRayTraceResult 方块命中结果
     * @return 是否成功
     */
    public boolean onCastOnBlock(BlockHitResult blockRayTraceResult) {
        if (canCast(spellContext.getUnwrappedCaster()) && !postEvent()) {
            this.hitResult = blockRayTraceResult;
            CastResolveType resolveType = castType.onCastOnBlock(blockRayTraceResult, spellContext.getUnwrappedCaster(), getCastStats(), spellContext, this);
            if (resolveType == CastResolveType.SUCCESS) {
                expendMana();
            }
            return resolveType.wasSuccess;
        }
        return false;
    }

    /**
     * 在方块上施放法术（使用UseOnContext，提供交互手信息）
     * @param context 使用上下文
     * @return 是否成功
     */
    public boolean onCastOnBlock(UseOnContext context) {
        if (canCast(spellContext.getUnwrappedCaster()) && !postEvent()) {
            this.hitResult = context.hitResult;
            CastResolveType resolveType = castType.onCastOnBlock(context, getCastStats(), spellContext, this);
            if (resolveType == CastResolveType.SUCCESS) {
                expendMana();
            }
            return resolveType.wasSuccess;
        }
        return false;
    }

    /**
     * 在实体上施放法术
     * @param stack 物品栈
     * @param target 目标实体
     * @param hand 交互手
     * @return 是否成功
     */
    public boolean onCastOnEntity(ItemStack stack, Entity target, InteractionHand hand) {
        if (canCast(spellContext.getUnwrappedCaster()) && !postEvent()) {
            this.hitResult = new EntityHitResult(target);
            CastResolveType resolveType = castType.onCastOnEntity(stack, spellContext.getUnwrappedCaster(), target, hand, getCastStats(), spellContext, this);
            if (resolveType == CastResolveType.SUCCESS) {
                expendMana();
            }
            return resolveType.wasSuccess;
        }
        return false;
    }


    /**
     * 设置起始索引为0并取消取消状态，然后解析所有效果。
     * @param world 世界对象
     * @param result 命中结果
     */
    public void onResolveEffect(Level world, HitResult result) {
        this.hitResult = result;
        this.resolveAllEffects(world);
    }

    /**
     * 设置起始索引为0并取消取消状态，然后解析所有效果。
     */
    protected void resolveAllEffects(Level world) {
        spellContext.resetCastCounter();
        resume(world);
    }

    /**
     * 尝试在不重新开始的情况下解析法术上下文中剩余的效果。
     * @param world 世界对象
     */
    public void resume(Level world){
        LivingEntity shooter = spellContext.getUnwrappedCaster();
        SpellResolveEvent.Pre spellResolveEvent = new SpellResolveEvent.Pre(world, shooter, this.hitResult, spell, spellContext, this);
        MinecraftForge.EVENT_BUS.post(spellResolveEvent);
        if (spellResolveEvent.isCanceled())
            return;
        while (spellContext.hasNextPart()) {
            AbstractSpellPart part = spellContext.nextPart();
            if (part == null)
                break;
            if (part instanceof AbstractAugment || !part.isEnabled())
                continue;
            SpellStats.Builder builder = new SpellStats.Builder();
            List<AbstractAugment> augments = spell.getAugments(spellContext.getCurrentIndex() - 1, shooter);
            SpellStats stats = builder
                    .setAugments(augments)
                    .addItemsFromEntity(shooter)
                    .build(part, this.hitResult, world, shooter, spellContext);
            if (!(part instanceof AbstractEffect effect))
                continue;

            EffectResolveEvent.Pre preEvent = new EffectResolveEvent.Pre(world, shooter, this.hitResult, spell, spellContext, effect, stats, this);
            if (MinecraftForge.EVENT_BUS.post(preEvent))
                continue;
            effect.onResolve(this.hitResult, world, shooter, stats, spellContext, this);
            MinecraftForge.EVENT_BUS.post(new EffectResolveEvent.Post(world, shooter, this.hitResult, spell, spellContext, effect, stats, this));
        }

        MinecraftForge.EVENT_BUS.post(new SpellResolveEvent.Post(world, shooter, this.hitResult, spell, spellContext, this));
    }

    /**
     * 消耗魔力
     */
    public void expendMana() {
        int totalCost = getResolveCost();
        CapabilityRegistry.getMana(spellContext.getUnwrappedCaster()).ifPresent(mana -> mana.removeMana(totalCost));
    }

    /**
     * 计算施放法术所需的消耗（模拟）
     * @return 总消耗
     */
    public int getResolveCost() {
        int cost = spellContext.getSpell().getCost() - getPlayerDiscounts(spellContext.getUnwrappedCaster(), spell, spellContext.getCasterTool());
        SpellCostCalcEvent event = new SpellCostCalcEvent(spellContext, cost);
        MinecraftForge.EVENT_BUS.post(event);
        cost = Math.max(0, event.currentCost);
        return cost;
    }

    /**
     * 附属模组可以重写此方法以返回自定义的法术解析器。
     * @param context 法术上下文
     * @return 新的法术解析器
     */
    public SpellResolver getNewResolver(SpellContext context) {
        SpellResolver newResolver = new SpellResolver(context);
        newResolver.previousResolver = this;
        return newResolver;
    }

    /**
     * 检查施法者是否拥有指定的焦点物品。
     * 附属模组可以重写此方法以检查其他类型的施法者（如炮塔或实体）。
     * @param stack 焦点物品栈
     * @return 是否拥有
     */
    public boolean hasFocus(ItemStack stack) {
        return CuriosUtil.hasItem(spellContext.getUnwrappedCaster(), stack);
    }

    /**
     * 检查施法者是否拥有指定的焦点物品
     * @param stack 焦点物品
     * @return 是否拥有
     */
    public boolean hasFocus(Item stack) {
        return CuriosUtil.hasItem(spellContext.getUnwrappedCaster(), stack.getDefaultInstance());
    }

    @Override
    public SpellResolver clone() {
        try {
            SpellResolver clone = (SpellResolver) super.clone();
            clone.spellContext = spellContext.clone();
            clone.previousResolver = this.previousResolver != null ? this.previousResolver.clone() : null;
            clone.castType = this.castType;
            clone.spell = this.spell.clone();
            clone.silent = this.silent;
            clone.hitResult = this.hitResult;
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
