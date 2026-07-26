package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.resources.ResourceLocation;

import java.io.Serializable;

/**
 * 上下文附件接口，用于向法术上下文中添加自定义数据。
 * 必须实现 Serializable 接口以支持序列化。
 */
public interface IContextAttachment extends Serializable {

    /**
     * 获取附件的唯一ID
     * @return 附件ID
     */
    ResourceLocation id();
}