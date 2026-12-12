package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.common.handlers.ThaumcraftTaintHandler;

import de.teamlapen.vampirism.util.DifficultyCalculator;
import net.minecraft.entity.Entity;
import thaumcraft.common.entities.monster.EntityTaintSpore;

/**
 * Existing spores must not hatch into Tainted Crawlers while a max-level Vampire Lord is nearby.
 */
@Mixin(value = EntityTaintSpore.class, remap = false)
public abstract class EntityTaintSporeMixin {

	@Inject(method = "spiderBurst", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipCrawlerBurstNearLord(CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (self.worldObj == null || self.worldObj.isRemote) return;
		if (DifficultyCalculator.hasMaxLevelVampireLordNearby(
				self.worldObj, self.posX, self.posZ, ThaumcraftTaintHandler.TAINT_PACIFY_RADIUS)) {
			ci.cancel();
		}
	}
}
