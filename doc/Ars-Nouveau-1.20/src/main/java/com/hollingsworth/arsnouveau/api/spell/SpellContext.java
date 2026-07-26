package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.ANFakePlayer;
import com.hollingsworth.arsnouveau.api.event.DelayedSpellEvent;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * 法术上下文类，包含法术施放时的所有上下文信息。
 * 包括施法者、法术、位置、颜色等信息，支持克隆和链式法术。
 */
public class SpellContext implements Cloneable {

    /** 是否已取消 */
    private boolean isCanceled;
    /** 取消原因 */
    @Nullable
    private CancelReason cancelReason;

    /** 当前法术 */
    private Spell spell;
    /** 施法工具 */
    private ItemStack casterTool = ItemStack.EMPTY;
    /** 施法者实体 */
    @Nullable
    private LivingEntity caster;

    /** 当前解析索引 */
    private int currentIndex;

    /** 施法方块实体（如符文台、炮塔） */
    public @Nullable BlockEntity castingTile;

    /** 法术粒子颜色 */
    private ParticleColor colors = ParticleColor.defaultParticleColor();
    /** 施法者类型 */
    private CasterType type;
    /** 世界对象 */
    private Level level;

    /** NBT标签（用于自定义数据存储） */
    public CompoundTag tag = new CompoundTag();
    /** 包装的施法者 */
    private IWrappedCaster wrappedCaster;
    /** 上一个上下文（用于链式法术） */
    private SpellContext previousContext;
    /** 延迟法术事件 */
    private DelayedSpellEvent delayedSpellEvent;

    /** 上下文附件（用于扩展数据） */
    public Map<ResourceLocation, IContextAttachment> attachments = new HashMap<>();

    public SpellContext(Level level,@NotNull Spell spell, @Nullable LivingEntity caster, IWrappedCaster wrappedCaster) {
        this.level = level;
        this.spell = spell;
        this.caster = caster;
        this.colors = spell.color.clone();
        this.wrappedCaster = wrappedCaster;
    }

    public SpellContext(Level level,@NotNull Spell spell, @Nullable LivingEntity caster, IWrappedCaster wrappedCaster, ItemStack casterTool) {
        this(level, spell, caster, wrappedCaster);
        this.casterTool = casterTool.copy();
    }

    /**
     * 从实体创建法术上下文
     * @param spell 法术
     * @param caster 施法者
     * @param castingTool 施法工具
     * @return 法术上下文
     */
    public static SpellContext fromEntity(@NotNull Spell spell, @NotNull LivingEntity caster, ItemStack castingTool){
        return new SpellContext(caster.level, spell, caster, LivingCaster.from(caster), castingTool);
    }

    /**
     * 设置包装施法者
     * @param caster 包装施法者
     * @return 上下文（链式调用）
     */
    public SpellContext withWrappedCaster(IWrappedCaster caster){
        this.wrappedCaster = caster;
        if(caster instanceof LivingCaster livingCaster){
            this.caster = livingCaster.livingEntity;
        }
        return this;
    }

    /**
     * 设置父上下文
     * @param parent 父上下文
     * @return 上下文（链式调用）
     */
    public SpellContext withParent(SpellContext parent){
        this.previousContext = parent;
        return this;
    }

    /**
     * 获取或创建上下文附件
     * @param id 附件ID
     * @param attachment 附件实例
     * @return 附件实例
     */
    public <T extends IContextAttachment> T getOrCreateAttachment(ResourceLocation id, T attachment){
        return (T) attachments.computeIfAbsent(id, k -> attachment);
    }

    /**
     * 获取上下文附件
     * @param id 附件ID
     * @return 附件实例（可能为null）
     */
    public @Nullable <T extends IContextAttachment> T getAttachment(ResourceLocation id){
        return (T) attachments.get(id);
    }

    /**
     * 获取下一个魔符
     * @return 下一个魔符（可能为null）
     */
    public @Nullable AbstractSpellPart nextPart() {
        this.currentIndex++;
        AbstractSpellPart part = null;
        try {
            part = getSpell().recipe.get(currentIndex - 1);
        } catch (Throwable e) {
            System.out.println("=======");
            System.out.println("Invalid spell cast found! This is a bug and should be reported!");
            System.out.println(spell.getDisplayString());
            System.out.println("Casting player: ");
            System.out.println(caster);
            System.out.println("Casting tile:");
            System.out.println(castingTile);
            System.out.println("=======");
            e.printStackTrace();
        }
        return part;
    }

    /**
     * 返回链式法术中的新上下文，由IContextManipulator生成或通过克隆此上下文并设置法术为剩余法术。
     * 新上下文的previousContext会设置为当前上下文。
     * @return 子上下文
     */
    public @NotNull SpellContext makeChildContext() {
        Spell remainder = getRemainingSpell();
        for(AbstractSpellPart spellPart : remainder.recipe){
            if(spellPart instanceof IContextManipulator manipulator){
                boolean shouldPush = manipulator.shouldPushContext(this);
                SpellContext newContext = manipulator.manipulate(this);
                if(newContext != null && shouldPush){
                    newContext.withParent(this);
                    return newContext;
                }
            }
        }
        SpellContext newContext = this.clone();
        newContext.previousContext = this;
        newContext.spell = remainder;
        newContext.currentIndex = 0;
        return newContext;
    }

    /**
     * 判断是否还有下一个魔符
     * @return 是否有下一个
     */
    public boolean hasNextPart() {
        return spell.isValid() && !isCanceled() && !this.isDelayed() && currentIndex < spell.recipe.size();
    }

    /**
     * 重置施法计数器
     * @return 上下文（链式调用）
     */
    public SpellContext resetCastCounter() {
        this.currentIndex = 0;
        this.isCanceled = false;
        return this;
    }

    /**
     * 设置粒子颜色
     * @param colors 粒子颜色
     * @return 上下文（链式调用）
     */
    public SpellContext withColors(ParticleColor colors) {
        this.colors = colors;
        return this;
    }

    /**
     * 设置法术
     * @param spell 法术
     * @return 上下文（链式调用）
     */
    public SpellContext withSpell(Spell spell) {
        this.spell = spell;
        return this;
    }

    /**
     * 返回非null的施法者。
     * 如果没有实际实体施法，默认返回假玩家。
     * 通常方块会在此上下文中设置施法者，但施法者可以为null。
     * @return 施法者实体
     */
    public@NotNull LivingEntity getUnwrappedCaster() {
        LivingEntity shooter = this.caster;
        if (shooter == null && this.castingTile != null) {
            shooter = ANFakePlayer.getPlayer((ServerLevel) level);
            BlockPos pos = this.castingTile.getBlockPos();
            shooter.setPos(pos.getX(), pos.getY(), pos.getZ());
        }
        shooter = shooter == null ? ANFakePlayer.getPlayer((ServerLevel) level) : shooter;
        return shooter;
    }

    /**
     * 获取包装的施法者
     * @return 包装施法者
     */
    public @NotNull IWrappedCaster getCaster(){
        return wrappedCaster;
    }
    
    /**
     * 获取施法工具
     * @return 施法工具
     */
    public ItemStack getCasterTool(){ return casterTool;}

    /**
     * 获取施法者类型（已废弃）
     */
    @Deprecated(forRemoval = true, since = "3.4.0")
    public CasterType getType() {
        return this.type == null ? this.wrappedCaster.getCasterType() : type;
    }

    /**
     * 获取当前索引
     * @return 当前索引
     */
    public int getCurrentIndex() {
        return currentIndex;
    }

    /**
     * 设置当前索引（小心使用，可能超出边界）
     * @param newIndex 新索引
     */
    public void setCurrentIndex(int newIndex) {
        this.currentIndex = newIndex;
    }

    /**
     * 是否已取消
     * @return 是否已取消
     */
    public boolean isCanceled() {
        return isCanceled;
    }

    /**
     * 设置取消状态（默认原因）
     * @param canceled 是否取消
     */
    public void setCanceled(boolean canceled){
        setCanceled(canceled, CancelReason.NEW_CONTEXT);
    }

    /**
     * 设置取消状态，并在取消时通知所有剩余魔符。
     * @param canceled 新的取消状态
     * @param cancelReason 取消原因
     * @return 取消状态
     */
    public boolean setCanceled(boolean canceled, @Nullable CancelReason cancelReason) {
        isCanceled = canceled;
        this.cancelReason = cancelReason;
        if(isCanceled) {
            Spell remainder = getRemainingSpell();
            for (AbstractSpellPart spellPart : remainder.recipe) {
                boolean keepChecking = spellPart.contextCanceled(this);
                if (!keepChecking) {
                    break;
                }
            }
        }
        return isCanceled;
    }

    /**
     * 不触发副作用地设置isCanceled为true。
     * 用于法术的突然终止。应尽可能使用setCanceled。
     */
    public void stop(){
        this.isCanceled = true;
        cancelReason = CancelReason.TERMINATED;
    }

    /**
     * 设置延迟法术事件
     * @param spellEvent 延迟事件
     */
    public void delay(DelayedSpellEvent spellEvent){
        this.delayedSpellEvent = spellEvent;
    }

    /**
     * 获取延迟法术事件
     * @return 延迟事件
     */
    public DelayedSpellEvent getDelayedSpellEvent(){
        return delayedSpellEvent;
    }

    /**
     * 是否处于延迟状态
     * @return 是否延迟
     */
    public boolean isDelayed(){
        return delayedSpellEvent != null && delayedSpellEvent.duration > 0;
    }

    /**
     * 获取法术
     * @return 法术（如果为null则返回空法术）
     */
    public @NotNull Spell getSpell() {
        return spell == null ? new Spell() : spell;
    }

    /**
     * 返回一个新的法术副本，其配方设置为未解析的剩余法术。
     * @return 剩余法术
     */
    public @NotNull Spell getRemainingSpell() {
        Spell remainder = getSpell().clone();
        if (getCurrentIndex() >= getSpell().recipe.size())
            return remainder.setRecipe(new ArrayList<>());

        return remainder.setRecipe(new ArrayList<>(getSpell().recipe.subList(getCurrentIndex(), getSpell().recipe.size())));
    }

    /**
     * 获取上一个上下文
     * @return 上一个上下文（可能为null）
     */
    public @Nullable SpellContext getPreviousContext(){
        return previousContext;
    }

    @Override
    public SpellContext clone() {
        try {
            SpellContext clone = (SpellContext) super.clone();
            clone.spell = this.spell.clone();
            clone.colors = this.colors.clone();
            clone.tag = this.tag.copy();
            clone.caster = this.caster;
            clone.castingTile = this.castingTile;
            clone.casterTool = this.casterTool.copy();
            clone.type = this.type;
            clone.level = this.level;
            clone.wrappedCaster = this.wrappedCaster;
            clone.previousContext = this.previousContext == null ? null : this.previousContext.clone();
            clone.attachments = attachments.isEmpty() ? new HashMap<>() :new HashMap<>(attachments);
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }

    /**
     * 获取粒子颜色（返回副本）
     * @return 粒子颜色
     */
    public ParticleColor getColors() {
        return colors.clone();
    }

    /**
     * 设置粒子颜色
     * @param colors 粒子颜色
     */
    public void setColors(ParticleColor colors) {
        this.colors = colors;
    }

    /**
     * 设置施法者
     * @param caster 施法者
     */
    public void setCaster(@Nullable LivingEntity caster) {
        this.caster = caster;
    }

    /**
     * 设置施法工具
     * @param stack 物品栈
     */
    public void setCasterTool(ItemStack stack) {
        this.casterTool = stack.copy();
    }

    /**
     * 获取取消原因
     * @return 取消原因（可能为null）
     */
    @Nullable
    public CancelReason getCancelReason() {
        return cancelReason;
    }

    /**
     * 施法者类型，用于移除或更改可能导致问题的效果行为，如GUI打开效果。
     */
    //TODO: Move caster type to own class
    public static class CasterType {
        public static final CasterType RUNE = new CasterType("rune");
        public static final CasterType TURRET = new CasterType("turret");
        public static final CasterType ENTITY = new CasterType("entity");
        public static final CasterType OTHER = new CasterType("other");
        public static final CasterType LIVING_ENTITY = new CasterType("living_entity");
        public static final CasterType PLAYER = new CasterType("player");
        public String id;

        public CasterType(String id) {
            this.id = id;
        }
    }
}
