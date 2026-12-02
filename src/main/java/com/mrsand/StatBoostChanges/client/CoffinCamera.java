package com.mrsand.StatBoostChanges.client;

import java.lang.reflect.Field;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.util.CoffinSleepUtil;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Nest third-person setup — <b>enter/leave only</b> (no per-tick rewrite).
 * <p>
 * What this does once on nest enter:
 * <ol>
 *   <li>Save current {@code thirdPersonView} and {@code thirdPersonDistance}</li>
 *   <li>Set view to back third-person ({@code 1}) so the lying model is drawn</li>
 *   <li>Set distance to {@link #NEST_THIRD_PERSON_DISTANCE} (close / FP-like)</li>
 * </ol>
 * On leave: restore both. F5 is canceled via early {@code KeyBinding} mixin; opaque-block
 * FP snap via early {@code Minecraft} mixin. Nest {@code posY} is standing-eye
 * ({@link CoffinSleepUtil#nestEntityY}) so the orbit origin sits above the lid.
 * <p>
 * Legends {@code onClientTick} overwrites {@code thirdPersonDistance} every client tick — that
 * is gated in {@code LegendsClientEventHandlerMixin} (redirect their write), not by BV ticking.
 */
@SideOnly(Side.CLIENT)
public final class CoffinCamera {

	/** Nest always uses back third-person so the lying model is visible. */
	private static final int NEST_THIRD_PERSON = 1;
	/**
	 * Close orbit (vanilla default 4.0). Public so the Legends client-tick redirect
	 * can reuse the same constant.
	 */
	public static final float NEST_THIRD_PERSON_DISTANCE = 1.25F;

	private static boolean holdingNestPerspective;
	private static int savedThirdPersonView;
	private static float savedThirdPersonDistance = 4.0F;
	private static Field thirdPersonDistanceField;
	private static Field thirdPersonDistanceTempField;

	private CoffinCamera() {}

	public static boolean isHoldingNestPerspective() {
		return holdingNestPerspective;
	}

	public static double expectedCamY(EntityPlayer player) {
		if (player == null) return 0.0D;
		float f1 = player.yOffset - CoffinSleepUtil.STANDING_Y_OFFSET;
		return player.posY - f1;
	}

	public static void onEnter(EntityPlayer player) {
		if (holdingNestPerspective) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.gameSettings == null) return;
		savedThirdPersonView = mc.gameSettings.thirdPersonView;
		savedThirdPersonDistance = readThirdPersonDistance(mc);
		holdingNestPerspective = true;
		mc.gameSettings.thirdPersonView = NEST_THIRD_PERSON;
		writeThirdPersonDistance(mc, NEST_THIRD_PERSON_DISTANCE);
	}

	public static void onLeave(EntityPlayer player) {
		if (!holdingNestPerspective) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.gameSettings != null) {
			mc.gameSettings.thirdPersonView = savedThirdPersonView;
			writeThirdPersonDistance(mc, savedThirdPersonDistance);
		}
		holdingNestPerspective = false;
	}

	public static String describe(EntityPlayer player) {
		return "bedCam=" + StatBoostConfig.coffinUseBedCamera
				+ " nestTP=" + holdingNestPerspective
				+ " yOff=" + (player == null ? "?" : String.format("%.2f", player.yOffset))
				+ " camY~" + String.format("%.2f", expectedCamY(player))
				+ " (enter/leave + Legends dist redirect)";
	}

	private static void ensureDistanceFields(EntityRenderer er) {
		if (thirdPersonDistanceField != null) return;
		try {
			thirdPersonDistanceField = EntityRenderer.class.getDeclaredField("thirdPersonDistance");
			thirdPersonDistanceField.setAccessible(true);
		} catch (Throwable t) {
			try {
				thirdPersonDistanceField = EntityRenderer.class.getDeclaredField("field_78490_B");
				thirdPersonDistanceField.setAccessible(true);
			} catch (Throwable ignored) {
			}
		}
		try {
			thirdPersonDistanceTempField = EntityRenderer.class.getDeclaredField("thirdPersonDistanceTemp");
			thirdPersonDistanceTempField.setAccessible(true);
		} catch (Throwable t) {
			try {
				thirdPersonDistanceTempField = EntityRenderer.class.getDeclaredField("field_78491_C");
				thirdPersonDistanceTempField.setAccessible(true);
			} catch (Throwable ignored) {
			}
		}
	}

	private static float readThirdPersonDistance(Minecraft mc) {
		if (mc.entityRenderer == null) return 4.0F;
		ensureDistanceFields(mc.entityRenderer);
		try {
			if (thirdPersonDistanceField != null) {
				return thirdPersonDistanceField.getFloat(mc.entityRenderer);
			}
		} catch (Throwable ignored) {
		}
		return 4.0F;
	}

	private static void writeThirdPersonDistance(Minecraft mc, float dist) {
		if (mc.entityRenderer == null) return;
		ensureDistanceFields(mc.entityRenderer);
		try {
			if (thirdPersonDistanceField != null) {
				thirdPersonDistanceField.setFloat(mc.entityRenderer, dist);
			}
			if (thirdPersonDistanceTempField != null) {
				thirdPersonDistanceTempField.setFloat(mc.entityRenderer, dist);
			}
		} catch (Throwable ignored) {
		}
	}
}
