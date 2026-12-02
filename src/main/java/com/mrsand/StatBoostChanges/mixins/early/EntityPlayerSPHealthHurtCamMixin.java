package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.entity.EntityPlayerSP;

/**
 * Debug: client health sync is what sets {@code hurtTime} (red body + model shake)
 * when packet HP is lower than local HP. See vanilla {@code EntityPlayerSP.setPlayerSPHealth}.
 */
@Mixin(EntityPlayerSP.class)
public abstract class EntityPlayerSPHealthHurtCamMixin {

	@Inject(method = "setPlayerSPHealth", at = @At("HEAD"))
	private void bvLogHealthSync(float newHealth, CallbackInfo ci) {
		// #region agent log
		EntityPlayerSP self = (EntityPlayerSP) (Object) this;
		float oldHealth = self.getHealth();
		float delta = oldHealth - newHealth;
		try {
			if (Math.abs(delta) > 0.001F || self.hurtTime > 0) {
				java.io.FileWriter fw = new java.io.FileWriter(
						"c:\\Users\\isaac\\IdeaProjects\\bettervampires8\\.cursor\\debug-9ecb1a.log", true);
				fw.write("{\"sessionId\":\"9ecb1a\",\"runId\":\"hurt-cam\",\"hypothesisId\":\"H1\","
						+ "\"location\":\"EntityPlayerSP.setPlayerSPHealth\",\"message\":\"health sync\","
						+ "\"data\":{"
						+ "\"oldHp\":" + oldHealth + ","
						+ "\"newHp\":" + newHealth + ","
						+ "\"delta\":" + delta + ","
						+ "\"branch\":\"" + (delta > 0.0F ? "damage" : (delta < 0.0F ? "heal" : "same")) + "\","
						+ "\"hurtTimeBefore\":" + self.hurtTime + ","
						+ "\"limbSwingAmt\":" + self.limbSwingAmount
						+ "},\"timestamp\":" + System.currentTimeMillis() + "}\n");
				fw.close();
			}
		} catch (Throwable ignored) {
		}
		// #endregion
	}

	@Inject(method = "setPlayerSPHealth", at = @At("RETURN"))
	private void bvLogHealthSyncAfter(float newHealth, CallbackInfo ci) {
		// #region agent log
		EntityPlayerSP self = (EntityPlayerSP) (Object) this;
		try {
			if (self.hurtTime > 0) {
				java.io.FileWriter fw = new java.io.FileWriter(
						"c:\\Users\\isaac\\IdeaProjects\\bettervampires8\\.cursor\\debug-9ecb1a.log", true);
				fw.write("{\"sessionId\":\"9ecb1a\",\"runId\":\"hurt-cam\",\"hypothesisId\":\"H2\","
						+ "\"location\":\"EntityPlayerSP.setPlayerSPHealth:RETURN\",\"message\":\"hurtTime after sync\","
						+ "\"data\":{"
						+ "\"newHp\":" + self.getHealth() + ","
						+ "\"hurtTime\":" + self.hurtTime + ","
						+ "\"maxHurtTime\":" + self.maxHurtTime + ","
						+ "\"attackedAtYaw\":" + self.attackedAtYaw
						+ "},\"timestamp\":" + System.currentTimeMillis() + "}\n");
				fw.close();
			}
		} catch (Throwable ignored) {
		}
		// #endregion
	}
}
