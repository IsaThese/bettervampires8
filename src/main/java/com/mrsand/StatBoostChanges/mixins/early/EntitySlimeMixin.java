package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/**
 * Vanilla slimes damage via onCollideWithPlayer and face players in updateEntityActionState.
 * Vampire Lords are never chased or collide-damaged.
 */
@Mixin(EntitySlime.class)
public abstract class EntitySlimeMixin {

	@Inject(method = "onCollideWithPlayer", at = @At("HEAD"), cancellable = true)
	private void bvSlimeSkipVampireLord(EntityPlayer player, CallbackInfo ci) {
		if (DaywalkerControl.isVampireLord(player)) {
			ci.cancel();
		}
	}

	@Redirect(
			method = "updateEntityActionState",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/World;getClosestVulnerablePlayerToEntity(Lnet/minecraft/entity/Entity;D)Lnet/minecraft/entity/player/EntityPlayer;"
			)
	)
	private EntityPlayer bvIgnoreVampireLordChase(World world, Entity slime, double distance) {
		EntityPlayer player = world.getClosestVulnerablePlayerToEntity(slime, distance);
		if (player != null && DaywalkerControl.isVampireLord(player)) {
			return null;
		}
		return player;
	}
}
