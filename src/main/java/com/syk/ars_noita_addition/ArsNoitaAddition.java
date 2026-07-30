package com.syk.ars_noita_addition;

import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.syk.ars_noita_addition.api.damage.DamageEnhanceManager;
import com.syk.ars_noita_addition.spell.effect.EffectAddMana;
import com.syk.ars_noita_addition.spell.effect.EffectDamageBoost;
import com.syk.ars_noita_addition.spell.effect.EffectHeavyStrike;
import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ArsNoitaAddition.MODID)
public class ArsNoitaAddition {

    public static final String MODID = "ars_noita_addition";
    public static final Logger LOGGER = LoggerFactory.getLogger(ArsNoitaAddition.class);

    public ArsNoitaAddition() {
        IEventBus modbus = FMLJavaModLoadingContext.get().getModEventBus();

        // 注册配置
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ArsNoitaConfig.SERVER_SPEC, MODID + "-server.toml");

        modbus.addListener(this::commonSetup);
        modbus.addListener(this::clientSetup);

        // 注册魔符
        GlyphRegistry.registerSpell(EffectSpellToPower.INSTANCE);
        GlyphRegistry.registerSpell(EffectAddMana.INSTANCE);
        GlyphRegistry.registerSpell(EffectHeavyStrike.INSTANCE);
        GlyphRegistry.registerSpell(EffectDamageBoost.INSTANCE);

        // 注册伤害增强器（供统一 Mixin 使用）
        DamageEnhanceManager.registerEnhancer(EffectHeavyStrike.INSTANCE);
        DamageEnhanceManager.registerEnhancer(EffectDamageBoost.INSTANCE);

        // 注册事件监听
        MinecraftForge.EVENT_BUS.register(EffectSpellToPower.INSTANCE);

        LOGGER.info("ArsNoitaAddition 加载完成");
    }

    public static ResourceLocation prefix(String path) {
        return new ResourceLocation(MODID, path);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            LOGGER.info("ArsNoitaAddition 通用设置完成");
        });
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        LOGGER.info("ArsNoitaAddition 客户端设置完成");
    }
}