package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.event.SpellModifierEvent;
import com.hollingsworth.arsnouveau.api.item.ISpellModifierItem;
import com.hollingsworth.arsnouveau.api.util.CuriosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 法术统计类，用于在效果解析前存储和管理法术修饰器。
 * 包含增幅、范围、时长等各种修饰数据。
 */
public class SpellStats {

    /** 是否至少有一个灵敏度增强 */
    private boolean sensitive = false;
    /** 增幅倍率（伤害加成） */
    private double amplification;
    /** 速度倍率 */
    private float acceleration;
    /** 伤害修饰 */
    private double damageModifier;
    /** 时长倍率 */
    private double durationMultiplier;
    /** 范围倍率 */
    private double aoeMultiplier;
    /** 是否随机化 */
    private boolean randomizing;
    /** 增强魔符列表 */
    private List<AbstractAugment> augments;
    /** 修饰物品列表 */
    private List<ItemStack> modifierItems;

    private SpellStats() {
        augments = new ArrayList<>();
        modifierItems = new ArrayList<>();
    }

    /**
     * 获取时长（tick）
     * @return 时长（tick）
     */
    public int getDurationInTicks() {
        return (int) (20.0D * durationMultiplier);
    }

    /**
     * 获取指定增强魔符的数量
     * @param abstractAugment 增强魔符
     * @return 数量
     */
    public int getBuffCount(AbstractAugment abstractAugment) {
        return (int) augments.stream().filter(abstractAugment::equals).count();
    }

    /**
     * 判断是否包含指定增强魔符
     * @param abstractAugment 增强魔符
     * @return 是否包含
     */
    public boolean hasBuff(AbstractAugment abstractAugment) {
        return getBuffCount(abstractAugment) > 0;
    }

    /**
     * 添加工具提示信息
     * @param components 组件列表
     * @return 更新后的组件列表
     */
    public List<Component> addTooltip(List<Component> components) {
        if (this.damageModifier != 0.0d)
            components.add(Component.translatable("tooltip.ars_nouveau.spell_damage", this.damageModifier).setStyle(Style.EMPTY.withColor(ChatFormatting.BLUE)));
        if (this.getDurationMultiplier() != 0.0d)
            components.add(Component.translatable("tooltip.ars_nouveau.duration_modifier", this.getDurationMultiplier()).setStyle(Style.EMPTY.withColor(ChatFormatting.GREEN)));
        if (this.amplification != 0.0d)
            components.add(Component.translatable("tooltip.ars_nouveau.amp_modifier", this.amplification).setStyle(Style.EMPTY.withColor(ChatFormatting.RED)));

        return components;
    }

    /**
     * 获取增幅倍率
     * @return 增幅倍率
     */
    public double getAmpMultiplier() {
        return amplification;
    }

    /**
     * 获取范围倍率
     * @return 范围倍率
     */
    public double getAoeMultiplier() {
        return aoeMultiplier;
    }

    /**
     * 设置增幅倍率
     * @param amplification 增幅倍率
     */
    public void setAmpMultiplier(double amplification) {
        this.amplification = amplification;
    }

    /**
     * 获取速度倍率
     * @return 速度倍率
     */
    public float getAccMultiplier() {
        return acceleration;
    }

    /**
     * 设置速度倍率
     * @param acceleration 速度倍率
     */
    public void setAccMultiplier(float acceleration) {
        this.acceleration = acceleration;
    }

    /**
     * 获取伤害修饰
     * @return 伤害修饰
     */
    public double getDamageModifier() {
        return damageModifier;
    }

    /**
     * 设置伤害修饰
     * @param damageModifier 伤害修饰
     */
    public void setDamageModifier(double damageModifier) {
        this.damageModifier = damageModifier;
    }

    /**
     * 是否随机化
     * @return 是否随机化
     */
    public boolean isRandomized() {
        return randomizing;
    }

    /**
     * 获取时长倍率
     * @return 时长倍率
     */
    public double getDurationMultiplier() {
        return durationMultiplier;
    }

    /**
     * 设置时长倍率
     * @param durationMultiplier 时长倍率
     */
    public void setDurationMultiplier(double durationMultiplier) {
        this.durationMultiplier = durationMultiplier;
    }

    /**
     * 获取增强魔符列表
     * @return 增强魔符列表
     */
    public List<AbstractAugment> getAugments() {
        return augments;
    }

    /**
     * 设置增强魔符列表
     * @param augments 增强魔符列表
     */
    public void setAugments(List<AbstractAugment> augments) {
        this.augments = augments;
    }

    /**
     * 获取修饰物品列表
     * @return 修饰物品列表
     */
    public List<ItemStack> getModifierItems() {
        return modifierItems;
    }

    /**
     * 设置修饰物品列表
     * @param modifierItems 修饰物品列表
     */
    public void setModifierItems(List<ItemStack> modifierItems) {
        this.modifierItems = modifierItems;
    }

    /**
     * 是否灵敏
     * @return 是否灵敏
     */
    public boolean isSensitive() {
        return sensitive;
    }

    /**
     * 法术统计构建器
     */
    public static class Builder {
        private SpellStats spellStats;

        public Builder() {
            this.spellStats = new SpellStats();
        }

        /**
         * 构建法术统计对象
         * @param spellPart 魔符
         * @param rayTraceResult 命中结果
         * @param world 世界对象
         * @param shooter 施法者
         * @param spellContext 法术上下文
         * @return 法术统计对象
         */
        public SpellStats build(AbstractSpellPart spellPart, @Nullable HitResult rayTraceResult, Level world, @Nullable LivingEntity shooter, SpellContext spellContext) {
            for (AbstractAugment abstractAugment : spellStats.augments) {
                abstractAugment.applyModifiers(this, spellPart, rayTraceResult, world, shooter, spellContext);
            }

            for (ItemStack stack : spellStats.modifierItems) {
                if (stack.getItem() instanceof ISpellModifierItem) {
                    for (int i = 0; i < stack.getCount(); i++) {
                        ((ISpellModifierItem) stack.getItem()).applyItemModifiers(stack, this, spellPart, rayTraceResult, world, shooter, spellContext);
                    }
                }
            }
            SpellModifierEvent modifierEvent = new SpellModifierEvent(shooter, this, spellPart, rayTraceResult, world, spellContext);
            MinecraftForge.EVENT_BUS.post(modifierEvent);
            return spellStats;
        }

        /**
         * 构建空的法术统计对象
         * @return 法术统计对象
         */
        public SpellStats build() {
            return spellStats;
        }

        /**
         * 设置灵敏
         * @return 构建器
         */
        public Builder setSensitive() {
            spellStats.sensitive = true;
            return this;
        }

        /**
         * 设置伤害修饰
         * @param damageModifier 伤害修饰
         * @return 构建器
         */
        public Builder setDamageModifier(double damageModifier) {
            spellStats.damageModifier = damageModifier;
            return this;
        }

        /**
         * 添加伤害修饰
         * @param damageModifier 伤害修饰增量
         * @return 构建器
         */
        public Builder addDamageModifier(double damageModifier) {
            spellStats.damageModifier += damageModifier;
            return this;
        }

        /**
         * 设置增强魔符列表
         * @param augments 增强魔符列表
         * @return 构建器
         */
        public Builder setAugments(List<AbstractAugment> augments) {
            spellStats.augments = augments;
            return this;
        }

        /**
         * 从实体获取所有装备物品（手、饰品、护甲）
         * @param entity 实体
         * @return 构建器
         */
        public Builder addItemsFromEntity(@Nullable LivingEntity entity) {
            if (entity == null)
                return this;
            CuriosUtil.getAllWornItems(entity).ifPresent(e -> {
                for (int i = 0; i < e.getSlots(); i++) {
                    ItemStack item = e.getStackInSlot(i);
                    spellStats.modifierItems.add(item);
                }
            });
            for (ItemStack i : entity.getAllSlots()) {
                spellStats.modifierItems.add(i);
            }

            return this;
        }

        /**
         * 添加单个增强魔符
         * @param abstractAugment 增强魔符
         * @return 构建器
         */
        public Builder addAugment(AbstractAugment abstractAugment) {
            spellStats.augments.add(abstractAugment);
            return this;
        }

        /**
         * 设置增幅倍率
         * @param power 增幅倍率
         * @return 构建器
         */
        public Builder setAmplification(double power) {
            spellStats.amplification = power;
            return this;
        }

        /**
         * 添加增幅倍率
         * @param amplification 增幅倍率增量
         * @return 构建器
         */
        public Builder addAmplification(double amplification) {
            spellStats.amplification += amplification;
            return this;
        }

        /**
         * 设置范围倍率
         * @param aoe 范围倍率
         * @return 构建器
         */
        public Builder setAOE(double aoe) {
            spellStats.aoeMultiplier = aoe;
            return this;
        }

        /**
         * 添加范围倍率
         * @param aoe 范围倍率增量
         * @return 构建器
         */
        public Builder addAOE(double aoe) {
            spellStats.aoeMultiplier += aoe;
            return this;
        }

        /**
         * 已废弃，使用addDurationModifier代替
         */
        @Deprecated(forRemoval = true)
        public Builder setDurationModifier(double duration) {
            spellStats.durationMultiplier = duration;
            return this;
        }

        /**
         * 添加时长倍率
         * @param duration 时长倍率增量
         * @return 构建器
         */
        public Builder addDurationModifier(double duration) {
            spellStats.durationMultiplier += duration;
            return this;
        }

        /**
         * 设置速度倍率
         * @param acceleration 速度倍率
         * @return 构建器
         */
        public Builder setAccelerationModifier(float acceleration) {
            spellStats.acceleration = acceleration;
            return this;
        }

        /**
         * 添加速度倍率
         * @param acceleration 速度倍率增量
         * @return 构建器
         */
        public Builder addAccelerationModifier(float acceleration) {
            spellStats.acceleration += acceleration;
            return this;
        }

        /**
         * 设置物品列表
         * @param items 物品列表
         * @return 构建器
         */
        public Builder setItems(List<ItemStack> items) {
            spellStats.modifierItems = items;
            return this;
        }

        /**
         * 添加单个物品
         * @param itemStack 物品栈
         * @return 构建器
         */
        public Builder addItem(ItemStack itemStack) {
            spellStats.modifierItems.add(itemStack);
            return this;
        }

        /**
         * 设置随机化
         * @return 构建器
         */
        public Builder randomize() {
            spellStats.randomizing = true;
            return this;
        }
    }
}
