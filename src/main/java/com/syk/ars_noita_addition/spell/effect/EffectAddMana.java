package com.syk.ars_noita_addition.spell.effect;

import com.hollingsworth.arsnouveau.api.mana.IManaCap;
import com.hollingsworth.arsnouveau.api.spell.*;
import com.syk.ars_noita_addition.ArsNoitaAddition;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class EffectAddMana extends AbstractEffect {

    public static final EffectAddMana INSTANCE = new EffectAddMana();

    public static final Capability<IManaCap> MANA_CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private static final double RESTORE_AMOUNT = 30.0;

    private EffectAddMana() {
        super(ArsNoitaAddition.prefix("effect_add_mana"), "Add Mana");
    }

    @Override
    public int getDefaultManaCost() {
        return 0;
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.TWO;
    }

    @NotNull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return Set.of();
    }

    @Override
    public void onResolve(HitResult rayTraceResult, Level world, @NotNull LivingEntity shooter,
                          SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        if (shooter == null) return;

        shooter.getCapability(MANA_CAPABILITY).ifPresent(mana -> {
            double current = mana.getCurrentMana();
            double max = mana.getMaxMana();
            double newMana = Math.min(current + RESTORE_AMOUNT, max);
            mana.setMana(newMana);
        });
    }
}