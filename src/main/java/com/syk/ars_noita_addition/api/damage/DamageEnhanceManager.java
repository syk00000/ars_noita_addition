package com.syk.ars_noita_addition.api.damage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DamageEnhanceManager {
    
    private static final List<IDamageEnhancer> ENHANCERS = new ArrayList<>();
    
    public static void registerEnhancer(IDamageEnhancer enhancer) {
        if (!ENHANCERS.contains(enhancer)) {
            ENHANCERS.add(enhancer);
            ENHANCERS.sort(Comparator.comparingInt(IDamageEnhancer::getPriority).reversed());
        }
    }
    
    public static float calculateTotalBonus(EnhanceContext context) {
        float totalBonus = 0;
        for (IDamageEnhancer enhancer : ENHANCERS) {
            totalBonus += enhancer.calculateDamageBonus(context);
        }
        return totalBonus;
    }
}