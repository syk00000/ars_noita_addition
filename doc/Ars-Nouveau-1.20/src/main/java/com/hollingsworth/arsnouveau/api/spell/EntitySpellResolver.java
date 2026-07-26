package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 特殊的法术解析器，忽略玩家限制（如魔力消耗）。
 * 用于召唤物或其他实体施放法术的场景。
 */
public class EntitySpellResolver extends SpellResolver {

    public EntitySpellResolver(SpellContext context) {
        super(context);
    }

    /**
     * 在实体上施放法术（便捷方法）
     * @param target 目标实体
     */
    public void onCastOnEntity(LivingEntity target) {
        super.onCastOnEntity(ItemStack.EMPTY, target, InteractionHand.MAIN_HAND);
    }

    /**
     * 重写魔力检查方法，始终返回true（不检查魔力）
     * @param entity 施法者实体
     * @return 始终返回true
     */
    @Override
    protected boolean enoughMana(LivingEntity entity) {
        return true;
    }
}