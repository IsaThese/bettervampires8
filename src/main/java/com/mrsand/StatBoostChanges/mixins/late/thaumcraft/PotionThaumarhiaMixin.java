package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Vampire Lords never leak Flux Goo from Thaumarhia; darkness-spread is handled by warp remaps.
 */
@Mixin(targets = "thaumcraft.common.lib.potions.PotionThaumarhia", remap = false)
public abstract class PotionThaumarhiaMixin {

	@Inject(method = "func_76394_a", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvLordSkipFluxGoo(EntityLivingBase entity, int amplifier, CallbackInfo ci) {
		if (entity instanceof EntityPlayer && DaywalkerControl.isVampireLord((EntityPlayer) entity)) {
			ci.cancel();
		}
	}
}
