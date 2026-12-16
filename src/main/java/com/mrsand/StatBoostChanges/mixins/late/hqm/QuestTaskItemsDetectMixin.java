package com.mrsand.StatBoostChanges.mixins.late.hqm;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.util.HqmProgressGuard;

import hardcorequesting.quests.QuestDataTaskItems;
import hardcorequesting.quests.QuestTaskItems;
import hardcorequesting.quests.QuestTaskItemsDetect;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/**
 * AE2 posts {@code PlayerEvent.ItemCraftedEvent} from {@code CraftingCPUCluster}, including
 * simulated export-bus crafts. Detection tasks index {@code progress[i]} with no length check.
 */
@Mixin(value = QuestTaskItemsDetect.class, remap = false)
public abstract class QuestTaskItemsDetectMixin {

	@Inject(
			method = "countItems([Lnet/minecraft/item/ItemStack;Lhardcorequesting/quests/QuestDataTaskItems;Ljava/lang/String;)V",
			at = @At("HEAD"),
			cancellable = true,
			remap = false)
	private void bvGuardCountItems(ItemStack[] items, QuestDataTaskItems data, String playerName, CallbackInfo ci) {
		if (HqmProgressGuard.cancelOrGrow((QuestTaskItems) (Object) this, data)) {
			ci.cancel();
		}
	}

	@Inject(
			method = "onCrafting(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;Lnet/minecraft/inventory/IInventory;)V",
			at = @At("HEAD"),
			cancellable = true,
			remap = false)
	private void bvGuardOnCrafting(EntityPlayer player, ItemStack stack, IInventory inventory, CallbackInfo ci) {
		if (player == null || stack == null || stack.getItem() == null) {
			ci.cancel();
		}
	}

	@Inject(method = "doCompletionCheck", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvGuardDetectCompletion(QuestDataTaskItems data, String playerName, CallbackInfo ci) {
		if (HqmProgressGuard.cancelOrGrow((QuestTaskItems) (Object) this, data)) {
			ci.cancel();
		}
	}
}
