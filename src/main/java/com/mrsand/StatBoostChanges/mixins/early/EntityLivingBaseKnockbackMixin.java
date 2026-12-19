package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.util.LordKnockback;
import com.mrsand.StatBoostChanges.util.PhysicsUtil;

import cpw.mods.fml.common.Loader;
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

	private double bvSavedHoverMotionX;
	private double bvSavedHoverMotionZ;
	private boolean bvRestoreHoverMotion;

	/**
	 * Vanilla air strafe uses {@code jumpMovementFactor} (~0.02). While humanoid
	 * transvection is hovering, replace that speed with the config hover speed.
	 * {@code moveFlying} (srg {@code func_70060_a}).
	 */
	@ModifyVariable(method = "func_70060_a", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private float bvHumanoidTransvectionHoverSpeed(float speed) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (!(self instanceof EntityPlayer)) return speed;
		if (!Loader.isModLoaded("legends")) return speed;
		EntityPlayer player = (EntityPlayer) self;
		if (!PhysicsUtil.isHumanoidTransvectionHover(player)) return speed;
		return StatBoostConfig.humanoidTransvectionHoverSpeed;
	}

	/**
	 * Remember horizontal motion before vanilla clears values below 0.005.
	 * {@code onLivingUpdate} (srg {@code func_70636_d}).
	 */
	@Inject(method = "func_70636_d", at = @At("HEAD"))
	private void bvSaveHumanoidHoverMotion(CallbackInfo ci) {
		bvRestoreHoverMotion = false;
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (!(self instanceof EntityPlayer) || !Loader.isModLoaded("legends")) return;
		EntityPlayer player = (EntityPlayer) self;
		if (!PhysicsUtil.isHumanoidTransvectionHover(player)) return;
		bvSavedHoverMotionX = player.motionX;
		bvSavedHoverMotionZ = player.motionZ;
		bvRestoreHoverMotion = true;
	}

	/**
	 * Put back horizontal motion the 0.005 clear wiped, then cap it.
	 * Vertical motion still uses the vanilla clear.
	 */
	@Inject(method = "func_70636_d", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/EntityLivingBase;func_70612_e(FF)V"))
	private void bvRestoreHumanoidHoverMotion(CallbackInfo ci) {
		if (!bvRestoreHoverMotion) return;
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (player.motionX == 0.0D && bvSavedHoverMotionX != 0.0D
				&& Math.abs(bvSavedHoverMotionX) < 0.005D) {
			player.motionX = bvSavedHoverMotionX;
		}
		if (player.motionZ == 0.0D && bvSavedHoverMotionZ != 0.0D
				&& Math.abs(bvSavedHoverMotionZ) < 0.005D) {
			player.motionZ = bvSavedHoverMotionZ;
		}
		PhysicsUtil.clampHumanoidTransvectionSpeed(player);
	}

	/**
	 * Cap hover speed after strafe is added and before the player actually moves.
	 * {@code moveEntity} (srg {@code func_70091_d}).
	 */
	@Inject(method = "func_70612_e", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;func_70091_d(DDD)V"))
	private void bvClampHumanoidHoverBeforeMove(float strafe, float forward, CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (!(self instanceof EntityPlayer) || !Loader.isModLoaded("legends")) return;
		PhysicsUtil.clampHumanoidTransvectionSpeed((EntityPlayer) self);
		// Gravity already applied; keep the upcoming move above the floor clearance.
		PhysicsUtil.tickTransvectionGroundClearanceBeforeMove((EntityPlayer) self);
	}
}
