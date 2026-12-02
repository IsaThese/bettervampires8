package com.mrsand.StatBoostChanges.client;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.util.CoffinSleepUtil;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Nest camera is owned by nest {@code posY} pin ({@link CoffinSleepUtil#nestEntityY}),
 * not an {@code EntityRenderer} mixin (those never applied at runtime against Legends).
 * <p>
 * Vanilla {@code orientCamera}: {@code f1 = yOffset - 1.62}, eye ≈ {@code posY - f1}.
 * Standing players keep {@code posY} at eye height and {@code yOffset=1.62} so the BB
 * hangs down to the feet. Vanilla <b>bed</b> instead sets {@code posY=mattress},
 * {@code yOffset=0.2}, {@code sleeping=true}, then the sleeping branch does
 * {@code f1+=1}, {@code translate(0,0.3)}, and {@code orientBedCamera} (bedDir×90°
 * yaw lock / “tilt”). Nest must not use mattress {@code posY} with standing
 * {@code yOffset} — that buries the BB and parks the camera in the lid.
 * Free nest: {@code posY = mattress + 1.62}. Bed-cam config: mattress {@code posY} only.
 */
@SideOnly(Side.CLIENT)
public final class CoffinCamera {

	private CoffinCamera() {}

	public static double expectedCamY(EntityPlayer player) {
		if (player == null) return 0.0D;
		float f1 = player.yOffset - CoffinSleepUtil.STANDING_Y_OFFSET;
		return player.posY - f1;
	}

	public static void onEnter(EntityPlayer player) {
	}

	public static void onLeave(EntityPlayer player) {
	}

	public static String describe(EntityPlayer player) {
		return "bedCam=" + StatBoostConfig.coffinUseBedCamera
				+ " yOff=" + (player == null ? "?" : String.format("%.2f", player.yOffset))
				+ " camY~" + String.format("%.2f", expectedCamY(player))
				+ " (posY pin; EntityRenderer mixin abandoned)";
	}
}
