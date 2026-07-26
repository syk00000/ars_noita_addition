package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.network.chat.MutableComponent;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 法术验证错误接口，用于指示法术构建时的验证错误。
 * <p>
 * 实例从 {@link ISpellValidator#validate(List)} 获取。
 * <p>
 * 此接口不打算由API客户端实现。
 */
public interface SpellValidationError {
    /**
     * 返回此验证错误所指的位置，如果错误表示整个法术有问题则返回 <code>-1</code>。
     * @return 位置索引或 -1
     */
    int getPosition();

    /**
     * 返回此验证错误所指的魔符，如果错误表示整个法术有问题则返回 <code>null</code>。
     * @return 魔符实例或 null
     */
    @Nullable
    AbstractSpellPart getSpellPart();

    /**
     * 创建并返回带有完整错误消息的文本组件，用于报告现有魔符的问题。
     * @return 错误消息文本组件
     */
    MutableComponent makeTextComponentExisting();

    /**
     * 创建并返回带有完整错误消息的文本组件，用于报告向法术添加魔符时将出现的问题。
     * @return 错误消息文本组件
     */
    MutableComponent makeTextComponentAdding();
}