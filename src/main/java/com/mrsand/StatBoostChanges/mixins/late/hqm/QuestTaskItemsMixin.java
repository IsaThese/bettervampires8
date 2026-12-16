package com.mrsand.StatBoostChanges.mixins.late.hqm;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mrsand.StatBoostChanges.util.HqmProgressGuard;

import hardcorequesting.quests.QuestDataTask;
import hardcorequesting.quests.QuestDataTaskItems;
import hardcorequesting.quests.QuestTaskItems;
import net.minecraft.item.ItemStack;

/**
 * Same short-progress crash as detection counting, on the other item-task paths that
 * index {@code progress[i]} against {@code items.length}.
 */
@Mixin(value = QuestTaskItems.class, remap = false)
public abstract class QuestTaskItemsMixin {

	@Inject(method = "increaseItems", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvGuardIncreaseItems(ItemStack[] items, QuestDataTaskItems data, String playerName,
			CallbackInfoReturnable<Boolean> ci) {
		if (HqmProgressGuard.cancelOrGrow((QuestTaskItems) (Object) this, data)) {
			ci.setReturnValue(Boolean.FALSE);
		}
	}

	@Inject(method = "doCompletionCheck", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvGuardCompletion(QuestDataTaskItems data, String playerName, CallbackInfo ci) {
		if (HqmProgressGuard.cancelOrGrow((QuestTaskItems) (Object) this, data)) {
			ci.cancel();
		}
	}

	@Inject(method = "autoComplete", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvGuardAutoComplete(String playerName, CallbackInfo ci) {
		QuestTaskItems self = (QuestTaskItems) (Object) this;
		QuestDataTask data = self.getData(playerName);
		if (!(data instanceof QuestDataTaskItems)
				|| HqmProgressGuard.cancelOrGrow(self, (QuestDataTaskItems) data)) {
			ci.cancel();
		}
	}

	@Inject(method = "mergeProgress", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvGuardMergeProgress(String playerName, QuestDataTask from, QuestDataTask to, CallbackInfo ci) {
		if (!(from instanceof QuestDataTaskItems) || !(to instanceof QuestDataTaskItems)) {
			ci.cancel();
			return;
		}
		QuestTaskItems self = (QuestTaskItems) (Object) this;
		if (HqmProgressGuard.cancelOrGrow(self, (QuestDataTaskItems) from)
				|| HqmProgressGuard.cancelOrGrow(self, (QuestDataTaskItems) to)) {
			ci.cancel();
		}
	}
}
