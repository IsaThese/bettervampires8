package com.mrsand.StatBoostChanges.mixins.late.legends;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.LordKnockback;
import com.tihyo.legends.management.DamageHelper;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Vampire Lords ignore Legends {@link DamageHelper#knockback} (wing gust, Combat, etc.).
 */
@Mixin(value = DamageHelper.class, remap = false)
public abstract class DamageHelperKnockbackMixin {

	@Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
	private static void bvLordCancelDamageHelperKnockback(Entity source, EntityLivingBase target, double strength,
			CallbackInfo ci) {
		if (target instanceof EntityPlayer && LordKnockback.isLordImmune((EntityPlayer) target)) {
			ci.cancel();
		}
	}
}
