package com.mrsand.StatBoostChanges.mixins.late.millenaire;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mrsand.StatBoostChanges.util.AgentDebugLog;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/**
 * Logs when Millenaire villager entity texture is null (NEI dummy / uninitialized).
 */
@Mixin(targets = "org.millenaire.client.RenderMillVillager")
public abstract class RenderMillVillagerTextureMixin {

	private static final int MAX_LOGS = 30;
	private static int nullTextureLogs;
	private static int nullTextureHits;

	/** getEntityTexture — srg {@code func_110775_a} */
	@Inject(method = "func_110775_a", at = @At("RETURN"), cancellable = true, remap = false)
	private void bvLogNullVillagerTexture(EntityLiving entity, CallbackInfoReturnable<ResourceLocation> cir) {
		ResourceLocation tex = cir.getReturnValue();
		if (tex != null) {
			return;
		}
		nullTextureHits++;
		// #region agent log
		if (nullTextureLogs < MAX_LOGS) {
			nullTextureLogs++;
			String ent = entity == null ? "null" : entity.getClass().getName();
			boolean hasWorld = entity != null && entity.worldObj != null;
			AgentDebugLog.log("H1", "RenderMillVillagerTextureMixin", "null_villager_texture",
					"{\"hits\":" + nullTextureHits + ",\"entity\":\"" + ent.replace("\"", "'")
							+ "\",\"hasWorld\":" + hasWorld + "}");
		}
		// #endregion
		// Soft fallback so bindTexture never sees null from this path.
		cir.setReturnValue(new ResourceLocation("minecraft", "textures/entity/steve.png"));
	}
}
