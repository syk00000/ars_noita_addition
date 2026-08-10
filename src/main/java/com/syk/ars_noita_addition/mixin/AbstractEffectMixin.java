// package com.syk.ars_noita_addition.mixin;

// import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
// import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
// import com.hollingsworth.arsnouveau.api.spell.SpellContext;
// import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
// import com.hollingsworth.arsnouveau.api.spell.SpellStats;
// import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
// import com.syk.ars_noita_addition.spell.effect.EffectSpellToPower;
// import net.minecraft.world.entity.LivingEntity;
// import net.minecraft.world.level.Level;
// import net.minecraft.world.phys.HitResult;
// import org.spongepowered.asm.mixin.Mixin;
// import org.spongepowered.asm.mixin.injection.At;
// import org.spongepowered.asm.mixin.injection.Inject;
// import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// @Mixin(AbstractEffect.class)
// public class AbstractEffectMixin {

//     @Inject(
//         method = "onResolve",
//         at = @At("HEAD"),
//         remap = false,
//         cancellable = true
//     )
//     private void onResolve(HitResult hitResult, Level level, LivingEntity shooter,
//                            SpellStats spellStats, SpellContext spellContext,
//                            SpellResolver resolver, CallbackInfo ci) {
//         // 检查施法者是否是弹射物 - 使用 getClass() 检查
//         if (shooter == null) return;
//         if (!(shooter instanceof EntityProjectileSpell)) return;
        
//         EntityProjectileSpell projectile = (EntityProjectileSpell) shooter;

//         // 检查是否是法转力弹射物
//         if (!projectile.getPersistentData().getBoolean(EffectSpellToPower.KEY_ACTIVE)) {
//             return;
//         }

//         // 检查当前效果是否是伤害效果（且不是法转力自己）
//         Object self = this;
//         if (self instanceof IDamageEffect && !(self instanceof EffectSpellToPower)) {
//             ci.cancel();
//         }
//     }
// }