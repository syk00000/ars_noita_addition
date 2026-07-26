package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * 法术施法者实现类，用于处理物品中的法术NBT数据。
 * 支持多槽位法术存储。
 */
public class SpellCaster implements ISpellCaster {

    /** 法术槽位映射表 */
    private Map<Integer, Spell> spells = new HashMap<>();
    /** 当前槽位 */
    private int slot;
    /** 关联的物品栈 */
    public ItemStack stack = ItemStack.EMPTY;
    /** 风味文本（描述性文字） */
    public String flavorText = "";
    /** 是否隐藏法术 */
    public boolean isHidden;
    /** 隐藏的法术配方文本 */
    public String hiddenText = "";

    /**
     * 从物品栈创建法术施法者
     * @param stack 物品栈
     */
    public SpellCaster(ItemStack stack) {
        this(stack.getOrCreateTag());
        this.stack = stack;
    }

    /**
     * 获取当前槽位的法术
     * @return 法术（如果槽位为空则返回空法术）
     */
    @NotNull
    @Override
    public Spell getSpell() {
        return spells.getOrDefault(getCurrentSlot(), new Spell());
    }

    /**
     * 获取指定槽位的法术
     * @param slot 槽位索引
     * @return 法术（如果槽位为空则返回空法术）
     */
    @Override
    public@NotNull Spell getSpell(int slot) {
        return spells.getOrDefault(slot, new Spell());
    }

    /**
     * 获取最大槽位数
     * @return 最大槽位数（默认1）
     */
    @Override
    public int getMaxSlots() {
        return 1;
    }

    /**
     * 获取当前槽位索引
     * @return 当前槽位索引
     */
    @Override
    public int getCurrentSlot() {
        return slot;
    }

    /**
     * 设置当前槽位索引
     * @param slot 新槽位索引
     */
    @Override
    public void setCurrentSlot(int slot) {
        this.slot = slot;
        writeItem(stack);
    }

    /**
     * 在指定槽位设置法术
     * @param spell 法术
     * @param slot 槽位索引
     */
    @Override
    public void setSpell(Spell spell, int slot) {
        this.spells.put(slot, spell);
        writeItem(stack);
    }

    /**
     * 在当前槽位设置法术
     * @param spell 法术
     */
    @Override
    public void setSpell(Spell spell) {
        setSpell(spell, getCurrentSlot());
    }

    /**
     * 获取指定槽位的粒子颜色
     * @param slot 槽位索引
     * @return 粒子颜色
     */
    @Override
    public ParticleColor getColor(int slot) {
        return this.getSpell(slot).color;
    }

    /**
     * 设置风味文本
     * @param str 风味文本
     */
    @Override
    public void setFlavorText(String str) {
        this.flavorText = str;
        writeItem(stack);
    }

    /**
     * 获取指定槽位的法术名称
     * @param slot 槽位索引
     * @return 法术名称
     */
    @Override
    public String getSpellName(int slot) {
        return this.getSpell(slot).name;
    }

    /**
     * 获取当前槽位的法术名称
     * @return 法术名称
     */
    @Override
    public String getSpellName() {
        return this.getSpellName(getCurrentSlot());
    }

    /**
     * 在当前槽位设置法术名称
     * @param name 法术名称
     */
    @Override
    public void setSpellName(String name) {
        setSpellName(name, getCurrentSlot());
    }

    /**
     * 在指定槽位设置法术名称
     * @param name 法术名称
     * @param slot 槽位索引
     */
    @Override
    public void setSpellName(String name, int slot) {
        this.getSpell(slot).name = name;
        writeItem(stack);
    }

    /**
     * 设置法术隐藏状态
     * @param hidden 是否隐藏
     */
    @Override
    public void setSpellHidden(boolean hidden) {
        this.isHidden = hidden;
        writeItem(stack);
    }

    /**
     * 判断法术是否隐藏
     * @return 是否隐藏
     */
    @Override
    public boolean isSpellHidden() {
        return isHidden;
    }

    /**
     * 设置隐藏的法术配方文本
     * @param recipe 配方文本
     */
    @Override
    public void setHiddenRecipe(String recipe) {
        this.hiddenText = recipe;
        writeItem(stack);
    }

    /**
     * 获取隐藏的法术配方文本
     * @return 配方文本
     */
    @Override
    public String getHiddenRecipe() {
        return hiddenText;
    }

    /**
     * 获取风味文本
     * @return 风味文本
     */
    @Override
    public String getFlavorText() {
        return flavorText == null ? "" : flavorText;
    }

    /**
     * 在当前槽位设置粒子颜色
     * @param color 粒子颜色
     */
    @Override
    public void setColor(ParticleColor color) {
        setColor(color, getCurrentSlot());
    }

    /**
     * 在指定槽位设置粒子颜色
     * @param color 粒子颜色
     * @param slot 槽位索引
     */
    @Override
    public void setColor(ParticleColor color, int slot) {
        this.getSpell(slot).color = color;
        writeItem(stack);
    }

    /**
     * 获取指定槽位的音效
     * @param slot 槽位索引
     * @return 配置的音效
     */
   @NotNull
    @Override
    public ConfiguredSpellSound getSound(int slot) {
        return this.getSpell(slot).sound;
    }

    /**
     * 在当前槽位设置音效
     * @param sound 配置的音效
     */
    @Override
    public void setSound(ConfiguredSpellSound sound) {
        this.setSound(sound, getCurrentSlot());
    }

    /**
     * 在指定槽位设置音效
     * @param sound 配置的音效
     * @param slot 槽位索引
     */
    @Override
    public void setSound(ConfiguredSpellSound sound, int slot) {
        this.getSpell(slot).sound = sound;
        writeItem(stack);
    }

    /**
     * 获取当前槽位的粒子颜色
     * @return 粒子颜色
     */
   @NotNull
    @Override
    public ParticleColor getColor() {
        return this.getSpell().color;
    }

    /**
     * 获取所有法术槽位映射
     * @return 槽位映射
     */
    @Override
    public Map<Integer, Spell> getSpells() {
        return spells;
    }

    /**
     * 将施法者数据写入NBT标签
     * @param tag NBT标签
     * @return 更新后的标签
     */
    public CompoundTag writeTag(CompoundTag tag) {
        tag.putInt("current_slot", getCurrentSlot());
        tag.putString("flavor", getFlavorText());
        CompoundTag spellTag = new CompoundTag();

        for (int i = 0; i < getMaxSlots(); i++) {
            Spell spell = getSpell(i);
            spellTag.put("spell" + i, spell.serialize());
        }
        tag.put("spells", spellTag);
        tag.putInt("spell_count", getSpells().size());
        tag.putBoolean("is_hidden", isSpellHidden());
        tag.putString("hidden_recipe", getHiddenRecipe());
        return tag;
    }

    /**
     * 从NBT标签创建法术施法者
     * @param itemTag 物品NBT标签
     */
    public SpellCaster(CompoundTag itemTag) {
        CompoundTag tag = itemTag.getCompound(getTagID().toString());

        this.slot = tag.getInt("current_slot");
        this.flavorText = tag.getString("flavor");
        this.isHidden = tag.getBoolean("is_hidden");
        this.hiddenText = tag.getString("hidden_recipe");
        CompoundTag spellTag = tag.getCompound("spells");
        for (int i = 0; i < getMaxSlots(); i++) {
            if (spellTag.contains("spell" + i)) {
                Spell spell = Spell.fromTag(spellTag.getCompound("spell" + i));
                spells.put(i, spell);
            }
        }
    }

    /**
     * 将施法者数据写入物品栈
     * @param stack 物品栈
     */
    public void writeItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag casterTag = new CompoundTag(); // 嵌套标签以避免冲突
        writeTag(casterTag);
        tag.put(getTagID().toString(), casterTag);
        stack.setTag(tag);
    }

    /**
     * 将施法者数据写入提供的标签，以施法者ID存储。
     *
     * @param tag 要添加序列化数据的标签
     */
    public void serializeOnTag(CompoundTag tag) {
        CompoundTag thisData = writeTag(new CompoundTag());
        tag.put(getTagID().toString(), thisData);
    }

    /**
     * 获取施法者的TagID
     * @return TagID
     */
    @Override
    public ResourceLocation getTagID() {
        return new ResourceLocation(ArsNouveau.MODID, "caster");
    }
}