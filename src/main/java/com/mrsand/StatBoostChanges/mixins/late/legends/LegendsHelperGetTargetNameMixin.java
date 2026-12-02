package com.mrsand.StatBoostChanges.mixins.late.legends;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.tihyo.legends.management.LegendsHelper;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Legends {@code getTargetName}/{@code getEntityName} parse EntityLiving.toString()
 * between {@code '} and {@code '/}. Millenaire villagers (and similar) override
 * toString without those delimiters, causing StringIndexOutOfBoundsException.
 */
@Mixin(value = LegendsHelper.class, remap = false)
public abstract class LegendsHelperGetTargetNameMixin {

	@Inject(method = "getTargetName", at = @At("HEAD"), cancellable = true)
	private static void bvSafeGetTargetName(EntityPlayer player, Entity target, CallbackInfoReturnable<String> cir) {
		bvMaybeFix(target, cir);
	}

	@Inject(method = "getEntityName", at = @At("HEAD"), cancellable = true)
	private static void bvSafeGetEntityName(Entity target, CallbackInfoReturnable<String> cir) {
		bvMaybeFix(target, cir);
	}

	private static void bvMaybeFix(Entity target, CallbackInfoReturnable<String> cir) {
		if (!(target instanceof EntityLiving)) return;
		String raw;
		try {
			raw = String.valueOf(target);
		} catch (Throwable t) {
			cir.setReturnValue(bvSafeName(target));
			return;
		}
		int start = raw.indexOf("'");
		int end = raw.lastIndexOf("'/");
		if (start < 0 || end < 0 || end <= start) {
			cir.setReturnValue(bvSafeName(target));
		}
	}

	private static String bvSafeName(Entity target) {
		try {
			String name = target.getCommandSenderName();
			if (name != null && !name.isEmpty()) return name;
		} catch (Throwable ignored) {
		}
		return target.getClass().getSimpleName();
	}
}
