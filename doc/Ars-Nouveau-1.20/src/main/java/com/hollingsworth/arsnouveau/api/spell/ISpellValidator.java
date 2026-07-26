package com.hollingsworth.arsnouveau.api.spell;

import java.util.List;

/**
 * 描述法术验证器的接口。验证器是分析法术并指示法术是否违反规则的函数。
 * <p>
 * 客户端应从 {@link com.hollingsworth.arsnouveau.api.ArsNouveauAPI} 获取此接口的实例。
 * <p>
 * 此接口不打算由API客户端实现。
 */
public interface ISpellValidator {
    /**
     * 验证给定的法术配方。
     *
     * @param spellRecipe 要验证的法术配方。列表可能包含 <code>null</code> 元素，表示魔符槽位当前为空。
     * @return 发现的所有 {@link SpellValidationError} 列表。
     */
    List<SpellValidationError> validate(List<AbstractSpellPart> spellRecipe);
}