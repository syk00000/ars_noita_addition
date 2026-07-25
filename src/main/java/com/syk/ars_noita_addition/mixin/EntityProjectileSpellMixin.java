package com.syk.ars_noita_addition.mixin;

import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityProjectileSpell.class)
public class EntityProjectileSpellMixin {
    
    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void onHit(HitResult result, CallbackInfo ci) {
        EntityProjectileSpell self = (EntityProjectileSpell) (Object) this;
        
        if (self.level().isClientSide()) {
            return;
        }
        
        boolean handled = EffectSpellToPower.handleProjectileHit(self, result);
        
        if (handled) {
            ci.cancel();
            self.remove(Entity.RemovalReason.DISCARDED);
        }
    }
}