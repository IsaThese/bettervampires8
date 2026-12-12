package com.mrsand.StatBoostChanges.mixins.late.forbiddenmagic;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fox.spiteful.forbidden.items.ForbiddenItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.config.Config;
import thaumcraft.common.items.wands.ItemWandCasting;

/**
 * Stock TaintedWandUpdate soft-caps at maxVis/10 every 100 ticks in Tainted Land.
 * Replace with the same interval, soft-capped at 80% of Blood Wand capacity (80 vis)
 * so Blood remains the preferred full-charge path for Vampire Lords.
 */
@Mixin(targets = "fox.spiteful.forbidden.items.wands.TaintedWandUpdate", remap = false)
public abstract class TaintedWandUpdateMixin {

	private static final float BLOOD_WAND_SOFT_CAP_FRACTION = 0.8f;

	@Inject(method = "onUpdate", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvTaintedWandRecharge(ItemStack stack, EntityPlayer player, CallbackInfo ci) {
		ci.cancel();
		if (player.ticksExisted % 100 != 0) {
			return;
		}
		if (player.worldObj.getBiomeGenForCoords((int) player.posX, (int) player.posZ).biomeID != Config.biomeTaintID) {
			return;
		}
		if (!(stack.getItem() instanceof ItemWandCasting)) {
			return;
		}
		ItemWandCasting wand = (ItemWandCasting) stack.getItem();
		int softCapCentivis = softCapVis() * 100;
		List<Aspect> primals = Aspect.getPrimalAspects();
		for (int i = 0; i < primals.size(); i++) {
			Aspect aspect = primals.get(i);
			if (wand.getVis(stack, aspect) < softCapCentivis) {
				wand.addVis(stack, aspect, 1, true);
			}
		}
	}

	private static int softCapVis() {
		if (ForbiddenItems.WAND_ROD_BLOOD != null) {
			return Math.max(1, (int) (BLOOD_WAND_SOFT_CAP_FRACTION * ForbiddenItems.WAND_ROD_BLOOD.getCapacity()));
		}
		return 80;
	}
}
