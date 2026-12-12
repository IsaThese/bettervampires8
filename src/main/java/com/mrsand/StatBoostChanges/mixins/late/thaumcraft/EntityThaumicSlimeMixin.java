package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import thaumcraft.common.entities.monster.EntityThaumicSlime;

/**
 * Thaumic slimes chase via getClosestVulnerablePlayer and damage on collide.
 * Vampire Lords are never chased or collide-damaged.
 */
@Mixin(value = EntityThaumicSlime.class, remap = false)
public abstract class EntityThaumicSlimeMixin {

	@Inject(method = "func_70100_b_", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvThaumicSlimeSkipVampireLord(EntityPlayer player, CallbackInfo ci) {
		if (DaywalkerControl.isVampireLord(player)) {
			ci.cancel();
		}
	}

	@Redirect(
			method = "func_70626_be",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/World;func_72856_b(Lnet/minecraft/entity/Entity;D)Lnet/minecraft/entity/player/EntityPlayer;",
					remap = false
			),
			remap = false
	)
	private EntityPlayer bvIgnoreVampireLordChase(World world, Entity slime, double distance) {
		EntityPlayer player = world.getClosestVulnerablePlayerToEntity(slime, distance);
		if (player != null && DaywalkerControl.isVampireLord(player)) {
			return null;
		}
		return player;
	}
}
