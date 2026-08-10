package com.syk.ars_noita_addition.api.damage;

import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;

/**
 * Noita 伤害注册表 - 为无法修改源码的第三方魔符提供注册支持
 * 优先级：接口实现 > 注册表 > 默认值
 */
public class NoitaDamageRegistry {
    
    private static final java.util.Map<String, Float> CUSTOM_BASE_DAMAGE = new java.util.HashMap<>();
    private static final java.util.Map<String, Boolean> CUSTOM_COUNTED = new java.util.HashMap<>();
    
    public static void registerBaseDamage(AbstractSpellPart spellPart, float baseDamage) {
        if (spellPart != null && spellPart.getRegistryName() != null) {
            CUSTOM_BASE_DAMAGE.put(spellPart.getRegistryName().toString(), baseDamage);
        }
    }
    
    public static void setCounted(AbstractSpellPart spellPart, boolean counted) {
        if (spellPart != null && spellPart.getRegistryName() != null) {
            CUSTOM_COUNTED.put(spellPart.getRegistryName().toString(), counted);
        }
    }
    
    public static float getBaseDamage(AbstractSpellPart spellPart) {
        if (spellPart == null || spellPart.getRegistryName() == null) {
            return 5.0f;
        }
        
        String key = spellPart.getRegistryName().toString();
        
        // 1. 注册表优先（覆盖第三方魔符）
        if (CUSTOM_BASE_DAMAGE.containsKey(key)) {
            return CUSTOM_BASE_DAMAGE.get(key);
        }
        
        // 2. 接口实现（魔符自身提供）
        if (spellPart instanceof INoitaDamageProvider provider) {
            return provider.getNoitaBaseDamage();
        }
        
        // 3. 默认值
        return 5.0f;
    }
    
    public static boolean isCounted(AbstractSpellPart spellPart) {
        if (spellPart == null || spellPart.getRegistryName() == null) {
            return true;
        }
        
        String key = spellPart.getRegistryName().toString();
        
        if (CUSTOM_COUNTED.containsKey(key)) {
            return CUSTOM_COUNTED.get(key);
        }
        
        if (spellPart instanceof INoitaDamageProvider provider) {
            return provider.isCountedInNoitaDamage();
        }
        
        return true;
    }
}