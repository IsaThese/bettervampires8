package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;
import com.mrsand.StatBoostChanges.common.handlers.VampireLordWarpEvents;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Vampire Lords overwrite stock {@code checkWarpEvent} with BV path pools + darkness arc.
 * Stock cadence for lords is suppressed in {@link EventHandlerEntityMixin}; the lord interval
 * driver calls {@link VampireLordWarpEvents#checkWarpEvent} directly.
 */
@Mixin(targets = "thaumcraft.common.lib.WarpEvents", remap = false)
public abstract class WarpEventsMixin {

	@Inject(method = "checkWarpEvent", at = @At("HEAD"), cancellable = true, remap = false)
	private static void bvLordOverwriteCheckWarpEvent(EntityPlayer player, CallbackInfo ci) {
		if (player != null && DaywalkerControl.isVampireLord(player)) {
			VampireLordWarpEvents.checkWarpEvent(player);
			ci.cancel();
		}
	}

	@Inject(method = "checkDeathGaze", at = @At("HEAD"), cancellable = true, remap = false)
	private static void bvLordSkipDeathGaze(EntityPlayer player, CallbackInfo ci) {
		if (player != null && DaywalkerControl.isVampireLord(player)) {
			ci.cancel();
		}
	}
}
