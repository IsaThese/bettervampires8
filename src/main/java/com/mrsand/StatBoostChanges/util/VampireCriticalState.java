package com.mrsand.StatBoostChanges.util;

import com.mrsand.StatBoostChanges.common.management.PlayerKeys;
import com.mrsand.StatBoostChanges.common.management.VExtendedPlayer;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;

/**
 * Critical thirst state that forces True/Demonic form:
 * {@code IS_VULNERABLE && IS_STARVING}. Cleared by feeding
 * (starving ends above 230 blood; vigor returns above 80% max).
 */
public final class VampireCriticalState {

	private VampireCriticalState() {}

	/** Same gate bat/wolf use: vulnerable + starving. */
	public static boolean isForcedAlternateForm(EntityPlayer player) {
		if (player == null) return false;
		VExtendedPlayer v = VExtendedPlayer.get(player);
		if (v == null) return false;
		return v.getBoolean(PlayerKeys.IS_VULNERABLE) && v.getBoolean(PlayerKeys.IS_STARVING);
	}

	/** Castlevania teleport blocked only when forced-form state and Witchery blood is 0. */
	public static boolean blocksCastlevaniaTeleport(EntityPlayer player) {
		if (!isForcedAlternateForm(player)) return false;
		try {
			return WitcheryUtil.getBloodLevel(player) <= 0;
		} catch (Throwable t) {
			return false;
		}
	}

	public static void warnStillThirsty(EntityPlayer player) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
		GeneralUtil.sendDebugMessage(player, new ChatComponentText("Still thirsty")
				.setChatStyle(new ChatStyle().setBold(true).setColor(EnumChatFormatting.RED)));
	}
}
