package com.hollingsworth.arsnouveau.api;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.enchanting_apparatus.IEnchantingRecipe;
import com.hollingsworth.arsnouveau.api.recipe.PotionIngredient;
import com.hollingsworth.arsnouveau.api.scrying.IScryer;
import com.hollingsworth.arsnouveau.api.spell.ISpellValidator;
import com.hollingsworth.arsnouveau.common.mixin.PotionRecipeMixin;
import com.hollingsworth.arsnouveau.common.spell.validation.StandardSpellValidator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 新生魔艺 API 的主类。
 * <p>
 * 使用 {@link ArsNouveauAPI#getInstance()} 获取实例。
 * 对于附属模组作者：所有注册应在你的模组构造函数中进行，且必须在物品注册之前。
 * 如果你需要访问其他模组的数据，请使用 FMLLoadingComplete 事件。
 */
public class ArsNouveauAPI {

    // 这是开发者调试工具，用于魔力条显示。不要将其作为配置选项提交PR。否则会派出Starkiller。
    public static boolean ENABLE_DEBUG_NUMBERS = !FMLEnvironment.production;

    /**
     * 占卜器注册表，键为占卜器ID，值为占卜器实例
     */
    private ConcurrentHashMap<ResourceLocation, IScryer> scryerMap = new ConcurrentHashMap<>();

    /**
     * 附魔装置配方类型集合
     */
    private Set<RecipeType<? extends IEnchantingRecipe>> enchantingRecipeTypes = ConcurrentHashMap.newKeySet();

    /**
     * 法术书编辑时使用的验证器（放宽了必须以形态魔符开头的规则）
     */
    private ISpellValidator craftingSpellValidator;
    /**
     * 实际施法时使用的验证器（强制所有规则）
     */
    private ISpellValidator castingSpellValidator;

    /**
     * 附魔装置配方列表
     */
    private List<IEnchantingRecipe> enchantingApparatusRecipes = new ArrayList<>();

    /**
     * 药水酿造配方列表
     */
    private List<BrewingRecipe> brewingRecipes = new ArrayList<>();

    /**
     * 获取所有附魔装置配方类型
     */
    public Set<RecipeType<? extends IEnchantingRecipe>> getEnchantingRecipeTypes() {
        return enchantingRecipeTypes;
    }

    /**
     * 获取所有附魔装置配方
     * @param world 世界对象
     * @return 附魔配方列表
     */
    public List<IEnchantingRecipe> getEnchantingApparatusRecipes(Level world) {
        List<IEnchantingRecipe> recipes = new ArrayList<>(enchantingApparatusRecipes);
        RecipeManager manager = world.getRecipeManager();
        List<IEnchantingRecipe> recipesByType = new ArrayList<>();
        for (RecipeType<? extends IEnchantingRecipe> type : enchantingRecipeTypes) {
            recipesByType.addAll(manager.getAllRecipesFor(type));
        }
        recipes.addAll(recipesByType);
        return recipes;
    }

    /**
     * 获取所有药水酿造配方
     * @return 酿造配方列表
     */
    public List<BrewingRecipe> getAllPotionRecipes() {
        if (brewingRecipes.isEmpty()) {
            BrewingRecipeRegistry.getRecipes().forEach(ib -> {
                if (ib instanceof BrewingRecipe brewingRecipe)
                    brewingRecipes.add(brewingRecipe);
            });
            for(PotionBrewing.Mix<Potion> mix : PotionRecipeMixin.mixList()){
                brewingRecipes.add(new BrewingRecipe(
                        PotionIngredient.fromPotion(mix.from.get()),
                        mix.ingredient,
                        PotionIngredient.fromPotion(mix.to.get()).getStack()
                ));
            }
        }
        return brewingRecipes;
    }

    /**
     * 获取法术合成验证器。
     * 此验证器放宽了必须以形态魔符开头的规则，允许将法术刻印到施法物品上（施法物品通常有内置的形态魔符）。
     */
    public ISpellValidator getSpellCraftingSpellValidator() {
        if (craftingSpellValidator == null)
            craftingSpellValidator = new StandardSpellValidator(false);
        return craftingSpellValidator;
    }

    /**
     * 获取法术施放验证器。
     * 此验证器强制所有规则，确保法术可以正常施放。
     */
    public ISpellValidator getSpellCastingSpellValidator() {
        if (castingSpellValidator == null) // 延迟初始化，因为需要等待配置加载完成
            castingSpellValidator = new StandardSpellValidator(true);
        return castingSpellValidator;
    }

    /**
     * 根据ID获取占卜器
     * @param id 占卜器的资源位置ID
     * @return 占卜器实例，如果不存在则返回null
     */
    public @Nullable IScryer getScryer(ResourceLocation id) {
        return this.scryerMap.get(id);
    }

    /**
     * 注册占卜器
     * @param scryer 占卜器实例
     * @return 注册是否成功
     */
    public boolean registerScryer(IScryer scryer) {
        this.scryerMap.put(scryer.getRegistryName(), scryer);
        return true;
    }

    /**
     * 资源重新加载时调用，清空缓存的酿造配方
     */
    public void onResourceReload(){
        this.brewingRecipes = new ArrayList<>();
    }

    private ArsNouveauAPI() {
    }

    /**
     * 获取单例实例
     * @return ArsNouveauAPI 实例
     */
    public static ArsNouveauAPI getInstance() {
        return INSTANCE;
    }

    // 内部需要使用，所以提前初始化
    private static final ArsNouveauAPI INSTANCE = new ArsNouveauAPI();

    static {
        // 确保配置目录存在
        FMLPaths.getOrCreateGameRelativePath(FMLPaths.CONFIGDIR.get().resolve(ArsNouveau.MODID));
    }
}
