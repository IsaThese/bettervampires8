package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mrsand.StatBoostChanges.common.handlers.ThaumcraftTaintHandler;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.tiles.TileInfusionMatrix;

@Mixin(value = TileInfusionMatrix.class, remap = false)
public abstract class TileInfusionMatrixMixin {

	@Redirect(
			method = "inEvEjectItem",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/World;func_147465_d(IIILnet/minecraft/block/Block;II)Z",
					remap = false
			),
			remap = false
	)
	private boolean bvNoInfusionFluxSpillInTaintedLand(World world, int x, int y, int z, Block block, int meta, int flags) {
		if (block == ConfigBlocks.blockFluxGoo || block == ConfigBlocks.blockFluxGas) {
			TileEntity te = (TileEntity) (Object) this;
			if (ThaumcraftTaintHandler.isInTaintedLand(world, te.xCoord, te.zCoord)) {
				return false;
			}
		}
		return world.setBlock(x, y, z, block, meta, flags);
	}
}
