package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 过滤器接口，用于在附属模组之间建立通用标准，创建和使用作为过滤器的魔符。
 * 基础模组从不检查过滤器。
 */
public interface IFilter{

    /**
     * 判断过滤器是否允许方块命中
     * @param target 方块命中结果
     * @param level 世界对象
     * @return 是否允许
     */
    boolean shouldResolveOnBlock(BlockHitResult target, Level level);

    /**
     * 默认方法，将位置/方向包装成 BlockHitResult 调用实际方法
     * @param pos 方块位置
     * @param direction 方向
     * @param level 世界对象
     * @return 是否允许
     */
    default boolean shouldResolveOnBlock(BlockPos pos, Direction direction, Level level){
        return shouldResolveOnBlock(
                new BlockHitResult(new Vec3(pos.getX(), pos.getY(), pos.getZ()), direction, pos, false)
        ,level);
    }

    /**
     * 判断过滤器是否允许实体命中
     * @param target 实体命中结果
     * @param level 世界对象
     * @return 是否允许
     */
    boolean shouldResolveOnEntity(EntityHitResult target, Level level);

    /**
     * 默认方法，将实体包装成 EntityHitResult 调用实际方法
     * @param entity 实体
     * @param level 世界对象
     * @return 是否允许
     */
    default boolean shouldResolveOnEntity(Entity entity, Level level){
        return shouldResolveOnEntity(new EntityHitResult(entity),level);
    }

    /**
     * 判断法术是否应该影响命中目标
     * @param rayTraceResult 即将被法术影响的方块或实体
     * @param level 世界对象
     * @return 如果过滤器通过返回true，否则返回false
     */
    default boolean shouldAffect(HitResult rayTraceResult, Level level){
        if (rayTraceResult instanceof BlockHitResult block) return shouldResolveOnBlock(block,level);
        else if (rayTraceResult instanceof EntityHitResult entity) return shouldResolveOnEntity(entity,level);
        else return false;
    }

}
