package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.common.handlers.ThaumcraftTaintHandler;

import net.minecraft.tileentity.TileEntity;
import thaumcraft.common.tiles.TileCrucible;

@Mixin(value = TileCrucible.class, remap = false)
public abstract class TileCrucibleMixin {

	@Inject(method = "spill", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvNoCrucibleSpillInTaintedLand(CallbackInfo ci) {
		TileEntity te = (TileEntity) (Object) this;
		if (ThaumcraftTaintHandler.isInTaintedLand(te.getWorldObj(), te.xCoord, te.zCoord)) {
			ci.cancel();
		}
	}
}
