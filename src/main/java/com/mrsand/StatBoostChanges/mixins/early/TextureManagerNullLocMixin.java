package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

/**
 * Guard: vanilla TextureManager NPEs when ResourceLocation is null
 * (seen via NEI SpawnerRenderer → RenderMillVillager with uninitialized texture).
 */
@Mixin(TextureManager.class)
public abstract class TextureManagerNullLocMixin {

	/** bindTexture — srg {@code func_110577_a} */
	@Inject(method = "func_110577_a", at = @At("HEAD"), cancellable = true)
	private void bvGuardBindTexture(ResourceLocation location, CallbackInfo ci) {
		if (location == null) {
			ci.cancel();
		}
	}

	/** loadTexture — srg {@code func_110579_a}; returns boolean → CallbackInfoReturnable */
	@Inject(method = "func_110579_a", at = @At("HEAD"), cancellable = true)
	private void bvGuardLoadTexture(ResourceLocation location, ITextureObject texture,
			CallbackInfoReturnable<Boolean> cir) {
		if (location == null) {
			cir.setReturnValue(Boolean.FALSE);
		}
	}
}
