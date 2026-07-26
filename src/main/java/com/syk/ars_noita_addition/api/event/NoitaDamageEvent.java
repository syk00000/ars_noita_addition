package com.syk.ars_noita_addition.api.event;

import com.syk.ars_noita_addition.api.damage.NoitaDamageProperty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

public class NoitaDamageEvent extends Event {
    private final Entity target;
    private final LivingEntity caster;
    private final NoitaDamageProperty damageProperty;
    
    public NoitaDamageEvent(Entity target, LivingEntity caster, NoitaDamageProperty damageProperty) {
        this.target = target;
        this.caster = caster;
        this.damageProperty = damageProperty;
    }
    
    public Entity getTarget() {
        return target;
    }
    
    public LivingEntity getCaster() {
        return caster;
    }
    
    public NoitaDamageProperty getDamageProperty() {
        return damageProperty;
    }
}