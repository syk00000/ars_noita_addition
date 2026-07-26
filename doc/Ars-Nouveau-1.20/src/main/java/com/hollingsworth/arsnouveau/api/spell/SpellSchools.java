package com.hollingsworth.arsnouveau.api.spell;

/**
 * 法术学派定义类，包含所有预定义的法术学派。
 */
public class SpellSchools {

    /** 防护学派 */
    public static SpellSchool ABJURATION = new SpellSchool("abjuration");
    /** 召唤学派 */
    public static SpellSchool CONJURATION = new SpellSchool("conjuration");
    /** 操控学派 */
    public static SpellSchool MANIPULATION = new SpellSchool("manipulation");
    /** 风元素学派 */
    public static SpellSchool ELEMENTAL_AIR = new SpellSchool("air");
    /** 土元素学派 */
    public static SpellSchool ELEMENTAL_EARTH = new SpellSchool("earth");
    /** 火元素学派 */
    public static SpellSchool ELEMENTAL_FIRE = new SpellSchool("fire");
    /** 水元素学派 */
    public static SpellSchool ELEMENTAL_WATER = new SpellSchool("water");
    /** 元素学派（包含风、土、火、水子学派） */
    public static SpellSchool ELEMENTAL = new SpellSchool("elemental").withSubSchool(ELEMENTAL_AIR).withSubSchool(ELEMENTAL_EARTH).withSubSchool(ELEMENTAL_FIRE).withSubSchool(ELEMENTAL_WATER);
}