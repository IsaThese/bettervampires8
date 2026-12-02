package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.GeneralUtil;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Vampire heal paths clear lingering hurt-camera fields so rapid regen does not
 * thrash the screen while {@code hurtTime} decays from recent combat.
 */
@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseHealHurtCamMixin {

	/** {@code heal} (srg {@code func_70691_i}). */
	@Inject(method = "func_70691_i", at = @At("RETURN"))
	private void bvVampireClearHurtCamOnHeal(float amount, CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (!(self instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) self;
		boolean vamp = false;
		try {
			vamp = GeneralUtil.isVampire(player);
		} catch (Throwable ignored) {
		}
		if (!vamp) return;
		self.hurtTime = 0;
		self.maxHurtTime = 0;
		self.attackedAtYaw = 0.0F;
	}
}
