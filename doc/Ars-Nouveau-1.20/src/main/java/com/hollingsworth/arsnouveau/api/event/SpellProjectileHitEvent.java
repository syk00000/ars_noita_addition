package com.hollingsworth.arsnouveau.api.event;

import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.EntityEvent;

/**
 * 魔法弹命中事件，当法术弹射物命中目标时触发。
 * 为附属模组提供，基础模组不使用此事件。
 */
public class SpellProjectileHitEvent extends EntityEvent {
    /** 命中结果 */
    public HitResult hit;
    /** 弹射物实体 */
    public EntityProjectileSpell projectile;

    public SpellProjectileHitEvent(EntityProjectileSpell entity, HitResult result) {
        super(entity);
        projectile = entity;
        hit = result;
    }

    /**
     * 获取弹射物实体
     * @return 弹射物实体
     */
    public EntityProjectileSpell getProjectile(){
        return projectile;
    }

    /**
     * 获取命中结果
     * @return 命中结果
     */
    public HitResult getHitResult(){
        return hit;
    }

    @Override
    public boolean isCancelable() {
        return true;
    }
}