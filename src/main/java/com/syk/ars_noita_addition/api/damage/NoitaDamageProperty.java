package com.syk.ars_noita_addition.api.damage;

import net.minecraft.nbt.CompoundTag;

public class NoitaDamageProperty {
    
    private float damage;
    private String damageType;
    private CompoundTag extraData;
    
    public NoitaDamageProperty() {
        this.damage = 0;
        this.damageType = "physical";
        this.extraData = new CompoundTag();
    }
    
    public NoitaDamageProperty(float damage, String damageType) {
        this.damage = damage;
        this.damageType = damageType;
        this.extraData = new CompoundTag();
    }
    
    public float getDamage() {
        return damage;
    }
    
    public void setDamage(float damage) {
        this.damage = damage;
    }
    
    public String getDamageType() {
        return damageType;
    }
    
    public void setDamageType(String damageType) {
        this.damageType = damageType;
    }
    
    public CompoundTag getExtraData() {
        return extraData;
    }
    
    public void setExtraData(CompoundTag extraData) {
        this.extraData = extraData;
    }
    
    public void addExtra(String key, int value) {
        extraData.putInt(key, value);
    }
    
    public void addExtra(String key, float value) {
        extraData.putFloat(key, value);
    }
    
    public void addExtra(String key, String value) {
        extraData.putString(key, value);
    }
    
    public void addExtra(String key, boolean value) {
        extraData.putBoolean(key, value);
    }
    
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("damage", damage);
        tag.putString("damage_type", damageType);
        tag.put("extra_data", extraData);
        return tag;
    }
    
    public static NoitaDamageProperty deserializeNBT(CompoundTag tag) {
        NoitaDamageProperty prop = new NoitaDamageProperty();
        prop.setDamage(tag.getFloat("damage"));
        prop.setDamageType(tag.getString("damage_type"));
        prop.setExtraData(tag.getCompound("extra_data"));
        return prop;
    }
    
    public NoitaDamageProperty combine(NoitaDamageProperty other) {
        if (other == null) return this;
        this.damage += other.damage;
        return this;
    }
}