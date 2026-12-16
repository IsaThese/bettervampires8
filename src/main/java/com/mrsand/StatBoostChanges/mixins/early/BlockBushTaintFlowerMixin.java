package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.TaintSurfaceHelper;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.world.World;

/**
 * When a flower would break/drop because support became tainted soil, replace with taint grass instead (no drop).
 * Soft-depends on Thaumcraft via reflection so this early mixin is safe without TC.
 */
@Mixin(BlockBush.class)
public abstract class BlockBushTaintFlowerMixin {

	private static Block tcTaintSoil;
	private static Block tcTaintFibres;
	private static boolean tcResolved;

	private static void resolveTc() {
		if (tcResolved) return;
		tcResolved = true;
		try {
			Class<?> cfg = Class.forName("thaumcraft.common.config.ConfigBlocks");
			tcTaintSoil = (Block) cfg.getField("blockTaint").get(null);
			tcTaintFibres = (Block) cfg.getField("blockTaintFibres").get(null);
		} catch (Throwable ignored) {
			tcTaintSoil = null;
			tcTaintFibres = null;
		}
	}

	@Inject(method = "func_149855_e", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvFlowerOnTaintSoil(World world, int x, int y, int z, CallbackInfo ci) {
		if (world == null || world.isRemote) return;
		resolveTc();
		if (tcTaintSoil == null || tcTaintFibres == null) return;
		Block below = world.getBlock(x, y - 1, z);
		if (below != tcTaintSoil) return;
		if (world.getBlockMetadata(x, y - 1, z) != 1) return; // tainted soil only
		Block self = world.getBlock(x, y, z);
		if (!TaintSurfaceHelper.isFlowerLike(self)) return;
		TaintSurfaceHelper.clearNoDrop(world, x, y, z);
		world.setBlock(x, y, z, tcTaintFibres, 1, 3);
		ci.cancel();
	}
}
