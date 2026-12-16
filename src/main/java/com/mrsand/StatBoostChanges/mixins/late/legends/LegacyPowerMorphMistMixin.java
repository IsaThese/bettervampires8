package com.mrsand.StatBoostChanges.mixins.late.legends;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mrsand.StatBoostChanges.abilities.VampireSunRules;
import com.mrsand.StatBoostChanges.util.LegendsUtil;
import com.mrsand.StatBoostChanges.util.SuspicionUtil;
import com.mrsand.StatBoostChanges.util.WitcheryUtil;
import com.tihyo.legends.legacy.LegacyHelper;
import com.tihyo.legends.legacy.powers.LegacyPowerMorphMist;
import com.tihyo.legends.morph.MorphHelper;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Own mist toggle entirely — stock keyPressed only applies timed mistForm(10) with no
 * exit path. Indefinite mist + 2s demist must run in keyPressed; cancel execute so the
 * living-update tick cannot re-enter.
 */
@Mixin(value = LegacyPowerMorphMist.class, remap = false)
public abstract class LegacyPowerMorphMistMixin {

	@Shadow
	public abstract int getAssignedKey(EntityPlayer player);

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	public void bvMistKeyPressed(EntityPlayer player, CallbackInfo ci) {
		ci.cancel();
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
		if (player.isInWater()) return;

		int key = getAssignedKey(player);
		if (key <= 0) return;

		// Already mist: start 2s demist, or cancel demist to stay misted
		if (LegendsUtil.isMist(player)) {
			LegendsUtil.requestMistDemist(player);
			return;
		}

		if (!VampireSunRules.canStartMist(player)) return;

		boolean offCooldown = LegacyHelper.getCooldown(player, key) == LegacyHelper.getCooldownMax(player, key);
		if (!offCooldown) return;
		if (MorphHelper.isMorphed((EntityLivingBase) player)) return;

		if (player.getEntityData().getInteger("isInCombat") == 1) {
			if (!WitcheryUtil.mistFormWhileInCombatPenalty(player, key)) {
				return;
			}
		} else {
			LegacyHelper.setCooldown(player, key, 0);
		}

		LegendsUtil.ifMorphedTurnHuman(player);
		SuspicionUtil.checkForSuspicionWitnesses(player, 500, 10.0D, "", true, false);
		LegendsUtil.activateMistFormIndefinite(player);
	}

	/** Stock execute is empty; cancel so living-update spam cannot re-enter. */
	@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
	public void bvMistExecute(EntityPlayer player, CallbackInfo ci) {
		ci.cancel();
	}
}
