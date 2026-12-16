package com.mrsand.StatBoostChanges.util;

import java.util.Arrays;

import hardcorequesting.quests.QuestDataTaskItems;
import hardcorequesting.quests.QuestTaskItems;

/**
 * Grows a short HQM item-task progress array before stock code indexes {@code progress[i]}
 * against {@code getItems().length}. Returns true when the original method should be cancelled.
 * Lives outside the mixin package so injected handlers may call it.
 */
public final class HqmProgressGuard {

	private HqmProgressGuard() {}

	public static boolean cancelOrGrow(QuestTaskItems task, QuestDataTaskItems data) {
		QuestTaskItems.ItemRequirement[] items = task == null ? null : task.getItems();
		if (items == null || items.length == 0 || data == null || data.progress == null) {
			return true;
		}
		if (data.progress.length < items.length) {
			data.progress = Arrays.copyOf(data.progress, items.length);
		}
		return false;
	}
}
