package com.syk.ars_noita_addition.api.damage;

public interface INoitaDamageProvider {
    
    default float getNoitaBaseDamage() {
        return 5.0f;
    }

    default boolean isCountedInNoitaDamage() {
        return true;
    }
}