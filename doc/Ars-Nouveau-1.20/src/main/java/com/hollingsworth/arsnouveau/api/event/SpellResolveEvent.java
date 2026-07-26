package com.hollingsworth.arsnouveau.api.event;

import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 法术解析事件，在法术效果解析过程中触发。
 * 包含解析前和解析后两个阶段。
 */
public class SpellResolveEvent extends Event {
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
    /** 法术解析器 */
    public SpellResolver resolver;

    private SpellResolveEvent(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext spellContext, SpellResolver resolver) {
        this.world = world;
        this.shooter = shooter;
        this.rayTraceResult = result;
        this.spell = spell;
        this.context = spellContext;
        this.resolver = resolver;
    }

    /**
     * 在法术效果解析前触发。可以取消此事件以阻止解析继续。
     */
    public static class Pre extends SpellResolveEvent {
        public Pre(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext spellContext, SpellResolver resolver) {
            super(world, shooter, result, spell, spellContext, resolver);
        }

        @Override
        public boolean isCancelable() {
            return true;
        }
    }

    /**
     * 在法术效果解析完成后触发。不可取消。
     */
    public static class Post extends SpellResolveEvent {

        public Post(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext spellContext, SpellResolver resolver) {
            super(world, shooter, result, spell, spellContext, resolver);
        }

        @Override
        public boolean isCancelable() {
            return false;
        }
    }
}