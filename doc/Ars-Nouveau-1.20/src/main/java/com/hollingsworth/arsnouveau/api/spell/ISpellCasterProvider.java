package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * 法术施法者提供者接口，用于从物品中获取法术施法者。
 */
public interface ISpellCasterProvider {

    /**
     * 获取法术施法者
     * @return 法术施法者
     */
    ISpellCaster getSpellCaster();

    /**
     * 从物品栈获取法术施法者
     * @param stack 物品栈
     * @return 法术施法者
     */
    default ISpellCaster getSpellCaster(ItemStack stack) {
        return getSpellCaster(stack.getOrCreateTag());
    }

    /**
     * 从NBT标签获取法术施法者
     * @param tag NBT标签
     * @return 法术施法者
     */
    ISpellCaster getSpellCaster(CompoundTag tag);

}