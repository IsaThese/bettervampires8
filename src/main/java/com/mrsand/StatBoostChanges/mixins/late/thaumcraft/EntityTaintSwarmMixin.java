package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.teamlapen.vampirism.util.DifficultyCalculator;
import net.minecraft.entity.Entity;

/**
 * Thaumcraft's EntityTaintSwarm overrides findPlayerToAttack (func_70782_k) and targets players
 * within 12 blocks directly. While a max-level Vampire Lord is within 32 blocks, return null so
 * swarms do not chase the lord or other entities and instead wander peacefully.
 */
@Mixin(targets = "thaumcraft.common.entities.monster.EntityTaintSwarm", remap = false)
public abstract class EntityTaintSwarmMixin {

	private static final int LORD_FREEZE_RADIUS = 32;

	@Inject(method = "func_70782_k", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvLordFreezeSwarmTarget(CallbackInfoReturnable<Entity> cir) {
		Entity self = (Entity) (Object) this;
		if (self.worldObj == null || self.worldObj.isRemote) {
			return;
		}
		if (DifficultyCalculator.hasMaxLevelVampireLordNearby(self.worldObj, self.posX, self.posZ, LORD_FREEZE_RADIUS)) {
			cir.setReturnValue(null);
		}
	}
}
