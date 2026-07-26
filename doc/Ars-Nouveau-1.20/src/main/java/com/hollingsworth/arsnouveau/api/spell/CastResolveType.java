package com.hollingsworth.arsnouveau.api.spell;

/**
 * 由形态魔符（AbstractCastMethod）的 onCast 方法返回，用于表示法术施放是否成功。
 * 法术解析器（SpellResolver）可以根据这些状态来决定是否消耗魔力或其他资源。
 */
public class CastResolveType {

    /** 成功：法术施放成功，消耗魔力 */
    public static final CastResolveType SUCCESS = new CastResolveType("success", true);
    /** 失败：法术施放失败，不消耗魔力 */
    public static final CastResolveType FAILURE = new CastResolveType("failure", false);
    /** 成功但不消耗：法术施放成功，但不消耗魔力 */
    public static final CastResolveType SUCCESS_NO_EXPEND = new CastResolveType("success_no_expend", true);

    /** 状态ID */
    public String id;
    /** 法术是否实际施放成功 */
    public boolean wasSuccess;

    public CastResolveType(String id, boolean wasSuccess) {
        this.id = id;
        this.wasSuccess = wasSuccess;
    }
}