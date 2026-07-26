package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.ArsNouveau;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 炮塔法术施法者，继承自法术施法者，用于炮塔方块。
 * 主要区别在于使用不同的TagID来存储数据。
 */
public class TurretSpellCaster extends SpellCaster {

    public TurretSpellCaster(ItemStack stack) {
        super(stack);
    }

    public TurretSpellCaster(CompoundTag itemTag) {
        super(itemTag);
    }

    /**
     * 获取炮塔施法者的TagID
     * @return TagID
     */
    @Override
    public ResourceLocation getTagID() {
        return new ResourceLocation(ArsNouveau.MODID, "turret_caster");
    }
}