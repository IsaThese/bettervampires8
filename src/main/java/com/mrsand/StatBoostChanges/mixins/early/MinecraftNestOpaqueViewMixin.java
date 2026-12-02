package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mrsand.StatBoostChanges.client.CoffinCamera;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/**
 * Vanilla {@code runGameLoop} forces {@code thirdPersonView = 0} when the player is
 * inside an opaque block. Coffin nest trips that and would wipe nest TP=1 — skip the
 * check while holding nest perspective.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftNestOpaqueViewMixin {

	@Redirect(
			method = "func_71411_J",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/entity/Entity;func_70094_T()Z"
			)
	)
	private boolean bvSkipOpaqueFpWhileNested(Entity entity) {
		if (CoffinCamera.isHoldingNestPerspective()) {
			return false;
		}
		return entity.isEntityInsideOpaqueBlock();
	}
}
