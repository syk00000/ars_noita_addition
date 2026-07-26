package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.ArsNouveau;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 法术等级类，用于标识法术的等级。
 * 等级决定了法术可以存储在哪些物品中（如法术书、法杖等）。
 */
public class SpellTier {
    /** 等级映射表，用于通过等级值获取等级实例 */
    public static final ConcurrentHashMap<Integer, SpellTier> SPELL_TIER_MAP = new ConcurrentHashMap<>();

    /** 一级法术 */
    public static SpellTier ONE = createTier(new ResourceLocation(ArsNouveau.MODID, "one"), 1);
    /** 二级法术 */
    public static SpellTier TWO = createTier(new ResourceLocation(ArsNouveau.MODID, "two"), 2);
    /** 三级法术 */
    public static SpellTier THREE = createTier(new ResourceLocation(ArsNouveau.MODID, "three"), 3);
    /** 创造模式法术（无限制） */
    public static SpellTier CREATIVE = createTier(new ResourceLocation(ArsNouveau.MODID, "creative"), 99);

    /** 等级值 */
    public int value;
    /** 等级ID */
    public ResourceLocation id;

    /**
     * 已废弃，请使用 createTier 方法
     */
    @Deprecated
    public SpellTier(ResourceLocation id, int value) {
        this.value = value;
        this.id = id;
        if(value > 99){
            throw new IllegalArgumentException("法术等级不能大于99");
        }
    }

    /**
     * 创建法术等级
     * @param id 等级ID
     * @param value 等级值
     * @return 法术等级实例
     */
    public static SpellTier createTier(ResourceLocation id, int value){
        SpellTier tier = new SpellTier(id, value);
        SPELL_TIER_MAP.put(value, tier);
        return tier;
    }
}