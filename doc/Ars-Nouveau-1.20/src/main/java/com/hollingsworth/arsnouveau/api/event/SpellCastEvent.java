package com.hollingsworth.arsnouveau.api.event;

import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 法术施放事件，在法术开始施放时触发。
 * 可以取消此事件以阻止法术施放。
 */
@Cancelable
public class SpellCastEvent extends LivingEvent {

    /** 当前法术 */
    public Spell spell;
    /** 法术上下文 */
    public SpellContext context;

    public SpellCastEvent(Spell spell, SpellContext context) {
        super(context.getUnwrappedCaster());
        this.spell = spell;
        this.context = context;
    }

    /**
     * 获取世界对象
     * @return 世界对象
     */
    public Level getWorld() {
        return this.getEntity().level;
    }
}