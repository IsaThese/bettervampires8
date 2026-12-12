package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.teamlapen.vampirism.util.DifficultyCalculator;
import net.minecraft.entity.Entity;

/**
 * Thaumcraft's EntityTaintSpider overrides findPlayerToAttack (func_70782_k) and returns the
 * nearest player within 12 blocks with no hostility checks, so the early EntitySpiderMixin never
 * reaches it. While a max-level Vampire Lord is within 32 blocks, the taint spider gets no target.
 */
@Mixin(targets = "thaumcraft.common.entities.monster.EntityTaintSpider", remap = false)
public abstract class EntityTaintSpiderMixin {

	private static final int LORD_FREEZE_RADIUS = 32;

	@Inject(method = "func_70782_k", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvLordFreezeTarget(CallbackInfoReturnable<Entity> cir) {
		Entity self = (Entity) (Object) this;
		if (self.worldObj == null || self.worldObj.isRemote) {
			return;
		}
		if (DifficultyCalculator.hasMaxLevelVampireLordNearby(self.worldObj, self.posX, self.posZ, LORD_FREEZE_RADIUS)) {
			cir.setReturnValue(null);
		}
	}
}
