package com.syk.ars_noita_addition.api.damage;

public interface IDamageEnhancer {
    
    float calculateDamageBonus(EnhanceContext context);
    
    default int getPriority() {
        return 0;
    }
}