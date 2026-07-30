package com.syk.ars_noita_addition.api.damage;

import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class EnhanceContext {
    public final HitResult hitResult;
    public final Level level;
    public final LivingEntity shooter;
    public final SpellStats spellStats;
    public final SpellContext spellContext;
    public final SpellResolver resolver;
    public final int damageGlyphCount;
    public final float baseDamage;
    
    public EnhanceContext(HitResult hitResult, Level level, LivingEntity shooter,
                          SpellStats spellStats, SpellContext spellContext,
                          SpellResolver resolver, int damageGlyphCount, float baseDamage) {
        this.hitResult = hitResult;
        this.level = level;
        this.shooter = shooter;
        this.spellStats = spellStats;
        this.spellContext = spellContext;
        this.resolver = resolver;
        this.damageGlyphCount = damageGlyphCount;
        this.baseDamage = baseDamage;
    }
}