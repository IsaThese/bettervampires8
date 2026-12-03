package com.mrsand.StatBoostChanges.mixins.early;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.client.CoffinCamera;

import net.minecraft.client.renderer.EntityRenderer;

/**
 * Nest camera drop. Applied at the end of {@code orientCamera}, in the same
 * pass as vanilla's {@code glTranslate(0, -(yOffset - 1.62), 0)}. Positive
 * config lowers the eye. The player and the lying mesh are not moved.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererNestCameraMixin {

	@Inject(method = "func_78467_g", at = @At("RETURN"))
	private void bvLowerNestCamera(float partialTicks, CallbackInfo ci) {
		if (!CoffinCamera.isHoldingNestPerspective()) return;
		float cfg = StatBoostConfig.coffinNestCameraLower;
		if (cfg == 0.0F) return;
		// Same direction as vanilla's -(yOffset - 1.62) translate: positive lowers the eye.
		GL11.glTranslatef(0.0F, -cfg, 0.0F);
	}
}
