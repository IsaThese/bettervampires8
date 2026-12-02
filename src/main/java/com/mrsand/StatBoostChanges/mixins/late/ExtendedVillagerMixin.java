package com.mrsand.StatBoostChanges.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.emoniph.witchery.common.ExtendedPlayer;
import com.emoniph.witchery.common.ExtendedVillager;
import com.emoniph.witchery.item.ItemVampireClothes;
import com.emoniph.witchery.util.TransformCreature;
import com.mrsand.StatBoostChanges.common.management.PlayerKeys;
import com.mrsand.StatBoostChanges.common.management.VExtendedPlayer;
import com.mrsand.StatBoostChanges.common.management.VExtendedVillager;
import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.mrsand.StatBoostChanges.util.WitcheryUtil;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;

@Mixin(value = ExtendedVillager.class, remap = false)
public abstract class ExtendedVillagerMixin {

	@Shadow
	private EntityVillager villager;
	@Shadow
	private int blood;

	@Shadow
	public abstract boolean isSleeping();

	@Shadow
	public abstract void setBlood(int blood);

	@Inject(method = "takeBlood", at = @At("HEAD"), cancellable = true)

	// This calculates the blood and returns the value a vampire takes on a villager
	// and sets the villager's blood
	private void takeBlood(int quantity, EntityLivingBase player, CallbackInfoReturnable<Integer> cir) {
		if (player instanceof EntityPlayer) {
			cir.cancel();
			if(this.villager.getHealth() == 0) {
				cir.setReturnValue(0);
				return;
			}

			EntityPlayer playerEnt = (EntityPlayer) player;
			ExtendedPlayer playerEx = ExtendedPlayer.get(playerEnt);
			player.addPotionEffect(new PotionEffect(Potion.regeneration.id, 20 * 3, 1, true));
			int drinkAmount = ItemVampireClothes.isDrinkBoostActive(player) ? 15 : 10;
			int take = (playerEx.getCreatureType() == TransformCreature.NONE) ? drinkAmount : 2;
			int inQuantity = take;
			int level = playerEx.getVampireLevel();

			// Large chunks for mid/high levels (including L9); L10 keeps a slightly larger sip.
			if (level != 2) {
				if (level == 10) {
					inQuantity = 264; // ~10% of villager blood pool
				} else if (level >= 3) {
					inQuantity = 150;
				}
			}

			float multiplier = 1.0F + (float) Math.random(); // [1.0, 2.0)
			quantity = (int) (inQuantity * multiplier);
			if (level != 2 && level >= 3) {
				quantity = Math.min(quantity, 250);
			}
			boolean starve = VExtendedPlayer.get(playerEnt).getBoolean(PlayerKeys.IS_STARVING);
			boolean caged = VExtendedVillager.villagerIsInCage(villager);
			boolean ifCagedKill = false;
			boolean isKnockedOut = WitcheryUtil.isKnockedOut(villager);

			if (starve || level == 1) {
				quantity = 1500;
			}
			else if (caged) {
				quantity = take;
			}

			// Conscious lottery: keep chance of full drain vs small sip.
			if (!isKnockedOut && !starve) {
				double chance = level * .05F + .5F;
				if (player.worldObj.rand.nextFloat() < chance || caged) {
					quantity = 1500;
					ifCagedKill = true;
				} else {
					quantity = take;
				}
			}
			int remainder = Math.max(this.blood - quantity, 0);
			int taken = this.blood - remainder;
			if (WitcheryUtil.hasEmptyWitcheryGoblet((EntityPlayer) player) && isKnockedOut && !caged) {
				ItemStack stack = WitcheryUtil.getWitcheryGoblet(playerEnt);
				GeneralUtil.sendDebugMessage(playerEnt, new ChatComponentText("Filled Goblet").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED) ));
				WitcheryUtil.setWitcheryGoblet(stack, playerEnt, "Human");
				playerEx.setBloodPower(playerEx.getMaxBloodPower() - taken);
				if (playerEnt instanceof net.minecraft.entity.player.EntityPlayerMP) {
					((net.minecraft.entity.player.EntityPlayerMP) playerEnt).sendContainerToPlayer(playerEnt.inventoryContainer);
				}
			}

			setBlood(remainder);

			if (blood == 0 && (!caged || ifCagedKill)) {
				this.villager.setHealth(0.0F);
				this.villager.onDeath(DamageSource.causePlayerDamage((EntityPlayer) player));
				playerEx.increaseBloodPower(85);
				GeneralUtil.villagerDied(playerEnt);
			}
			cir.setReturnValue(taken);
		}
	}

	@Inject(method = "giveBlood", at = @At("HEAD"), cancellable = true)
	private void giveBiteChance(int quantity, CallbackInfo ci) {
//		NBTTagCompound nbt = this.villager.getEntityData();
//		if (nbt.getInteger("bitesLeft") != 0) {
//			int counter = nbt.getInteger("biteTimer") == 0 ? 2 : nbt.getInteger("biteTimer");
//			counter--;
//			nbt.setInteger("biteTimer", counter);
//			if (counter == 1) {
//				nbt.removeTag("biteTimer");
//				nbt.setInteger("bitesLeft", (int) Math.min(nbt.getInteger("bitesLeft") + 1, 2));
//			}
//		}

	}
}
