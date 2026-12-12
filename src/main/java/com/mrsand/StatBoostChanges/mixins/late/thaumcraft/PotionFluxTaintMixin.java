package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.GeneralUtil;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import thaumcraft.api.potions.PotionFluxTaint;

@Mixin(value = PotionFluxTaint.class, remap = false)
public abstract class PotionFluxTaintMixin {

	@Inject(method = "func_76394_a", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipFluxTaintEffectForVampire(EntityLivingBase target, int amplifier, CallbackInfo ci) {
		if (target instanceof EntityPlayer && GeneralUtil.isVampire((EntityPlayer) target)) {
			ci.cancel();
		}
	}
}
