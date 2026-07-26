package com.hollingsworth.arsnouveau.api.event;

import com.hollingsworth.arsnouveau.api.spell.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 效果解析事件，在单个效果魔符解析过程中触发。
 * 包含解析前和解析后两个阶段。
 */
public class EffectResolveEvent extends Event {
    /** 世界对象 */
    public Level world;
    /** 施法者 */
    public @NotNull LivingEntity shooter;
    /** 命中结果 */
    public HitResult rayTraceResult;
    /** 当前法术 */
    public Spell spell;
    /** 法术上下文 */
    public SpellContext context;
    /** 正在解析的效果魔符 */
    public AbstractEffect resolveEffect;
    /** 法术统计 */
    public SpellStats spellStats;
    /** 法术解析器 */
    public SpellResolver resolver;

    private EffectResolveEvent(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext spellContext, AbstractEffect resolveEffect, SpellStats spellStats, SpellResolver spellResolver) {
        this.world = world;
        this.shooter = shooter;
        this.rayTraceResult = result;
        this.spell = spell;
        this.context = spellContext;
        this.resolveEffect = resolveEffect;
        this.spellStats = spellStats;
        this.resolver = spellResolver;
    }

    /**
     * 在魔符解析前触发（法术统计已计算完成）。
     * 可在此阶段修改法术或统计数据。可以取消此事件以阻止解析继续。
     */
    public static class Pre extends EffectResolveEvent {
        public Pre(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext spellContext, AbstractEffect resolveEffect, SpellStats spellStats, SpellResolver spellResolver) {
            super(world, shooter, result, spell, spellContext, resolveEffect, spellStats, spellResolver);
        }

        @Override
        public boolean isCancelable() {
            return true;
        }
    }

    /**
     * 在魔符解析完成后触发。不可取消。
     */
    public static class Post extends EffectResolveEvent {

        public Post(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext spellContext, AbstractEffect resolveEffect, SpellStats spellStats, SpellResolver spellResolver) {
            super(world, shooter, result, spell, spellContext, resolveEffect, spellStats, spellResolver);
        }

        @Override
        public boolean isCancelable() {
            return false;
        }
    }
}