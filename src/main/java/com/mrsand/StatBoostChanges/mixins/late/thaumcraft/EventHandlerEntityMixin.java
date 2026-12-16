package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;
import com.mrsand.StatBoostChanges.common.handlers.VampireLordWarpEvents;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import thaumcraft.common.lib.WarpEvents;
import thaumcraft.common.lib.events.EventHandlerEntity;

/**
 * Stock fires {@code WarpEvents.checkWarpEvent} every 2000 ticks.
 * Lords use {@code vampireLordWarpCheckIntervalTicks} instead; stock 2000 invoke is skipped.
 */
@Mixin(value = EventHandlerEntity.class, remap = false)
public abstract class EventHandlerEntityMixin {

	/** Skip stock 2000-tick call for Vampire Lords (lord interval inject handles them). */
	@Redirect(
			method = "livingTick(Lnet/minecraftforge/event/entity/living/LivingEvent$LivingUpdateEvent;)V",
			at = @At(
					value = "INVOKE",
					target = "Lthaumcraft/common/lib/WarpEvents;checkWarpEvent(Lnet/minecraft/entity/player/EntityPlayer;)V",
					remap = false),
			remap = false)
	private void bvSkipStockWarpForLords(EntityPlayer player) {
		if (player != null && DaywalkerControl.isVampireLord(player)) {
			return;
		}
		WarpEvents.checkWarpEvent(player);
	}

	@Inject(
			method = "livingTick(Lnet/minecraftforge/event/entity/living/LivingEvent$LivingUpdateEvent;)V",
			at = @At("RETURN"),
			remap = false)
	private void bvLordWarpInterval(LivingUpdateEvent event, CallbackInfo ci) {
		if (event == null || event.entityLiving == null) return;
		if (!(event.entityLiving instanceof EntityPlayer)) return;
		VampireLordWarpEvents.tickLordWarpFromTcDriver((EntityPlayer) event.entityLiving);
	}
}
