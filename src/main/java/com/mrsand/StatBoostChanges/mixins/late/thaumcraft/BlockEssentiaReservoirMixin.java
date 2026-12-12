package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mrsand.StatBoostChanges.common.handlers.ThaumcraftTaintHandler;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import thaumcraft.common.blocks.BlockEssentiaReservoir;
import thaumcraft.common.config.ConfigBlocks;

@Mixin(value = BlockEssentiaReservoir.class, remap = false)
public abstract class BlockEssentiaReservoirMixin {

	@Redirect(
			method = "func_149749_a",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/World;func_147465_d(IIILnet/minecraft/block/Block;II)Z",
					remap = false
			),
			remap = false
	)
	private boolean bvNoReservoirFluxSpillInTaintedLand(World world, int x, int y, int z, Block block, int meta, int flags) {
		if ((block == ConfigBlocks.blockFluxGoo || block == ConfigBlocks.blockFluxGas)
				&& ThaumcraftTaintHandler.isInTaintedLand(world, x, z)) {
			return false;
		}
		return world.setBlock(x, y, z, block, meta, flags);
	}
}
