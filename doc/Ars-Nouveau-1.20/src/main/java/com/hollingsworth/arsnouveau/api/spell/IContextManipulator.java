package com.hollingsworth.arsnouveau.api.spell;

import java.util.HashSet;
import java.util.Set;

/**
 * 上下文操作器接口，允许魔符操作和修改法术上下文。
 * 用于如环绕之球（Orbit）等需要改变法术解析上下文的情况。
 */
public interface IContextManipulator {

    /**
     * 在 manipulate 之前调用，用于确定是否应该推送新上下文。
     * 返回 false 将不会在 SpellContext#makeChildContext 中推送新上下文。
     * @param context 当前法术上下文
     * @return 是否推送新上下文
     */
    default boolean shouldPushContext(SpellContext context){
        return true;
    }

    /**
     * 允许你操作现有上下文或返回一个新上下文（如果 shouldPushContext 返回 true）。
     * @param context 当前法术上下文
     * @return 操作后的上下文（可能是新上下文）
     */
    SpellContext manipulate(SpellContext context);

    /**
     * 如果此魔符出现在某些魔符之前，重置这些魔符的组合限制验证器。
     * @return 要绕过组合限制的魔符集合
     */
    default Set<AbstractSpellPart> bypassCombinationLimitsFor(){
        return new HashSet<>();
    }

    /**
     * 如果此魔符出现在某些魔符之前，重置这些魔符的出现次数限制验证器。
     * @return 要绕过出现次数限制的魔符集合
     */
    default Set<AbstractSpellPart> bypassOccurrenceLimitsFor(){
        return new HashSet<>();
    }
}