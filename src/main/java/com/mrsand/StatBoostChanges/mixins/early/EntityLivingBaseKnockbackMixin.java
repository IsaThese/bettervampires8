package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.LordKnockback;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Vampire Lords ignore vanilla {@link EntityLivingBase#knockBack}.
 */
@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseKnockbackMixin {

	/** {@code knockBack} (srg {@code func_70653_a}). */
	@Inject(method = "func_70653_a", at = @At("HEAD"), cancellable = true)
	private void bvLordCancelKnockback(Entity attacker, float strength, double xRatio, double zRatio, CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (self instanceof EntityPlayer && LordKnockback.isLordImmune((EntityPlayer) self)) {
			ci.cancel();
		}
	}
}
