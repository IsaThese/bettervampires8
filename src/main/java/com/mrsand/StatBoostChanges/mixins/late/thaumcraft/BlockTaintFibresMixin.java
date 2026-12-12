package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import java.util.Random;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.common.handlers.ThaumcraftTaintHandler;
import com.mrsand.StatBoostChanges.util.GeneralUtil;

import de.teamlapen.vampirism.util.DifficultyCalculator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import thaumcraft.common.blocks.BlockTaintFibres;

@Mixin(value = BlockTaintFibres.class, remap = false)
public abstract class BlockTaintFibresMixin {

	@Inject(method = "func_149670_a", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipTaintFibresForVampire(World world, int x, int y, int z, Entity entity, CallbackInfo ci) {
		if (entity instanceof EntityPlayer && GeneralUtil.isVampire((EntityPlayer) entity)) {
			ci.cancel();
		}
	}

	/** Spore stalks: do not convert/spawn spores while a max-level Vampire Lord is nearby. */
	@Inject(method = "func_149674_a", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipSporeStalkTickNearLord(World world, int x, int y, int z, Random rand, CallbackInfo ci) {
		if (world == null || world.isRemote) return;
		if (DifficultyCalculator.hasMaxLevelVampireLordNearby(world, x, z, ThaumcraftTaintHandler.TAINT_PACIFY_RADIUS)) {
			ci.cancel();
		}
	}
}
