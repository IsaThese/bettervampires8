package com.mrsand.StatBoostChanges.common.handlers;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.emoniph.witchery.Witchery;
import com.emoniph.witchery.common.ExtendedPlayer;
import com.emoniph.witchery.common.ExtendedPlayer.VampirePower;
import com.emoniph.witchery.entity.EntityBolt;
import com.emoniph.witchery.entity.EntityVillageGuard;
import com.emoniph.witchery.entity.EntityWitchHunter;
import com.emoniph.witchery.item.ItemCaneSword;
import com.emoniph.witchery.network.PacketSound;
import com.emoniph.witchery.util.SoundEffect;
import com.mrsand.StatBoostChanges.ModCompat;
import com.mrsand.StatBoostChanges.StatBoostChanges;
import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;
import com.mrsand.StatBoostChanges.abilities.HypnosisMasteryLogic;
import com.mrsand.StatBoostChanges.abilities.VampireRestoredAbilities;
import com.mrsand.StatBoostChanges.abilities.VampireSunRules;
import com.mrsand.StatBoostChanges.common.management.PlayerKeys;
import com.mrsand.StatBoostChanges.common.management.VExtendedPlayer;
import com.mrsand.StatBoostChanges.common.management.VExtendedVillager;
import com.mrsand.StatBoostChanges.common.packets.PacketHypnosisToggle;
import com.mrsand.StatBoostChanges.common.packets.PacketSyncTarget;
import com.mrsand.StatBoostChanges.common.packets.PacketVignette;
import com.mrsand.StatBoostChanges.common.packets.VExtendedPlayerPacket;
import com.mrsand.StatBoostChanges.util.CoffinDebug;
import com.mrsand.StatBoostChanges.util.CoffinPoseDebug;
import com.mrsand.StatBoostChanges.util.CoffinSleepUtil;
import com.mrsand.StatBoostChanges.util.DamageCalculator;
import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.mrsand.StatBoostChanges.util.HypnosisDebug;
import com.mrsand.StatBoostChanges.util.LegendsUtil;
import com.mrsand.StatBoostChanges.util.LordColossalCombat;
import com.mrsand.StatBoostChanges.util.LordKnockback;
import com.mrsand.StatBoostChanges.util.LordWeather;
import com.mrsand.StatBoostChanges.util.MorphFormDebug;
import com.mrsand.StatBoostChanges.util.PhysicsUtil;
import com.mrsand.StatBoostChanges.util.PlayerDataUtil;
import com.mrsand.StatBoostChanges.util.SuspicionUtil;
import com.mrsand.StatBoostChanges.util.VampireDeathDebug;
import com.mrsand.StatBoostChanges.util.VampireHostility;
import com.mrsand.StatBoostChanges.util.VisualUtil;
import com.mrsand.StatBoostChanges.util.WitcheryUtil;
import cpw.mods.fml.common.Loader;
import net.minecraft.block.Block;
import com.tihyo.legends.legacy.LegacyHelper;
import com.tihyo.legends.legacy.LegacyManager;
import com.tihyo.legends.legacy.LegacyRegistry;
import com.tihyo.legends.morph.MorphHelper;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.village.Village;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;

public class GeneralEventHandler {

	private int CombatTimer = 15 * 20; 
	private static final Set<UUID> processingBat = new HashSet<>();

	@SubscribeEvent
	public void onLivingUpdate(PlayerTickEvent event) {
		EntityPlayer player = event.player;
		if (player == null) return;

		long tick = player.ticksExisted;

		if (player.isDead || player.getHealth() < 1) {
			SuspicionUtil.setSuspicion(player, 0);
		}

		// Nest/leave physics: Phase.START only (END setPosition fights packets/movement).
		if (ModCompat.LEGENDS && player.worldObj != null) {
			if (event.phase == Phase.START) {
				if (CoffinSleepUtil.isInCoffin(player)) {
					CoffinSleepUtil.tickNestPin(player, "start");
				}
				if (!player.worldObj.isRemote) {
					CoffinSleepUtil.tickPostLeaveSettleStart(player);
					CoffinDebug.tickServer(player);
					CoffinDebug.tickPose(player);
				}
				if (CoffinPoseDebug.enabled()) {
					CoffinPoseDebug.tickDense(player, "TICK_START");
					CoffinPoseDebug.checkNestDesync(player);
					CoffinPoseDebug.checkLeaveDesync(player);
					CoffinPoseDebug.checkNoClipFlip(player);
					CoffinPoseDebug.checkCsGap(player);
				}
			} else if (event.phase == Phase.END) {
				// Living update re-applies walk motion after START — pin again at END.
				if (CoffinSleepUtil.isInCoffin(player)) {
					CoffinSleepUtil.tickNestPin(player, "end");
				}
				if (!player.worldObj.isRemote && CoffinPoseDebug.enabled()) {
					CoffinPoseDebug.tickDense(player, "TICK_END");
					CoffinPoseDebug.checkNestDesync(player);
					CoffinPoseDebug.checkLeaveDesync(player);
					CoffinPoseDebug.checkNoClipFlip(player);
					CoffinPoseDebug.checkCsGap(player);
				}
			}
		}

		if (event.phase == Phase.END && !player.worldObj.isRemote && ModCompat.LEGENDS) {
			LegendsUtil.tickMistDemist(player);
			LordWeather.tickDaylightMist(player);
		}

		// Lord fire immunity (bat-day gate): snuff burn so Witchery VampireFire
		// (fire-resist bypass while isBurning) never ticks outside overworld day.
		if (event.phase == Phase.END && !player.worldObj.isRemote
				&& VampireSunRules.lordFireImmune(player) && player.isBurning()) {
			player.extinguish();
		}

		// Death-save: clamp HP every tick (OreSpawn can bypass LivingHurt).
		if (event.phase == Phase.END && !player.worldObj.isRemote) {
			LordColossalCombat.tickDeathSaveInvuln(player);
		}

		// Vampire Lord: full knockback resistance attribute while lord.
		if (event.phase == Phase.END && !player.worldObj.isRemote) {
			LordKnockback.tickKnockbackResistance(player);
		}

		if (event.phase == Phase.END && player.worldObj != null && player.worldObj.isRemote) {
			com.mrsand.StatBoostChanges.common.packets.PacketClearDeathScreen.tickSuppress();
			VampireDeathDebug.tickClient(player);
		}

		if (event.phase == Phase.END) {
			PotionEffect speed = player.getActivePotionEffect(Potion.moveSpeed);
			boolean hasVampireSpeed = (speed != null && speed.getAmplifier() >= 2);

			if (hasVampireSpeed) {
				if (ModCompat.LEGENDS) {
					LegendsUtil.setStepAssist(player, 1);
				} else {
					player.stepHeight = 2.0F;
				}
			} else if (!ModCompat.LEGENDS && player.stepHeight == 2.0F) {
				player.stepHeight = 0.5F;
			}
			if (GeneralUtil.isVampire(player)) {
				if (ModCompat.WITCHERY && WitcheryUtil.getBloodLevel(player) < 1) {
					player.getFoodStats().foodLevel = 0;
					player.getFoodStats().foodSaturationLevel = 0.0F;
				} else if (player.getFoodStats().getFoodLevel() < 18) {
					player.getFoodStats().foodLevel = 20;
					player.getFoodStats().foodSaturationLevel = 5.0F;
				}			
			}
		}

		// Performance Optimization: Throttle heavy ray-casting down to once every 4 frames
		if (event.side == Side.CLIENT && tick % 4 == 0 && LegacyHelper.getLegacyClass(player) != null) {
			EntityLivingBase target = PhysicsUtil.getTarget(player, 25.0D);

			if (target != null 
					&& (target instanceof EntityMob || target instanceof EntityAgeable) 
					&& !(target instanceof EntityWitchHunter) 
					&& !LegacyHelper.getLegacyClass(player).getWeaknesses(player)
					&& !MorphHelper.isMorphed(player)) 
			{
				// Mastery owns bind via sneak-channel; its eyes flag would otherwise trigger
				// the old gaze PacketSyncTarget path (random.orb ding without sneaking).
				if (PhysicsUtil.isMobLookingAtPlayer(target, player, .75)
						&& !VampireRestoredAbilities.isHypnosisMasteryChanneling(player)
						&& (VampireRestoredAbilities.hasHypnosisMastery(player)
								|| LegacyHelper.hasLearnedPower(player, LegacyManager.getPowerFromName("hypnosis"))
								|| ExtendedPlayer.get(player).getVampireLevel() >= 8)
						&& VExtendedPlayer.get(player).getBoolean(PlayerKeys.HYPNOTIZING)) {
					StatBoostChanges.network.sendToServer(new PacketSyncTarget(target.getEntityId()));
				}
			}
		}

		// Timers
		if (event.side == Side.SERVER && event.phase == Phase.START) {
			NBTTagCompound nbt = player.getEntityData();

			if (nbt.getBoolean("hunterCooldown")) {
				int timer = nbt.hasKey("hunterTimer") ? nbt.getInteger("hunterTimer") : 1200;
				timer--;

				if (timer <= 0) {
					nbt.removeTag("hunterCooldown");
					nbt.removeTag("hunterTimer");
				} else {
					nbt.setInteger("hunterTimer", timer);
				}
			}
			if (nbt.getInteger("isInCombat") == 1) {
				int timer = nbt.hasKey("isInCombatTimer") ? nbt.getInteger("isInCombatTimer") : CombatTimer;
				timer -= 1;
				nbt.setInteger("isInCombatTimer", timer);

				if (timer <= 0) {
					nbt.removeTag("isInCombat");
					nbt.removeTag("isInCombatTimer");
				}
			}
		}

		if (event.side == Side.SERVER && event.phase == TickEvent.Phase.START) {
			VExtendedPlayer vPlayer = VExtendedPlayer.get(player);
			if (vPlayer == null) return;

			int counter = vPlayer.getInteger(PlayerKeys.COUNTER_STARVATION);
			if (counter > 0) {
				counter--;
				vPlayer.setInteger(PlayerKeys.COUNTER_STARVATION, counter);
				// Syncing every tick flooded hypnosis/debug chat and network; only push when done
				if (counter == 0) {
					vPlayer.syncClient();
				}
			}

			if (GeneralUtil.isInLight(player) && vPlayer.getBoolean(PlayerKeys.HYPNOTIZING)) {
				WitcheryUtil.endHypnosisChannel(player);
				player.getEntityData().removeTag("bvHypnosisEyesOwned");
			}

			// Mist/bat/wolf: stop bows, food, and other charged item use
			if (LegendsUtil.blocksItemUse(player) && player.isUsingItem()) {
				player.clearItemInUse();
			}
			// Nested coffin: no charged item use
			if (CoffinSleepUtil.isInCoffin(player) && player.isUsingItem()) {
				player.clearItemInUse();
			}

			if (vPlayer.getBoolean(PlayerKeys.OTHERFORM) && !GeneralUtil.isVampire(player)) {
				VisualUtil.changeForm(player, false);
			}

			if (vPlayer.getBoolean(PlayerKeys.IS_STARVING) || LegendsUtil.bloodVision(player)) {
				if (tick % 40 == 0) {
					Village village = GeneralUtil.findNearestVillage(player);
					if (village != null && village.getCenter() != null) {
						double dx = player.posX - village.getCenter().posX;
						double dz = player.posZ - village.getCenter().posZ;
						int distance = (int) Math.sqrt(dx * dx + dz * dz);
						VisualUtil.updateVillageSidebar(player, distance);
					}
				}
			} else {
				Scoreboard sb = player.getWorldScoreboard();
				if (sb.getObjective("VillageTracker") != null) {
					sb.func_96519_k(sb.getObjective("VillageTracker")); 
				}
			}

			if (GeneralUtil.isVampire(player)) {
				int suspicion = vPlayer.getInteger(PlayerKeys.SUSPICION);
				if (suspicion >= 5300) {
					float intensity = Math.min(0.35F, (suspicion - 5300) / (float)(5700 - 5300));
					StatBoostChanges.network.sendTo(new PacketVignette(intensity), (EntityPlayerMP) player);
				} else {
					StatBoostChanges.network.sendTo(new PacketVignette(0.0F), (EntityPlayerMP) player);
				}

				if (tick % 40 == 0) {
					if (vPlayer.getBoolean(PlayerKeys.OTHERFORM) && !LegendsUtil.isHidingMorph(player) && !LegendsUtil.isVampireBeast(player)) {
						SuspicionUtil.checkForSuspicionWitnesses(player, 6, 32, "", false);
					}

					if (suspicion >= 6000) {
						WitcheryUtil.spawnHunter(player);
						SuspicionUtil.decreaseSuspicion(player, 100);
					}

					Village village = GeneralUtil.getClosestVillage(player, 90); 
					boolean isDay = player.worldObj.isDaytime();

					if (isDay) {
						int reputation = (village == null) ? 0 : village.getReputationForPlayer(player.getCommandSenderName());
						if (village == null || reputation > 0) {
							SuspicionUtil.decreaseSuspicion(player, 7 + reputation);
						}
					} else {
						if (village != null) {
							if (!MorphHelper.isMorphed(player) || MorphHelper.isVampireBeast(player)) {
								SuspicionUtil.increaseSuspicion(player, 10); 
							} else if (MorphHelper.isMorphed(player)) {
								SuspicionUtil.decreaseSuspicion(player, 6);
							}
						} else { 
							SuspicionUtil.decreaseSuspicion(player, 6);
						}
					}

					if (player.isInWater()) {
						player.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 3));
						player.setAir(300);
					}
				}
			}

			// Performance Optimization: Removed passives fear checking loops entirely from here. 
			// Only checking hostile mob target clearing and tranced logic here once every 5 ticks.
			if (tick % 5 == 0) {
				List<Entity> entities = GeneralUtil.getEntityListFromEntity(player, 40);
				double posX = player.posX;
				double posY = player.posY;
				double posZ = player.posZ;
				int x = MathHelper.floor_double(posX);
				int y = MathHelper.floor_double(posY);
				int z = MathHelper.floor_double(posZ);

				boolean batBlindStealth = GeneralUtil.hasBatBlindStealth(player);

				if (batBlindStealth) {
					GeneralUtil.tickBatBlindDisengage(player, entities, 5);
				}

				for (Entity entity : entities) {
					if (entity instanceof EntityPlayer) continue;

					if (entity.getEntityData().getBoolean("tranced") || WitcheryUtil.isThralled((EntityLiving) entity)) {
						EntityLiving mob = (EntityLiving) entity;
						NBTTagCompound nbtMob = mob.getEntityData();
						int timer = nbtMob.getInteger("trancedTimer");
						timer -= 5; 
						nbtMob.setInteger("trancedTimer", timer);

						if (timer < 1) {
							nbtMob.removeTag("forgetVampiretimer");
							nbtMob.removeTag("vampirePlayer");
							WitcheryUtil.clearThrall(mob);
							if (mob instanceof EntityMob) {
								GeneralUtil.restoreGeneralTargetTasks((EntityMob) mob);
							}
						} else {
							// DIY thrall: retarget controller's enemies, never the controller
							WitcheryUtil.tickThrallAI(mob);

							if (WitcheryUtil.isThralledBy(mob, player)
									&& mob.getAITarget() == null && mob.getAttackTarget() == null
									&& PlayerDataUtil.isControlling(player)) {
								if (mob.getDistanceSqToEntity(player) > 25) {
									if (!mob.getNavigator().tryMoveToXYZ(posX, posY, posZ, 1.8D) && mob instanceof EntityCreature) {
										EntityCreature creature = (EntityCreature) entity;
										PathEntity path = player.worldObj.getEntityPathToXYZ(entity, x, y, z, 15.0F, true, false, false, true);
										if (path != null) {
											creature.setPathToEntity(path); 
										}
									} 
								}
							}
						}
					}
				}
			}
		}
	}

	// Performance Optimization: Passive Vampire Fear logic has been relocated here to run on individual mob schedules
	@SubscribeEvent
	public void onLivingUpdate(LivingUpdateEvent event) { 
		if (event.entityLiving.worldObj.isRemote || !(event.entityLiving instanceof EntityLiving)) {
			return;
		}

		EntityLiving creature = (EntityLiving) event.entityLiving;
		NBTTagCompound nbt = creature.getEntityData();
		long tick = creature.ticksExisted;

		// Run checks on entities every 10 ticks (0.5 seconds) to save massive processing power
		if (tick % 10 == 0) {

			if (nbt.getBoolean("vampireFear")) {
				String playerStr = nbt.getString("vampirePlayer");
				EntityPlayer targetVampire = creature.worldObj.getPlayerEntityByName(playerStr);
				int fearTimer = nbt.getInteger("fearTimer");

				if (targetVampire == null || targetVampire.isDead) {
					cleanFearNBT(nbt, creature);
					return;
				}
				if (creature.getDistanceToEntity(targetVampire) > 16) {
					fearTimer -= 10;
					nbt.setInteger("fearTimer", fearTimer);
				}

				if (creature instanceof EntityVillager && WitcheryUtil.isKnockedOut((EntityVillager) creature)) {
					fearTimer = 0;
				}
				if (fearTimer <= 0 || WitcheryUtil.isEnslavedBy(targetVampire, creature)) {
					cleanFearNBT(nbt, creature);
				}
			} 
			// If not currently afraid, check if a terrifying vampire player is within its direct proximity
			else if (creature instanceof EntityAnimal || creature instanceof EntityVillager || creature instanceof EntityVillageGuard) {
				EntityPlayer closestPlayer = creature.worldObj.getClosestPlayerToEntity(creature, 16.0D);

				if (closestPlayer != null && !closestPlayer.isDead) {
					if (GeneralUtil.isVampire(closestPlayer) && (LegendsUtil.isVampireBeast(closestPlayer) || LegendsUtil.fangs(closestPlayer))) {

						if (creature instanceof EntityVillageGuard) {
							EntityVillageGuard guard = (EntityVillageGuard) creature;
							if (guard.canEntityBeSeen(closestPlayer) && !WitcheryUtil.isEnslavedBy(closestPlayer, guard)) {
								guard.setAttackTarget(closestPlayer);
								guard.setTarget(closestPlayer);
							}
						} else {
							if (creature instanceof EntityAnimal && creature instanceof EntityWolf) return;
							if (creature instanceof EntityVillager && WitcheryUtil.isKnockedOut((EntityVillager) creature)) return;

							if (!WitcheryUtil.isEnslavedBy(closestPlayer, creature)) {
								nbt.setBoolean("vampireFear", true);
								nbt.setString("vampirePlayer", closestPlayer.getCommandSenderName());
								nbt.setInteger("fearTimer", 100);

								if (!nbt.getBoolean("hasAvoidanceAI") && creature instanceof EntityCreature) {
									float speedOnPan = (float) ((creature instanceof EntityAnimal) ? 1.6D : 1.0D);
									float speedOnSprint = (float) ((creature instanceof EntityAnimal) ? 2.0D : 1.33D);
									creature.tasks.addTask(2, new EntityAIAvoidEntity((EntityCreature) creature, EntityPlayer.class, 16.0F, speedOnPan, speedOnSprint));
									nbt.setBoolean("hasAvoidanceAI", true);
								}
							}
						}
					}
				}

				// Staggered trigger to spawn hunter when player travels into a village while morphed as a beast
				if (creature instanceof EntityVillager && LegendsUtil.isVampireBeast(closestPlayer)) {
					if (tick % 20 == 0 && closestPlayer != null && !closestPlayer.getEntityData().getBoolean("hunterCooldown")
							&& SuspicionUtil.checkForSuspicionWitnesses(closestPlayer, 0) 
							&& GeneralUtil.getClosestVillage(closestPlayer, 128) != null) {
						WitcheryUtil.spawnHunter(closestPlayer, true);
						closestPlayer.getEntityData().setInteger("hunterTimer", 1200);
						closestPlayer.getEntityData().setBoolean("hunterCooldown", true);
					}
				}
			}
		}
	}

	private void cleanFearNBT(NBTTagCompound nbt, EntityLiving creature) {
		nbt.removeTag("vampireFear");
		nbt.removeTag("vampirePlayer");
		nbt.removeTag("fearTimer");
		nbt.removeTag("hasAvoidanceAI"); 
		GeneralUtil.removeAvoidanceTasks(creature);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
	public void onRightClickEmpty(PlayerInteractEvent event) {
		EntityPlayer player = event.entityPlayer;
		if (player == null) return;

		World world = player.worldObj;
		ItemStack held = player.getHeldItem();

		// Form matrix: mist/bat block dig; mist/bat/wolf block right-click use.
		// Exception: Witchery BAT must right-click to toggle exit (PacketSelectPlayerAbility).
		boolean denyDig = event.action == Action.LEFT_CLICK_BLOCK && LegendsUtil.blocksBlockBreak(player);
		boolean denyUse = (event.action == Action.RIGHT_CLICK_AIR || event.action == Action.RIGHT_CLICK_BLOCK)
				&& LegendsUtil.blocksItemUse(player);
		if (denyUse && LegendsUtil.isBat(player)) {
			ExtendedPlayer batEx = ExtendedPlayer.get(player);
			if (batEx != null && batEx.getSelectedVampirePower() == VampirePower.BAT) {
				denyUse = false;
			}
		}
		if (denyDig || denyUse) {
			if (MorphFormDebug.enabled()) {
				MorphFormDebug.onFormGate(player, denyDig ? "denyDig" : "denyUse");
			}
			if (LegendsUtil.isMist(player)) {
				player.addChatComponentMessage(new ChatComponentText("You're in mist form").setChatStyle(new ChatStyle().setBold(true).setItalic(true)));
			}
			event.setCanceled(true);
			event.setResult(Result.DENY);
			return;
		}

		if (event.action == Action.RIGHT_CLICK_AIR || event.action == Action.RIGHT_CLICK_BLOCK) {
			if (VampireRestoredAbilities.isHypnosisMasteryChanneling(player)) {
				// Held item: BLOCK then AIR in one click — only process AIR when holding.
				// Empty hand may only get BLOCK; debounce lives in tryToggleEnslavementFromUse.
				boolean skipHeldBlock = held != null && event.action != Action.RIGHT_CLICK_AIR;
				if (skipHeldBlock) {
					event.setCanceled(true);
					event.setResult(Result.DENY);
					return;
				}
				// Empty-hand AIR/BLOCK is often client-only once canceled here — C2S packet
				// so toggle works without looking at the entity (EntityInteract path).
				if (world.isRemote) {
					NBTTagCompound nbt = player.getEntityData();
					int now = player.ticksExisted;
					int last = nbt.getInteger("bvHypMasteryToggleTick");
					if (last == 0 || now - last < 0 || now - last >= 10) {
						nbt.setInteger("bvHypMasteryToggleTick", now == 0 ? 1 : now);
						StatBoostChanges.network.sendToServer(new PacketHypnosisToggle());
					}
				} else {
					HypnosisMasteryLogic.tryToggleEnslavementFromUse(player);
				}
				event.setCanceled(true);
				event.setResult(Result.DENY);
				return;
			}
			ExtendedPlayer playerEx = ExtendedPlayer.get(player);
			if (playerEx.isVampire() && !GeneralUtil.isInLight(player)) {
				VExtendedPlayer vPlayer = VExtendedPlayer.get(player);
				boolean isMesmerizeSelected = (playerEx.getSelectedVampirePower() == VampirePower.MESMERIZE);
				boolean canUseMesmerize = (VampireRestoredAbilities.hasHypnosisMastery(player) || LegacyHelper.hasLearnedPower(player, LegacyManager.getPowerFromName("hypnosis")) || playerEx.getVampireLevel() >= 8);

				if (playerEx.getSelectedVampirePower() == VampirePower.NONE && held != null && held.getItem() == Witchery.Items.CANE_SWORD) {
					ItemCaneSword cane = (ItemCaneSword) held.getItem();
					if (!cane.isDrawn(player) && !world.isRemote) {
						WitcheryUtil.useNecroStone2(world, player, held);
					}
				}

				if (player.worldObj.isRemote) {
					if (playerEx.getSelectedVampirePower() == VampirePower.DRINK && player.isSneaking() && (VampireRestoredAbilities.hasHypnosisMastery(player) || LegacyHelper.hasLearnedPower(player, LegacyManager.getPowerFromName("hypnosis")))) {
						// Holding an item fires RIGHT_CLICK_BLOCK then RIGHT_CLICK_AIR in one click â€” only
						// process AIR when holding something; empty hand may only get BLOCK.
						if (held != null && event.action != Action.RIGHT_CLICK_AIR) {
							return;
						}
						NBTTagCompound nbt = player.getEntityData();
						int now = player.ticksExisted;
						if (now == nbt.getInteger("bvWallClimbToggleTick")) {
							return;
						}
						nbt.setInteger("bvWallClimbToggleTick", now);

						boolean climb = vPlayer.getBoolean(PlayerKeys.WALL_CLIMB);
						boolean newClimb = !climb;
						String message = newClimb ? "on" : "off";
						player.addChatComponentMessage(new ChatComponentText("Wall climbing turned " + message)
								.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
						vPlayer.setBoolean(PlayerKeys.WALL_CLIMB, newClimb);
						vPlayer.sync();
					} else if (!player.isSneaking() && isMesmerizeSelected && canUseMesmerize) {
						if (player.isUsingItem() && event.action != Action.LEFT_CLICK_BLOCK) {
							return; 
						}
						// Empty-hand RIGHT_CLICK_BLOCK repeats every tick while the mouse is held â€”
						// one physical press must be one toggle (same idea as wall-climb debounce).
						if (held != null && event.action != Action.RIGHT_CLICK_AIR) {
							return;
						}
						NBTTagCompound hypnoNbt = player.getEntityData();
						int hypnoNow = player.ticksExisted;
						int lastHypno = hypnoNbt.getInteger("bvHypnoToggleTick");
						if (lastHypno != 0 && hypnoNow - lastHypno >= 0 && hypnoNow - lastHypno < 10) {
							return;
						}
						hypnoNbt.setInteger("bvHypnoToggleTick", hypnoNow == 0 ? 1 : hypnoNow);

						boolean currentHypno = vPlayer.getBoolean(PlayerKeys.HYPNOTIZING);
						boolean newHypnoState = !currentHypno;
						if (HypnosisDebug.enabled()) {
							HypnosisDebug.logToggle(player,
									"interact action=" + event.action + " held=" + (held != null),
									currentHypno, newHypnoState);
						}

						String message = newHypnoState ? "Your gaze deepens..." : "Your focus loosens...";
						player.addChatComponentMessage(new ChatComponentText(message)
								.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));

						if (newHypnoState) {
							WitcheryUtil.beginHypnosisChannel(player);
						} else {
							WitcheryUtil.endHypnosisChannel(player);
						}
					}
				}
			}
		}

		// Bind teleport spot: empty-hand punch same block 5 times (level 10).
		// Progress forgotten after 10s without another counted punch.
		// LEFT_CLICK_BLOCK repeats every tick while held — only count a new punch when the
		// player releases (gap > 2 ticks) or switches blocks, i.e. a real dig-start.
		if (event.action == Action.LEFT_CLICK_BLOCK && !player.worldObj.isRemote) {
			NBTTagCompound nbt = player.getEntityData();
			ItemStack equipped = player.getCurrentEquippedItem();
			int vampLevel = WitcheryUtil.getVampireLevel(player);
			if (equipped == null && vampLevel == 10) {
				long worldNow = player.worldObj.getTotalWorldTime();
				int tickNow = player.ticksExisted;
				// Drop legacy ticksExisted cooldown (survives relog after ticksExisted resets).
				if (nbt.hasKey("bvBindCooldownUntil")) {
					nbt.removeTag("bvBindCooldownUntil");
				}
				long coolUntil = nbt.getLong("bvBindCoolWorld");
				if (coolUntil > 0L && worldNow < coolUntil) {
					return;
				}

				int bx = event.x;
				int by = event.y;
				int bz = event.z;
				int lastClick = nbt.getInteger("bvLastClickTick");
				boolean sameDigBlock = nbt.getBoolean("bvDigActive")
						&& nbt.getInteger("bvDigX") == bx
						&& nbt.getInteger("bvDigY") == by
						&& nbt.getInteger("bvDigZ") == bz;
				boolean continuingHold = sameDigBlock && (tickNow - lastClick) <= 2;
				nbt.setInteger("bvLastClickTick", tickNow);
				if (continuingHold) {
					return;
				}

				nbt.setBoolean("bvDigActive", true);
				nbt.setInteger("bvDigX", bx);
				nbt.setInteger("bvDigY", by);
				nbt.setInteger("bvDigZ", bz);

				// 10s without a counted punch → forget progress
				final int BIND_FORGET_TICKS = 200;
				final int BIND_HITS = 5;
				long lastPunchWorld = nbt.getLong("bvBindLastPunchWorld");
				boolean sameBlock = nbt.getBoolean("bvBindHas")
						&& nbt.getInteger("bvBindX") == bx
						&& nbt.getInteger("bvBindY") == by
						&& nbt.getInteger("bvBindZ") == bz;
				boolean progressFresh = sameBlock && lastPunchWorld > 0L
						&& (worldNow - lastPunchWorld) <= BIND_FORGET_TICKS;
				int count = progressFresh ? (nbt.getInteger("bvBindCount") + 1) : 1;
				nbt.setBoolean("bvBindHas", true);
				nbt.setInteger("bvBindX", bx);
				nbt.setInteger("bvBindY", by);
				nbt.setInteger("bvBindZ", bz);
				nbt.setInteger("bvBindCount", count);
				nbt.setLong("bvBindLastPunchWorld", worldNow);

				if (count >= BIND_HITS) {
					nbt.setBoolean("bvBindHas", false);
					nbt.setInteger("bvBindCount", 0);
					nbt.removeTag("bvBindLastPunchWorld");
					nbt.setLong("bvBindCoolWorld", worldNow + 20L);
					VExtendedPlayer vPlayer = VExtendedPlayer.get(player);
					int slot = nbt.getInteger("bvNextTeleportSlot");
					if (slot != 2) {
						slot = 1;
					}
					int bindX = MathHelper.floor_double(player.posX);
					int bindY = MathHelper.floor_double(player.posY);
					int bindZ = MathHelper.floor_double(player.posZ);
					vPlayer.setTeleportSpot(slot, bindX, bindY, bindZ, player.dimension);
					nbt.setInteger("bvNextTeleportSlot", slot == 1 ? 2 : 1);
					boolean openSky = player.worldObj.canBlockSeeTheSky(bindX, bindY + 1, bindZ);
					if (slot == 2) {
						GeneralUtil.sendDebugMessage(player, new ChatComponentText("You bind the second point").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
					} else {
						GeneralUtil.sendDebugMessage(player, new ChatComponentText("You bind the first point").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
					}
					if (openSky) {
						player.addChatComponentMessage(new ChatComponentText("This is a risky spot to teleport later")
								.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)));
					}
					vPlayer.syncClient();
				}
			} else {
				nbt.setBoolean("bvBindHas", false);
				nbt.setInteger("bvBindCount", 0);
				nbt.setBoolean("bvDigActive", false);
				nbt.removeTag("bvBindLastPunchWorld");
			}
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onEntityInteractForm(EntityInteractEvent event) {
		EntityPlayer player = event.entityPlayer;
		if (player == null) return;
		if (VampireRestoredAbilities.isHypnosisMasteryChanneling(player)) {
			HypnosisMasteryLogic.tryToggleEnslavementFromUse(player);
			event.setCanceled(true);
			return;
		}
		if (LegendsUtil.blocksItemUse(player)) {
			if (LegendsUtil.isMist(player)) {
				player.addChatComponentMessage(new ChatComponentText("You're in mist form").setChatStyle(new ChatStyle().setBold(true).setItalic(true)));
			}
			event.setCanceled(true);
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onAttackEntityForm(AttackEntityEvent event) {
		EntityPlayer player = event.entityPlayer;
		if (player == null) return;
		if (LegendsUtil.blocksEntityAttack(player)) {
			event.setCanceled(true);
		}
	}

	/** While channeling, punch should not damage the thrall. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelAttackDuringHypnosisMastery(AttackEntityEvent event) {
		EntityPlayer player = event.entityPlayer;
		if (player == null) return;
		if (VampireRestoredAbilities.isHypnosisMasteryChanneling(player)) {
			event.setCanceled(true);
		}
	}

	/** After all cancel/cap handlers — arm setHealth guard for the coming damageEntity. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void markExpectedHealthDropFromCombat(LivingHurtEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (event.isCanceled() || event.ammount <= 0.0F) return;
		if (event.entity instanceof EntityPlayer) {
			LordColossalCombat.markExpectedHealthDrop((EntityPlayer) event.entity);
			return;
		}
		// Vampire Lord hit a mob → suppress that mob's heals for a short window.
		if (event.entity instanceof EntityLivingBase) {
			LordColossalCombat.markEngagementAntiHeal(
					(EntityLivingBase) event.entity,
					event.source,
					event.source != null ? event.source.getEntity() : null);
		}
	}

	@SubscribeEvent
	public void livingHurtVampireLordClothesCap(LivingHurtEvent event) {
		if (event.entity.worldObj.isRemote) {
			return;
		}
		if (!(event.entity instanceof EntityPlayer)) {
			return;
		}
		EntityPlayer player = (EntityPlayer) event.entity;
		if (!GeneralUtil.isVampire(player)) {
			return;
		}
		if (!StatBoostConfig.enableVampireLordDamageCap) {
			return;
		}
		boolean clothes = WitcheryUtil.hasVampireLordClothesCap(player);
		boolean shouldCap = DamageCalculator.shouldCapVampireLordIncoming(event.source);
		if (!clothes) {
			return;
		}
		if (!shouldCap) {
			return;
		}
		float capped = DamageCalculator.capDamage(event.ammount);
		float after = LordColossalCombat.applyIncomingBurst(player, capped);
		event.ammount = after;
	}

	/**
	 * Lord empty-hand melee vs colossal targets (vanilla path that skips DamageHelper).
	 * Abilities are handled in {@code DamageHelperColossalMixin}.
	 */
	@SubscribeEvent
	public void livingHurtLordColossalFist(LivingHurtEvent event) {
		if (event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityLivingBase)) return;
		if (!(event.source.getEntity() instanceof EntityPlayer)) return;
		EntityPlayer lord = (EntityPlayer) event.source.getEntity();
		if (lord.getHeldItem() != null) return;
		if (!LordColossalCombat.isLordCombatEligible(lord)) return;
		EntityLivingBase target = (EntityLivingBase) event.entity;
		if (target == lord) return;
		LordColossalCombat.tryApplyColossalBonus(lord, target, event.source);
	}

	/**
	 * Before vanilla/player melee {@code attackEntityFrom}: strip target i-frame timers
	 * so Robo Warrior / boss lockouts cannot void lord multi-hits.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void attackEntityClearIframesForLord(AttackEntityEvent event) {
		if (event.entityPlayer == null || event.target == null) return;
		if (event.entityPlayer.worldObj == null || event.entityPlayer.worldObj.isRemote) return;
		LordColossalCombat.clearBossIframesIfLordAttacker(event.entityPlayer, event.target);
	}

	/** Snapshot lord motion before hits that may apply raw velocity knockback. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void livingAttackSnapshotLordMotion(LivingAttackEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		LordKnockback.snapshotMotion((EntityPlayer) event.entity);
	}

	/** Restore lord pre-hit motion after LivingHurt (covers OreSpawn-style motion* launches). */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void livingHurtRestoreLordMotion(LivingHurtEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		LordKnockback.restoreMotion((EntityPlayer) event.entity);
	}

	/** Nested Vampire Lords cannot be chipped by leftover mob swings (stakes still allowed). */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelAttackOnNestingLord(LivingAttackEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) event.entity;
		if (!DaywalkerControl.isVampireLord(player)) return;
		if (!CoffinSleepUtil.isInCoffin(player)) return;
		Entity src = event.source != null ? event.source.getEntity() : null;
		if (src instanceof EntityPlayer && CoffinSleepUtil.isHorrorStakeWeapon((EntityPlayer) src)) {
			return; // HorrorCommonEventHandler.onHit stake / wooden sword
		}
		event.setCanceled(true);
	}

	/**
	 * Vampire Lord: immune to non-sun fire (Queen burn, lava, Witchery VampireFire
	 * fire-resist bypass) except overworld daytime — same gate as bat form.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelFireOnLord(LivingAttackEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		if (!DamageCalculator.isNonSunFireDamage(event.source)) return;
		EntityPlayer player = (EntityPlayer) event.entity;
		boolean immune = VampireSunRules.lordFireImmune(player);
		if (!immune) return;
		event.setCanceled(true);
		player.extinguish();
	}

	/**
	 * Hard death-save invuln: cancel all incoming attacks until the window ends.
	 * Needed because OreSpawn Queen lands a second hit the same tick with hrt still 40.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelDuringDeathSaveInvuln(LivingAttackEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) event.entity;
		if (!LordColossalCombat.isDeathSaveInvulnerable(player)) return;
		event.setCanceled(true);
		player.hurtTime = 0;
		player.maxHurtTime = 0;
		player.extinguish();
	}

	/** Same-tick Queen combo may already be past LivingAttack when death-save grants invuln. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelHurtDuringDeathSaveInvuln(LivingHurtEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) event.entity;
		if (!LordColossalCombat.isDeathSaveInvulnerable(player)) return;
		event.ammount = 0.0F;
		event.setCanceled(true);
		player.hurtTime = 0;
		player.maxHurtTime = 0;
		player.extinguish();
	}

	/** Hypnosis Mastery colossal interrupt: short player invuln after successful focus. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelDuringHypnosisBossInvuln(LivingAttackEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) event.entity;
		if (!HypnosisMasteryLogic.isBossInterruptInvulnerable(player)) return;
		event.setCanceled(true);
		player.hurtTime = 0;
		player.maxHurtTime = 0;
		player.extinguish();
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelHurtDuringHypnosisBossInvuln(LivingHurtEvent event) {
		if (event.entity == null || event.entity.worldObj == null || event.entity.worldObj.isRemote) return;
		if (!(event.entity instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) event.entity;
		if (!HypnosisMasteryLogic.isBossInterruptInvulnerable(player)) return;
		event.ammount = 0.0F;
		event.setCanceled(true);
		player.hurtTime = 0;
		player.maxHurtTime = 0;
		player.extinguish();
	}

	@SubscribeEvent
	public void livingAttackEvent(LivingAttackEvent event) {
		if (!event.entity.worldObj.isRemote) {
			if (event.entity instanceof EntityPlayer && event.source.getEntity() != null) {
				EntityPlayer player = (EntityPlayer) event.entity;
				NBTTagCompound nbt = player.getEntityData();
				nbt.setInteger("isInCombat", 1);
				nbt.setInteger("isInCombatTimer", CombatTimer);

				// Interrupt hypnosis channel if hit while staring
				VExtendedPlayer vPlayer = VExtendedPlayer.get(player);
				if (vPlayer != null && vPlayer.getBoolean(PlayerKeys.HYPNOTIZING)) {
					WitcheryUtil.endHypnosisChannel(player);
					Entity attacker = event.source.getEntity();
					if (attacker instanceof EntityCreature) {
						WitcheryUtil.resetHypnosisAttempts((EntityCreature) attacker);
					}
				}

				if (event.source.getSourceOfDamage() instanceof EntityBolt && event.source.getEntity() instanceof EntityWitchHunter) {
					if (!event.source.isDamageAbsolute()) {
						ExtendedPlayer playerEx = ExtendedPlayer.get(player);
						if (playerEx != null && playerEx.getVampireLevel() > 0) {
							float base = 15.0F;
							if (LegendsUtil.isVampireBeast(player)) base = 13.0F;
							float exactDamage = base + player.worldObj.rand.nextFloat() * 3.0F;

							player.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 1));
							if (event.source.getSourceOfDamage().isBurning()) {
								player.setFire(5); 
							}

							DamageSource trueDamage = new net.minecraft.util.EntityDamageSourceIndirect("arrow", event.source.getSourceOfDamage(), event.source.getEntity())
									.setDamageBypassesArmor()
									.setDamageIsAbsolute();

							event.setCanceled(true);
							player.attackEntityFrom(trueDamage, exactDamage);
							return; 
						}
					}
				}
			} else if (event.source.getEntity() instanceof EntityPlayer && event.entity != null) {
				EntityPlayer player = (EntityPlayer) event.source.getEntity();
				NBTTagCompound nbt = player.getEntityData();
				nbt.setInteger("isInCombat", 1);
				nbt.setInteger("isInCombatTimer", CombatTimer);

				if (LegacyHelper.getLegacyClass(player) == LegacyRegistry.vampire) {
					if (event.entity instanceof EntityCreature) {
						EntityCreature mob = (EntityCreature) event.entity;
						WitcheryUtil.removeEnslaver(mob);
						if (!MorphHelper.isVampireBeast(player)) {
							NBTTagCompound nbtMob = mob.getEntityData();
							if (!nbtMob.getBoolean("angry")) {
								if (mob instanceof EntityMob) GeneralUtil.restoreGeneralTargetTasks((EntityMob) mob);
								if (mob.getAttackTarget() != player) {
									mob.setRevengeTarget(player);
									mob.setTarget(player);
									mob.setAttackTarget(mob);
								}
								nbtMob.setBoolean("angry", true);
							}
							nbtMob.setInteger("forgetVampireTimer", 141);
							nbtMob.setString("vampirePlayer", player.getCommandSenderName());
						} else if (MorphHelper.isVampireBeast(player) && !(mob instanceof EntityWitchHunter)) {
							mob.getEntityData().setBoolean("vampireFear", true);
							mob.getEntityData().setString("vampirePlayer", player.getCommandSenderName());
							mob.getEntityData().setInteger("fearTimer", 100);
						}
					}
				}
			}
		}
	}

	@SubscribeEvent
	public void vampireSleep(PlayerSleepInBedEvent event) {
		if (!event.entityPlayer.worldObj.isRemote) {
			EntityPlayer player = event.entityPlayer;
			ExtendedPlayer playerEx = ExtendedPlayer.get(player);
			VExtendedPlayer vPlayer = VExtendedPlayer.get(player);
			if (vPlayer != null) {
				vPlayer.setInteger(PlayerKeys.SLEEP_START, (int) player.worldObj.getWorldTime());
				vPlayer.syncClient();
			}

			if (playerEx != null && playerEx.isVampire()) {
				Block bed = player.worldObj.getBlock(event.x, event.y, event.z);
				if (!CoffinSleepUtil.isAnyModCoffin(bed)) {
					event.result = EntityPlayer.EnumStatus.OTHER_PROBLEM;
					player.addChatComponentMessage(new ChatComponentText("Vampires must rest in a coffin.")
							.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED).setItalic(true)));
					return;
				}

				// Lords skip vanilla NOT_SAFE (nearby monsters); suspicion can still deny.
				if (DaywalkerControl.isVampireLord(player)) {
					event.result = EntityPlayer.EnumStatus.OK;
				}

				int suspicion = SuspicionUtil.getSuspicion(player);
				SuspicionUtil.checkForSuspicionWitnesses(player, 1500, 128);

				if (suspicion >= 5100) {
					event.result = EntityPlayer.EnumStatus.OTHER_PROBLEM;
					WitcheryUtil.spawnHunter(player, true);
					player.addChatComponentMessage(new ChatComponentText("Hunters found you while sleeping")
							.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED).setBold(true).setItalic(true)));
				}
			}
		}
	}

	/**
	 * While nested: only left/right-click on a Legends coffin block is allowed
	 * (lid open/close). Everything else is canceled.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelInteractInCoffin(PlayerInteractEvent event) {
		if (event.entityPlayer == null || event.entityPlayer.worldObj == null) return;
		if (!Loader.isModLoaded("legends")) return;
		if (!CoffinSleepUtil.isInCoffin(event.entityPlayer)) return;

		if (event.action == Action.RIGHT_CLICK_BLOCK || event.action == Action.LEFT_CLICK_BLOCK) {
			Block block = event.world.getBlock(event.x, event.y, event.z);
			if (CoffinSleepUtil.isLegendsCoffinBlock(block)) {
				return; // allow coffin interact / punch target
			}
		}
		event.setCanceled(true);
		event.setResult(Result.DENY);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelEntityInteractInCoffin(EntityInteractEvent event) {
		if (event.entityPlayer == null) return;
		if (!Loader.isModLoaded("legends")) return;
		if (CoffinSleepUtil.isInCoffin(event.entityPlayer)) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelAttackInCoffin(AttackEntityEvent event) {
		if (event.entityPlayer == null) return;
		if (!Loader.isModLoaded("legends")) return;
		if (CoffinSleepUtil.isInCoffin(event.entityPlayer)) {
			event.setCanceled(true);
		}
	}

	/** Nested players must not mine (including the coffin block itself). */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void cancelBreakSpeedInCoffin(PlayerEvent.BreakSpeed event) {
		if (event.entityPlayer == null) return;
		if (!Loader.isModLoaded("legends")) return;
		if (CoffinSleepUtil.isInCoffin(event.entityPlayer)) {
			event.setCanceled(true);
			event.newSpeed = 0.0F;
		}
	}

	public static int lastSleepSkipDay = 0;
	public static int lastSleepSkipAmount = 0; 

	public static void setSleepSkipAmount(Integer amount) {
		lastSleepSkipAmount = amount;
	}

	@SubscribeEvent
	public void wakeUpPlayer(PlayerWakeUpEvent event) {
		if (!event.entity.worldObj.isRemote && event.setSpawn) {
			EntityPlayer player = event.entityPlayer;
			VExtendedPlayer vPlayer = VExtendedPlayer.get(player);

			long timeBeforeSleep = vPlayer.getInteger(PlayerKeys.SLEEP_START);
			long jump = 0;
			long sleepTime = timeBeforeSleep % 24000L;

			if (sleepTime >= 0 && sleepTime < 13000) {
				jump = 13000 - sleepTime;
			} else if (sleepTime >= 13000 && sleepTime < 24000) {
				jump = 24000 - sleepTime;
			}

			GeneralUtil.sendDebugMessage(player, "while sleeping, you skipped ticks: " + jump);

			if (!event.updateWorld) {
				lastSleepSkipDay = (int)(event.entity.worldObj.getTotalWorldTime() / 24000L);
				lastSleepSkipAmount = (int) jump;

				ExtendedPlayer playerEx = ExtendedPlayer.get(player);
				if (playerEx.isVampire()) {
					WitcheryUtil.decreaseBloodToCap(player, 0, .3F, .3F);
					if (player.worldObj.isDaytime()) {
						Witchery.packetPipeline.sendTo((IMessage) new PacketSound(SoundEffect.WITCHERY_MOB_WOLFMAN_HOWL, (Entity) player, .5F, .3F), player);
						int suspicion = SuspicionUtil.getSuspicion(player);
						SuspicionUtil.checkForSuspicionWitnesses(player, 1500, 128);
						SuspicionUtil.increaseSuspicion(player, 300);
						player.addPotionEffect(new PotionEffect(Potion.regeneration.id, 600, 1));

						if (suspicion < 5100 && suspicion >= 4000) {
							player.addChatComponentMessage(new ChatComponentText("The mortals suspect a vampire walks among them").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED).setItalic(true).setBold(true)));
						} else if (suspicion < 4000 && suspicion >= 3000) {
							player.addChatComponentMessage(new ChatComponentText("You can smell their fear").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED).setItalic(true).setBold(true)));
						} else if (suspicion < 3000 && suspicion >= 1500) {
							player.addChatComponentMessage(new ChatComponentText("There have been rumors about blood-draining...").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED).setItalic(true).setBold(true)));
						} else if (suspicion < 1500 && suspicion >= 0) {
							player.addChatComponentMessage(new ChatComponentText("The nearby mortals find no trace of your true nature").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED).setItalic(true).setBold(true)));
						}
					}
				}
			}
		}
	}

	@SubscribeEvent
	public void onPlayerCloneEvent(PlayerEvent.Clone event) {
		NBTTagCompound oldPlayerNBT = new NBTTagCompound();
		VExtendedPlayer oldPlayerEx = VExtendedPlayer.get(event.original);
		boolean oldHypno = oldPlayerEx != null && oldPlayerEx.getBoolean(PlayerKeys.HYPNOTIZING);
		if (oldPlayerEx != null) {
			oldPlayerEx.saveNBTData(oldPlayerNBT);
			VExtendedPlayer newPlayerEx = VExtendedPlayer.get(event.entityPlayer);
			if (newPlayerEx != null) {
				newPlayerEx.loadNBTData(oldPlayerNBT);
			}
		}
		if (HypnosisDebug.enabled()) {
			HypnosisDebug.log(event.entityPlayer, "CLONE",
					"wasDeath=" + event.wasDeath + " oldHypno=" + oldHypno
							+ " newHypno=" + (VExtendedPlayer.get(event.entityPlayer) != null
							&& VExtendedPlayer.get(event.entityPlayer).getBoolean(PlayerKeys.HYPNOTIZING)));
		}
	}

	@SubscribeEvent
	public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
		if (!HypnosisDebug.enabled() || event.player == null) return;
		HypnosisDebug.logDimension(event.player, "changed", event.fromDim, event.toDim);
		VExtendedPlayer props = VExtendedPlayer.get(event.player);
		if (props != null) {
			HypnosisDebug.log(event.player, "DIM-STATE", "afterChange hypno=" + props.getBoolean(PlayerKeys.HYPNOTIZING));
		}
	}

	@SubscribeEvent
	public void onEntityConstructing(EntityEvent.EntityConstructing event) {
		if (event.entity instanceof EntityPlayer && VExtendedPlayer.get((EntityPlayer) event.entity) == null) {
			VExtendedPlayer.register((EntityPlayer) event.entity);
		} else if (event.entity instanceof EntityVillager && VExtendedVillager.get((EntityVillager) event.entity) == null) {
			VExtendedVillager.register((EntityVillager) event.entity);
		} 
	}

	@SubscribeEvent
	public void onEntityJoinWorld(EntityJoinWorldEvent event) {
		if (!event.entity.worldObj.isRemote && event.entity instanceof EntityPlayer) {
			EntityPlayer player = (EntityPlayer) event.entity;
			VExtendedPlayer props = VExtendedPlayer.get(player);

			if (props != null) {
				if (HypnosisDebug.enabled()) {
					HypnosisDebug.log(player, "JOIN", "syncClient outgoing hypno=" + props.getBoolean(PlayerKeys.HYPNOTIZING));
				}
				props.syncClient();
				for (Object obj : event.world.playerEntities) {
					EntityPlayer otherPlayer = (EntityPlayer) obj;

					if (otherPlayer != player) {
						StatBoostChanges.network.sendTo(new VExtendedPlayerPacket(player, props), (EntityPlayerMP) otherPlayer);
						VExtendedPlayer otherProps = VExtendedPlayer.get(otherPlayer);
						if (otherProps != null) {
							StatBoostChanges.network.sendTo(new VExtendedPlayerPacket(otherPlayer, otherProps), (EntityPlayerMP) player);
						}
					}
				}
			}
		}
		if (!event.world.isRemote && event.entity instanceof EntityVillager) { 
			EntityVillager villager = (EntityVillager) event.entity;
			VExtendedVillager props = VExtendedVillager.get(villager);
			if (props != null) {
				props.syncClient(); 
			}
		}
	}

	@SubscribeEvent
	public void thrallBlockControllerTarget(LivingSetAttackTargetEvent event) {
		if (event.entity.worldObj.isRemote || !(event.entity instanceof EntityLiving)) return;
		EntityLiving mob = (EntityLiving) event.entity;
		if (!WitcheryUtil.isThralled(mob)) return;

		EntityPlayer controller = WitcheryUtil.getThrallController(mob);
		if (controller == null) return;

		if (event.target == controller
				|| (event.target instanceof EntityLiving && WitcheryUtil.isThralledBy((EntityLiving) event.target, controller))) {
			mob.setAttackTarget(null);
			mob.setRevengeTarget(null);
			if (mob instanceof EntityCreature) {
				((EntityCreature) mob).setTarget(null);
			}
			WitcheryUtil.tickThrallAI(mob);
		}
	}

	@SubscribeEvent
	public void hunterChangeTarget(LivingSetAttackTargetEvent event) {
		if (!event.entity.worldObj.isRemote && (event.entity instanceof EntityWitchHunter || event.entity instanceof EntityVillageGuard)) {
			if (event.target instanceof EntityPlayer) {
				if (GeneralUtil.isVampire((EntityPlayer) event.target)) {
					EntityLiving entity = (EntityLiving) event.entity;
					EntityPlayer player = (EntityPlayer) event.target;
					NBTTagCompound nbt = entity.getEntityData();
					int timer = nbt.getInteger("forgetVampireTimer");
					if ((MorphHelper.isMorphed(player) && !MorphHelper.isVampireBeast(player)) && timer == 0) {
						nbt.removeTag("forgetVampireTimer");
						entity.setAttackTarget(null);
					} else {
						nbt.setInteger("forgetVampireTimer", 141);
					}
				}
			}
		}
	}

	@SubscribeEvent
	public void batBlindForgetTarget(LivingSetAttackTargetEvent event) {
		if (event.entity.worldObj.isRemote || !(event.entity instanceof EntityLiving)) return;
		if (!(event.target instanceof EntityPlayer)) return;

		EntityPlayer player = (EntityPlayer) event.target;
		EntityLiving living = (EntityLiving) event.entity;
		NBTTagCompound nbt = living.getEntityData();
		if (nbt.getInteger(GeneralUtil.BAT_BLIND_FORGET) > 0 || GeneralUtil.hasBatBlindStealth(player)) {
			living.setAttackTarget(null);
			living.setRevengeTarget(null);
			if (living instanceof EntityCreature) {
				((EntityCreature) living).setTarget(null);
			}
			if (living.getNavigator() != null) {
				living.getNavigator().clearPathEntity();
			}
		}
	}

	/** Clear aggro when vampire ignore policy applies (normal mobs / lord vs bosses). */
	@SubscribeEvent
	public void vampireHostilityClearTarget(LivingSetAttackTargetEvent event) {
		if (event.entity.worldObj.isRemote || !(event.entity instanceof EntityLiving)) return;
		if (!(event.target instanceof EntityPlayer)) return;

		EntityLiving living = (EntityLiving) event.entity;
		EntityPlayer player = (EntityPlayer) event.target;
		if (!VampireHostility.shouldIgnoreAttacker(living, player)) return;

		living.setAttackTarget(null);
		living.setRevengeTarget(null);
		if (living instanceof EntityCreature) {
			((EntityCreature) living).setTarget(null);
		}
		if (living.getNavigator() != null) {
			living.getNavigator().clearPathEntity();
		}
		if (living instanceof EntityCreeper) {
			((EntityCreeper) living).setCreeperState(-1);
		}
	}

	@SubscribeEvent
	public void onLivingDeath(LivingDeathEvent event) {
		EntityLivingBase living = event.entityLiving;
		if (living != null) {
			LordColossalCombat.clearEngagementAntiHeal(living);
		}
		Entity attacker = event.source != null ? event.source.getEntity() : null;
		if (!(attacker instanceof EntityPlayer)) return;
		EntityPlayer player = (EntityPlayer) attacker;
		if (player.worldObj == null || player.worldObj.isRemote) return;
		if (!(living instanceof EntityVillager)) return;
		if (!GeneralUtil.isVampire(player)) return;
		WitcheryUtil.tryGrantVillagerKillRewards(player, (EntityVillager) living);
	}
}
