package com.mrsand.StatBoostChanges.mixins.late.millenaire;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/**
 * Soft fallback when Millenaire villager entity texture is null (NEI dummy / uninitialized).
 */
@Mixin(targets = "org.millenaire.client.RenderMillVillager")
public abstract class RenderMillVillagerTextureMixin {

	/** getEntityTexture — srg {@code func_110775_a} */
	@Inject(method = "func_110775_a", at = @At("RETURN"), cancellable = true, remap = false)
	private void bvNullVillagerTextureFallback(EntityLiving entity, CallbackInfoReturnable<ResourceLocation> cir) {
		if (cir.getReturnValue() == null) {
			cir.setReturnValue(new ResourceLocation("minecraft", "textures/entity/steve.png"));
		}
	}
}
