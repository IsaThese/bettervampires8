package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import java.util.Random;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thaumcraft.common.items.ItemResource;

/**
 * Vampire Lords: Tainted Goo / Taint Tendrils never dissolve — no taint poison, no consume.
 * Stock rolls {@code nextInt(4321) > stackSize} to skip; we force that skip for lords.
 */
@Mixin(value = ItemResource.class, remap = false)
public abstract class ItemResourceMixin {

	private static final ThreadLocal<Entity> CURRENT_ENTITY = new ThreadLocal<Entity>();

	@Inject(method = "func_77663_a", at = @At("HEAD"), remap = false)
	private void bvCaptureEntity(ItemStack stack, World world, Entity entity, int slot, boolean selected, CallbackInfo ci) {
		CURRENT_ENTITY.set(entity);
	}

	@Inject(method = "func_77663_a", at = @At("RETURN"), remap = false)
	private void bvClearEntity(ItemStack stack, World world, Entity entity, int slot, boolean selected, CallbackInfo ci) {
		CURRENT_ENTITY.remove();
	}

	@Redirect(
			method = "func_77663_a",
			at = @At(
					value = "INVOKE",
					target = "Ljava/util/Random;nextInt(I)I"),
			remap = false)
	private int bvLordSkipGooInfectionRoll(Random random, int bound) {
		// Infection chance uses nextInt(4321); force a miss for Vampire Lords.
		if (bound == 4321) {
			Entity entity = CURRENT_ENTITY.get();
			if (entity instanceof EntityPlayer
					&& DaywalkerControl.isVampireLord((EntityPlayer) entity)) {
				return Integer.MAX_VALUE;
			}
		}
		return random.nextInt(bound);
	}
}
