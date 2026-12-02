package com.mrsand.StatBoostChanges.util;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Vampire Lord knockback immunity helpers (attribute + motion snapshot).
 */
public final class LordKnockback {

	private static final ConcurrentHashMap<UUID, double[]> PRE_HIT_MOTION = new ConcurrentHashMap<UUID, double[]>();

	private LordKnockback() {
	}

	/** Keep knockbackResistance at 1.0 while lord; restore 0 when not. */
	public static void tickKnockbackResistance(EntityPlayer player) {
		if (player == null) return;
		IAttributeInstance attr = player.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
		if (attr == null) return;
		if (DaywalkerControl.isVampireLord(player)) {
			if (attr.getBaseValue() < 1.0D) {
				attr.setBaseValue(1.0D);
			}
		} else if (attr.getBaseValue() != 0.0D) {
			attr.setBaseValue(0.0D);
		}
	}

	public static boolean isLordImmune(EntityPlayer player) {
		return player != null && DaywalkerControl.isVampireLord(player);
	}

	/** Snapshot motion before a hit that may apply raw velocity knockback. */
	public static void snapshotMotion(EntityPlayer player) {
		if (player == null || !isLordImmune(player)) return;
		PRE_HIT_MOTION.put(player.getUniqueID(),
				new double[] { player.motionX, player.motionY, player.motionZ });
	}

	/** Restore pre-hit motion after LivingHurt if still lord. */
	public static void restoreMotion(EntityPlayer player) {
		if (player == null) return;
		double[] m = PRE_HIT_MOTION.remove(player.getUniqueID());
		if (m == null || !isLordImmune(player)) return;
		player.motionX = m[0];
		player.motionY = m[1];
		player.motionZ = m[2];
		player.velocityChanged = true;
	}
}
