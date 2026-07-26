package com.hollingsworth.arsnouveau.api.spell;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.common.items.Glyph;
import com.hollingsworth.arsnouveau.common.util.SpellPartConfigUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 所有魔符的抽象基类，实现了魔符的基本功能和配置。
 */
public abstract class AbstractSpellPart implements Comparable<AbstractSpellPart> {

    /**
     * 魔符的唯一注册ID
     */
    private final ResourceLocation registryName;
    /**
     * 魔符名称
     */
    public String name;
    /**
     * 魔符物品实例（缓存）
     */
    public Glyph glyphItem;

    /**
     * 获取类型索引，用于物品栏排序
     * @return 类型索引：形态魔符=1，增强魔符=5，效果魔符=10
     */
    public abstract Integer getTypeIndex();

    /**
     * 获取魔符的注册ID，用于NBT数据和法术管理器
     * @return 资源位置ID
     */
    public ResourceLocation getRegistryName() {
        return this.registryName;
    }

    /**
     * 此魔符所属的法术学派列表。
     * 附属模组可以直接访问和修改此列表。
     */
    public List<SpellSchool> spellSchools = new CopyOnWriteArrayList<>();
    /**
     * 此魔符可以被哪些增强魔符增强。
     * 附属模组可以直接访问和修改此集合。
     */
    public Set<AbstractAugment> compatibleAugments = ConcurrentHashMap.newKeySet();

    /**
     * 与此魔符冲突的魔符组合限制，从配置文件解析。
     */
    public SpellPartConfigUtil.ComboLimits invalidCombinations = new SpellPartConfigUtil.ComboLimits(null);

    public AbstractSpellPart(String registryName, String name) {
        this(new ResourceLocation(ArsNouveau.MODID, registryName), name);
    }

    public AbstractSpellPart(ResourceLocation registryName, String name) {
        this.registryName = registryName;
        this.name = name;
        for (SpellSchool spellSchool : getSchools()) {
            spellSchool.addSpellPart(this);
            spellSchools.add(spellSchool);
        }
        compatibleAugments.addAll(getCompatibleAugments());
    }

    /**
     * 当法术上下文被取消时的回调（空实现，供子类重写）
     */
    public void onContextCanceled(SpellContext context) {
    }

    /**
     * 当法术在解析到此魔符之前被取消时的回调。
     * 通过直接修改上下文可以改变取消状态或重新启用。
     * 如果isCanceled不为false，后续效果将不再解析。
     * 使用currentIndex可以确定法术在哪个位置被取消。
     * @return true表示继续调用下一个魔符的取消回调，false表示停止
     */
    public boolean contextCanceled(SpellContext context){
        this.onContextCanceled(context);
        return true;
    }

    /**
     * 获取默认魔力消耗，用于配置文件生成。
     * 不应直接用于计算，仅作为推荐值的辅助。
     * @return 默认魔力消耗值
     */
    protected abstract int getDefaultManaCost();

    /**
     * 获取应用配置后的实际魔力消耗。
     * @return 实际消耗值
     */
    public int getCastingCost() {
        return COST == null ? getDefaultManaCost() : COST.get();
    }

    public String getName() {
        return this.name;
    }

    /**
     * 获取魔符的配置等级
     * @return 法术等级
     */
    public SpellTier getConfigTier(){
        return GLYPH_TIER == null ? defaultTier() : SpellTier.SPELL_TIER_MAP.get(GLYPH_TIER.get());
    }

    /**
     * 获取默认等级（默认为一级）
     */
    public SpellTier defaultTier() {
        return SpellTier.ONE;
    }

    /**
     * 获取魔符物品实例。由于注册表冻结，此处缓存魔符物品。
     * @return 魔符物品实例
     */
    public Glyph getGlyph() {
        if (glyphItem == null) {
            glyphItem = new Glyph(this);
        }
        return this.glyphItem;
    }

    /**
     * 返回此魔符可以被哪些增强魔符增强的集合。
     * 模组应使用 {@link AbstractSpellPart#compatibleAugments} 获取包含附属模组支持的增强列表。
     * @see AbstractSpellPart#augmentSetOf(AbstractAugment...) 便捷方法创建集合
     */
    protected abstract@NotNull Set<AbstractAugment> getCompatibleAugments();

    /**
     * 便捷方法，用于创建增强集合
     */
    protected Set<AbstractAugment> augmentSetOf(AbstractAugment... augments) {
        return setOf(augments);
    }

    /**
     * 模组添加学派的辅助方法。
     * 模组应使用 {@link AbstractSpellPart#spellSchools} 获取包含附属模组支持的学派列表。
     */
    protected@NotNull Set<SpellSchool> getSchools() {
        return setOf();
    }

    @SafeVarargs
    protected final <T> Set<T> setOf(T... list) {
        return Set.of(list);
    }

    @Override
    public int compareTo(AbstractSpellPart o) {
        return this.getConfigTier().value - o.getConfigTier().value;
    }

    /**
     * 获取法术书中的描述文本（通过本地化键）
     * @return 描述组件
     */
    public Component getBookDescLang() {
        return Component.translatable(getRegistryName().getNamespace() + ".glyph_desc." + getRegistryName().getPath());
    }

    /** 配置规范 */
    public @Nullable ForgeConfigSpec CONFIG;
    /** 魔力消耗配置 */
    public @Nullable ForgeConfigSpec.IntValue COST;
    /** 是否启用配置 */
    public @Nullable ForgeConfigSpec.BooleanValue ENABLED;
    /** 是否为初始魔符配置 */
    public @Nullable ForgeConfigSpec.BooleanValue STARTER_SPELL;
    /** 每法术最大使用次数配置 */
    public @Nullable ForgeConfigSpec.IntValue PER_SPELL_LIMIT;
    /** 魔符等级配置 */
    public @Nullable ForgeConfigSpec.IntValue GLYPH_TIER;


    /**
     * 构建魔符的配置项
     */
    public void buildConfig(ForgeConfigSpec.Builder builder) {
        builder.comment("通用设置").push("general");
        ENABLED = builder.comment("是否启用?").define("enabled", true);
        COST = builder.comment("魔力消耗").defineInRange("cost", getDefaultManaCost(), Integer.MIN_VALUE, Integer.MAX_VALUE);
        STARTER_SPELL = builder.comment("是否为初始魔符?").define("starter", defaultedStarterGlyph());
        PER_SPELL_LIMIT = builder.comment("单个法术中此魔符最大使用次数").defineInRange("per_spell_limit", Integer.MAX_VALUE, 1, Integer.MAX_VALUE);
        GLYPH_TIER = builder.comment("魔符等级").defineInRange("glyph_tier", defaultTier().value, 1, 99);
    }

    public boolean shouldShowInUnlock() {
        return isEnabled();
    }

    public boolean shouldShowInSpellBook() {
        return isEnabled();
    }

    /**
     * 判断魔符是否已启用
     */
    public boolean isEnabled() {
        return ENABLED != null && ENABLED.get();
    }

    /**
     * 返回此魔符可以被指定增强魔符增强的最大次数
     * @param augmentTag 增强魔符的注册ID
     * @return 最大增强次数
     */
    public int getAugmentLimit(ResourceLocation augmentTag) {
        if (augmentLimits == null) {
            return Integer.MAX_VALUE;
        } else {
            return augmentLimits.getAugmentLimit(augmentTag);
        }
    }

    /** 增强次数限制（仅适用于形态魔符和效果魔符，不适用于增强魔符） */
    public SpellPartConfigUtil.AugmentLimits augmentLimits;

    /** 增强消耗覆盖（仅适用于形态魔符和效果魔符，不适用于增强魔符） */
    public SpellPartConfigUtil.AugmentCosts augmentCosts;

    /**
     * 注册增强次数限制的配置项
     */
    protected void buildAugmentLimitsConfig(ForgeConfigSpec.Builder builder, Map<ResourceLocation, Integer> defaults) {
        this.augmentLimits = SpellPartConfigUtil.buildAugmentLimitsConfig(builder, defaults);
    }

    /**
     * 注册增强消耗覆盖的配置项
     */
    protected void buildAugmentCostOverrideConfig(ForgeConfigSpec.Builder builder, Map<ResourceLocation, Integer> defaults) {
        this.augmentCosts = SpellPartConfigUtil.buildAugmentCosts(builder, defaults);
    }

    /**
     * 注册组合限制的配置项
     */
    protected void buildInvalidCombosConfig(ForgeConfigSpec.Builder builder, Set<ResourceLocation> defaults) {
        this.invalidCombinations = SpellPartConfigUtil.buildInvalidCombosConfig(builder, defaults);
    }

    /**
     * 重写此方法以提供增强次数限制的默认配置
     */
    protected Map<ResourceLocation, Integer> getDefaultAugmentLimits(Map<ResourceLocation, Integer> defaults) {
        addDefaultAugmentLimits(defaults);
        return defaults;
    }

    /**
     * 向映射中添加默认增强次数限制，用于生成配置文件
     */
    protected void addDefaultAugmentLimits(Map<ResourceLocation, Integer> defaults) {}

    /**
     * 添加增强消耗覆盖的默认值
     */
    protected void addAugmentCostOverrides(Map<ResourceLocation, Integer> defaults) {}

    /**
     * 获取默认的无效组合
     */
    protected Set<ResourceLocation> getDefaultInvalidCombos(Set<ResourceLocation> defaults) {
        addDefaultInvalidCombos(defaults);
        return defaults;
    }

    /**
     * 添加默认的无效组合
     */
    protected void addDefaultInvalidCombos(Set<ResourceLocation> defaults) {
    }

    /**
     * 初始魔符配置的默认值
     */
    public boolean defaultedStarterGlyph() {
        return false;
    }

    /**
     * 仅用于数据生成的语言文件
     * @return 描述文本
     */
    public String getBookDescription() {
        return "";
    }

    /**
     * 获取本地化键（如 ars_nouveau.glyph_name.xxx）
     * @return 本地化键
     */
    public String getLocalizationKey() {
        return registryName.getNamespace() + ".glyph_name." + registryName.getPath();
    }

    /**
     * 获取本地化后的显示名称
     * @return 本地化名称
     */
    public String getLocaleName() {
        return Component.translatable(getLocalizationKey()).getString();
    }
}
