package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * 法术学派类，魔符所属的魔法学派。
 * 注意：属于子学派的法术也被认为是属于父学派的一部分。
 */
public class SpellSchool {
    /** 学派ID */
    private final String id;
    /** 子学派集合 */
    private Set<SpellSchool> subSchools = new HashSet<>();
    /** 属于此学派的魔符集合 */
    private Set<AbstractSpellPart> spellParts = new HashSet<>();

    public SpellSchool(String id) {
        this.id = id;
    }

    /**
     * 判断魔符是否属于此学派（包括子学派）
     * @param part 魔符
     * @return 是否属于此学派
     */
    public boolean isPartOfSchool(AbstractSpellPart part) {
        if (getSpellParts().contains(part))
            return true;
        for (SpellSchool spellSchool : getSubSchools()) {
            if (spellSchool.getSpellParts().contains(part))
                return true;
        }
        return false;
    }

    /**
     * 添加魔符到此学派
     * @param spellPart 魔符
     * @return 是否添加成功
     */
    public boolean addSpellPart(AbstractSpellPart spellPart) {
        return getSpellParts().add(spellPart);
    }

    /**
     * 获取学派的文本组件（翻译后的名称）
     * @return 文本组件
     */
    public Component getTextComponent() {
        return Component.translatable("ars_nouveau.school." + getId());
    }

    /**
     * 获取学派ID
     * @return 学派ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取子学派集合
     * @return 子学派集合
     */
    public Set<SpellSchool> getSubSchools() {
        return subSchools;
    }

    /**
     * 设置子学派集合
     * @param subSchools 子学派集合
     */
    public void setSubSchools(Set<SpellSchool> subSchools) {
        this.subSchools = subSchools;
    }

    /**
     * 添加子学派（链式调用）
     * @param spellSchool 子学派
     * @return 当前学派
     */
    public SpellSchool withSubSchool(SpellSchool spellSchool) {
        this.getSubSchools().add(spellSchool);
        return this;
    }

    /**
     * 获取属于此学派的魔符集合
     * @return 魔符集合
     */
    public Set<AbstractSpellPart> getSpellParts() {
        return spellParts;
    }

    /**
     * 设置属于此学派的魔符集合
     * @param spellParts 魔符集合
     */
    public void setSpellParts(Set<AbstractSpellPart> spellParts) {
        this.spellParts = spellParts;
    }
}