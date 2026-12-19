package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mrsand.StatBoostChanges.util.CoffinSleepUtil;
import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.tihyo.legends.management.PlayerHelper;
import com.tihyo.legends.management.properties.LegendsProperties;

import cpw.mods.fml.common.Loader;
import net.minecraft.entity.player.EntityPlayer;

@Mixin(EntityPlayer.class)
public abstract class EntityPlayerMixin {

	/**
	 * While nested in a Legends coffin, cancel vanilla wake eject (Space/damage/daytime).
	 * Exit is owned by {@link CoffinSleepUtil#exitCoffin}.
	 */
	@Inject(method = "func_70999_a", at = @At("HEAD"), cancellable = true)
	private void bvCancelWakeWhileInCoffin(boolean immediately, boolean updateWorld, boolean setSpawn, CallbackInfo ci) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (!Loader.isModLoaded("legends")) return;
		if (CoffinSleepUtil.isExitAllowed()) return;
		try {
			if (PlayerHelper.isInCoffin(player)) {
				ci.cancel();
			}
		} catch (Throwable ignored) {
		}
	}

	/**
	 * Vanilla bed pin: {@code isMovementBlocked} clears moveForward/strafe/jump inside
	 * {@code moveEntityWithHeading} before walk applies. Nest must use this (not post-hoc
	 * motion zero alone). Unlike Legends {@code cantMove}, this does not lock look.
	 */
	@Inject(method = "func_70610_aX", at = @At("RETURN"), cancellable = true)
	private void bvNestBlocksMovement(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() != null && cir.getReturnValue().booleanValue()) return;
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (!Loader.isModLoaded("legends")) return;
		try {
			if (PlayerHelper.isInCoffin(player)) {
				cir.setReturnValue(Boolean.TRUE);
			}
		} catch (Throwable ignored) {
		}
	}

	/**
	 * Grounded transvection stays on, but Space must not jump.
	 * {@code jump} (srg {@code func_70664_aZ}). Double-tap still reads the key.
	 */
	@Inject(method = "func_70664_aZ", at = @At("HEAD"), cancellable = true)
	private void bvBlockGroundedTransvectionJump(CallbackInfo ci) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		boolean tvOn = false;
		try {
			Object tv = LegendsProperties.TRANSVECTION.get(player);
			tvOn = tv instanceof Boolean && ((Boolean) tv).booleanValue();
		} catch (Throwable ignored) {
		}
		boolean suppressTap = com.mrsand.StatBoostChanges.util.TransvectionJumpGate.shouldSuppressJump();
		if (suppressTap) {
			ci.cancel();
			return;
		}
		if (!player.onGround || !Loader.isModLoaded("legends")) return;
		if (tvOn) {
			ci.cancel();
		}
	}

	@Inject(method = "func_71043_e", at = @At("HEAD"), cancellable = true)
	private void overrideCanEatForVampires(boolean alwaysEdible, CallbackInfoReturnable<Boolean> cir) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (!player.capabilities.disableDamage && GeneralUtil.isVampire(player)) {
			cir.setReturnValue(true);
		}
	}
}
