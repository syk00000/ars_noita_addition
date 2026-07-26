package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/**
 * 炮塔行为接口，允许自定义炮塔的施法行为。
 */
public interface ITurretBehavior {

    /**
     * 当炮塔施法时调用。
     * 
     * @param resolver 法术解析器
     * @param serverLevel 服务器世界
     * @param pos 炮塔位置
     * @param fakePlayer 假玩家（炮塔使用的施法者）
     * @param dispensePosition 发射位置
     * @param direction 发射方向
     */
    default void onCast(SpellResolver resolver, ServerLevel serverLevel, BlockPos pos, Player fakePlayer, Position dispensePosition, Direction direction){

    }
}