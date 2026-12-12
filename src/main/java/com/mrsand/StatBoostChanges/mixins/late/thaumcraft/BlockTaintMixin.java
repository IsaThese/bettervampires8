package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.GeneralUtil;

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
}
