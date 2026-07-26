package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.api.particle.ParticleColorRegistry;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 法术类，代表一个完整的法术配方。
 * 包含魔符列表、名称、颜色和音效等信息。
 */
public class Spell implements Cloneable {

    /** 法术配方（魔符列表） */
    public List<AbstractSpellPart> recipe = new ArrayList<>();
    /** 法术名称 */
    public String name = "";
    /** 法术粒子颜色 */
    public ParticleColor color = ParticleColor.defaultParticleColor();
    /** 法术施放音效 */
    public ConfiguredSpellSound sound = ConfiguredSpellSound.DEFAULT;

    /**
     * 根据魔符列表创建法术
     * @param recipe 魔符列表
     */
    public Spell(List<AbstractSpellPart> recipe) {
        this.recipe = recipe == null ? new ArrayList<>() : new ArrayList<>(recipe); // 安全检查，防止方块初始化时传入null
    }

    /** 创建空法术 */
    public Spell() {
    }

    /**
     * 根据可变参数创建法术
     * @param spellParts 魔符数组
     */
    public Spell(AbstractSpellPart... spellParts) {
        super();
        add(spellParts);
    }

    /**
     * 添加单个魔符到法术配方
     * @param spellPart 魔符
     * @return 当前法术（链式调用）
     */
    public Spell add(AbstractSpellPart spellPart) {
        recipe.add(spellPart);
        return this;
    }

    /**
     * 添加多个魔符到法术配方
     * @param spellParts 魔符数组
     * @return 当前法术（链式调用）
     */
    public Spell add(AbstractSpellPart... spellParts) {
        for (AbstractSpellPart part : spellParts)
            add(part);
        return this;
    }

    /**
     * 添加指定数量的魔符到法术配方
     * @param spellPart 魔符
     * @param count 数量
     * @return 当前法术（链式调用）
     */
    public Spell add(AbstractSpellPart spellPart, int count) {
        for (int i = 0; i < count; i++)
            recipe.add(spellPart);
        return this;
    }

    /**
     * 设置法术配方
     * @param recipe 魔符列表
     * @return 当前法术（链式调用）
     */
    public Spell setRecipe(@NotNull List<AbstractSpellPart> recipe) {
        this.recipe = recipe;
        return this;
    }

    /**
     * 设置法术粒子颜色
     * @param color 粒子颜色
     * @return 当前法术（链式调用）
     */
    public Spell withColor(@NotNull ParticleColor color) {
        this.color = color;
        return this;
    }

    /**
     * 设置法术施放音效
     * @param sound 配置的音效
     * @return 当前法术（链式调用）
     */
    public Spell withSound(@NotNull ConfiguredSpellSound sound){
        this.sound = sound;
        return this;
    }

    /**
     * 获取法术大小（魔符数量）
     * @return 魔符数量
     */
    public int getSpellSize() {
        return recipe.size();
    }

    /**
     * 获取法术的形态魔符（第一个魔符）
     * @return 形态魔符（可能为null）
     */
    public @Nullable AbstractCastMethod getCastMethod() {
        if (this.recipe == null || this.recipe.isEmpty())
            return null;
        return this.recipe.get(0) instanceof AbstractCastMethod ? (AbstractCastMethod) recipe.get(0) : null;
    }

    /**
     * 获取指定位置之后的所有增强魔符
     * @param startPosition 起始位置
     * @param caster 施法者（用于检查增强兼容性）
     * @return 增强魔符列表
     */
    public List<AbstractAugment> getAugments(int startPosition, @Nullable LivingEntity caster) {
        ArrayList<AbstractAugment> augments = new ArrayList<>();
        if (recipe == null || recipe.isEmpty())
            return augments;
        for (int j = startPosition + 1; j < recipe.size(); j++) {
            AbstractSpellPart nextGlyph = recipe.get(j);
            if (nextGlyph instanceof AbstractAugment augment) {
                augments.add(augment);
            } else {
                break;
            }
        }

        return augments;
    }

    /**
     * 获取指定魔符在法术中出现的次数
     * @param spellPart 魔符
     * @return 出现次数
     */
    public int getInstanceCount(AbstractSpellPart spellPart) {
        int count = 0;
        for (AbstractSpellPart abstractSpellPart : this.recipe) {
            if (abstractSpellPart.equals(spellPart))
                count++;
        }
        return count;
    }

    /**
     * 获取指定位置之后指定增强魔符的数量
     * @param startPosition 起始位置
     * @param caster 施法者
     * @param augment 增强魔符
     * @return 数量
     */
    public int getBuffsAtIndex(int startPosition, @Nullable LivingEntity caster, AbstractAugment augment) {
        return (int) getAugments(startPosition, caster).stream().filter(a -> a.equals(augment)).count();
    }

    /**
     * 计算法术的魔力消耗
     * @return 总消耗
     */
    public int getCost(){
        int cost = 0;
        AbstractSpellPart augmentedPart = null;
        for(AbstractSpellPart part : recipe){
            if(part == null)
                continue;
            if(!(part instanceof AbstractAugment))
                augmentedPart = part;

            if(augmentedPart != null && part instanceof AbstractAugment augment) {
                cost += augment.getCostForPart(augmentedPart);
            }else {
                cost += part.getCastingCost();
            }
        }
        return cost;
    }

    /**
     * 判断法术是否为空
     * @return 是否为空
     */
    public boolean isEmpty() {
        return recipe == null || recipe.isEmpty();
    }

    /**
     * 序列化法术后NBT标签
     * @return NBT标签
     */
    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.put("spellColor", color.serialize());
        tag.put("sound", sound.serialize());
        CompoundTag recipeTag = new CompoundTag();
        for (int i = 0; i < recipe.size(); i++) {
            AbstractSpellPart part = recipe.get(i);
            recipeTag.putString("part" + i, part.getRegistryName().toString());
        }
        recipeTag.putInt("size", recipe.size());
        tag.put("recipe", recipeTag);
        return tag;
    }

    /**
     * 从NBT标签解析法术
     * @param tag NBT标签
     * @return 法术实例
     */
    public static Spell fromTag(@Nullable CompoundTag tag) {
        if (tag == null)
            return new Spell();
        Spell spell = new Spell();
        spell.name = tag.getString("name");
        spell.color = ParticleColorRegistry.from(tag.getCompound("spellColor"));
        spell.sound = ConfiguredSpellSound.fromTag(tag.getCompound("sound"));
        CompoundTag recipeTag = tag.getCompound("recipe");
        int size = recipeTag.getInt("size");
        for (int i = 0; i < size; i++) {
            ResourceLocation registryName = new ResourceLocation(recipeTag.getString("part" + i));
            AbstractSpellPart part = GlyphRegistry.getSpellpartMap().get(registryName);
            if (part != null)
                spell.recipe.add(part);
        }
        return spell;
    }

    /**
     * 获取法术的显示字符串（用于日志和调试）
     * @return 显示字符串
     */
    public String getDisplayString() {
        StringBuilder str = new StringBuilder();

        for (int i = 0; i < recipe.size(); i++) {
            AbstractSpellPart spellPart = recipe.get(i);
            int num = 1;
            for (int j = i + 1; j < recipe.size(); j++) {
                if (spellPart.name.equals(recipe.get(j).name))
                    num++;
                else
                    break;
            }
            if (num > 1) {
                str.append(spellPart.getLocaleName()).append(" x").append(num);
                i += num - 1;
            } else {
                str.append(spellPart.getLocaleName());
            }
            if (i < recipe.size() - 1) {
                str.append(" -> ");
            }
        }
        return str.toString();
    }

    /**
     * 判断法术是否有效（非空）
     * @return 是否有效
     */
    public boolean isValid() {
        return !this.isEmpty();
    }

    /**
     * 在指定索引处添加指定数量的魔符
     * @param spellPart 魔符
     * @param count 数量
     * @param index 索引
     * @return 当前法术（链式调用）
     */
    public Spell add(AbstractSpellPart spellPart, int count, int index) {
        for (int i = 0; i < count; i++)
            recipe.add(index, spellPart);
        return this;
    }

    /**
     * 序列化法术配方为资源位置列表
     * @return 资源位置列表
     */
    public List<ResourceLocation> serializeRecipe(){
        return this.recipe.stream().map(AbstractSpellPart::getRegistryName).toList();
    }

    @Override
    public Spell clone() {
        try {
            Spell clone = (Spell) super.clone();
            clone.recipe = new ArrayList<>(this.recipe);
            clone.color = this.color.clone();
            clone.sound = this.sound;
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}