package com.hollingsworth.arsnouveau.api.spell;

import net.minecraft.resources.ResourceLocation;

/**
 * 法术取消原因记录类，用于标识法术被取消的原因。
 */
public record CancelReason(ResourceLocation id) {
    /** 过滤器失败，命中目标不满足过滤条件 */
    public static CancelReason FILTER_FAILED = new CancelReason(new ResourceLocation("ars_nouveau", "filter_failed"));
    
    /**
     * 当法术因为解析方式改变而被取消时使用。
     * 用于如环绕之球（Orbit）或延迟（Delay）等情况。
     */
    public static CancelReason NEW_CONTEXT = new CancelReason(new ResourceLocation("ars_nouveau", "new_context"));

    /**
     * 如果法术被终止且不应继续执行时使用。
     * 用于魔法取消或当一个全新的上下文将被替换时。
     */
    public static CancelReason TERMINATED = new CancelReason(new ResourceLocation("ars_nouveau", "terminated"));
}