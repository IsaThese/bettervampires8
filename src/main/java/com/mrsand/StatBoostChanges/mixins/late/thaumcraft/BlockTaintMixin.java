package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import java.util.Random;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.mrsand.StatBoostChanges.util.TaintSurfaceHelper;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import thaumcraft.common.blocks.BlockTaint;

@Mixin(value = BlockTaint.class, remap = false)
public abstract class BlockTaintMixin {

	@Inject(method = "func_149724_b", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipTaintBlockForVampire(World world, int x, int y, int z, Entity entity, CallbackInfo ci) {
		if (entity instanceof EntityPlayer && GeneralUtil.isVampire((EntityPlayer) entity)) {
			ci.cancel();
		}
	}

	/** After taint soil ticks: flower above → taint grass (no drop). */
	@Inject(method = "func_149674_a", at = @At("RETURN"), remap = false)
	private void bvFlowerAboveTaintSoil(World world, int x, int y, int z, Random rand, CallbackInfo ci) {
		if (world == null || world.isRemote) return;
		if (world.getBlockMetadata(x, y, z) != 1) return; // tainted soil
		TaintSurfaceHelper.replaceFlowerAboveWithTaintGrass(world, x, y, z);
	}
}
