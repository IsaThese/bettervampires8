package com.mrsand.StatBoostChanges.common.handlers;

import java.lang.reflect.Method;
import java.util.List;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;
import com.mrsand.StatBoostChanges.common.management.PlayerKeys;
import com.mrsand.StatBoostChanges.common.management.VExtendedPlayer;
import com.mrsand.StatBoostChanges.util.VampireForestGrowth;
import com.mrsand.StatBoostChanges.util.WitcheryUtil;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.items.wands.ItemWandCasting;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketMiscEvent;
import thaumcraft.common.lib.research.PlayerKnowledge;

/**
 * Vampire Lord overwrite of stock {@code WarpEvents.checkWarpEvent}.
 *
 * <p>Stock TC 4.2.3.5 formula (CFR decompile of {@code thaumcraft.common.lib.WarpEvents}):
 * <ol>
 *   <li>{@code warp = getWarpTotal} (perm+sticky+temp)</li>
 *   <li>{@code actualwarp = perm + sticky} (research gates; temp/gear excluded)</li>
 *   <li>{@code warpCounter}; chance {@code nextInt(100) <= sqrt(counter)}</li>
 *   <li>On fire: {@code warp = min(100,(2*warp+counter)/3)}; decay counter by
 *       {@code max(5, sqrt(counter)*2)}; {@code eff = nextInt(warp)} (+ fortress mask soften)</li>
 *   <li>Cascading {@code eff} bands (dead 5–8, 73–75, 85–88); research via {@code actualwarp}
 *       (&gt;10 @BATHSALTS, &gt;25 ELDRITCHMINOR, &gt;50 ELDRITCHMAJOR)</li>
 *   <li><b>Always</b> {@code addWarpTemp(-1)} + sync (hit or miss)</li>
 * </ol>
 *
 * <p>Stock has no darkness cycle. Lords replace the {@code eff} table with path pools:
 * sticky/perm (2-stage follow→spread arc) overrides temp; temp-only uses a 4-outcome pool.
 *
 * <p>Stock {@code eff} reference bands (for comments / future remap):
 * 1–4 research, 17–20 Thaumarhia, 25–28 “following”, 29–32 mist+1 guardian,
 * 61–64 “watching”, 76 sticky−1 clarity, 93–99 mist+guardians.
 */
public final class VampireLordWarpEvents {

	private static final String CHAT_PREFIX = "\u00a75\u00a7o";
	private static final int BLOOD_RESTORE = 460;
	private static final int BLOOD_RESTORE_PERM = 700;
	private static final int GUARDIAN_THRALL_TICKS = 20 * 60 * 60; // 1 hour

	/** Legacy entityData keys — migrated into {@link VExtendedPlayer}. */
	private static final String LEGACY_DARK_STAGE = "bvWarpDarkStage";
	private static final String LEGACY_DARK_CYCLED = "bvWarpDarkCycled";

	private static final int OUT_NOURISHED = 0;
	private static final int OUT_BLOOD = 1;
	private static final int OUT_WHISPER = 2;
	private static final int OUT_HASTE = 3;
	private static final int OUT_DARK_0 = 4; // recognizes (debug-only; not in arc)
	private static final int OUT_DARK_1 = 5; // follow — arc stage 0
	private static final int OUT_DARK_2 = 6; // spread — arc stage 1
	private static final int OUT_DARK_3 = 7; // settles (debug-only; not in arc)
	private static final int OUT_FOG = 8;
	private static final int OUT_BLOOD_PERM = 9;
	/** Darkness arc: follow → spread, then cycled. */
	private static final int DARK_ARC_LAST = 1;

	private static Method grantResearchMethod;

	private VampireLordWarpEvents() {}

	/**
	 * Lord-only body that replaces stock {@code WarpEvents.checkWarpEvent}.
	 * Mirrors TC chance/counter/temp−1; outcomes use BV path pools instead of {@code eff} bands.
	 */
	public static void checkWarpEvent(EntityPlayer player) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
		if (!(player instanceof EntityPlayerMP)) return;
		if (!DaywalkerControl.isVampireLord(player)) return;

		PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
		String name = player.getCommandSenderName();
		int warp = knowledge.getWarpTotal(name);
		int actualwarp = knowledge.getWarpPerm(name) + knowledge.getWarpSticky(name);
		int perm = knowledge.getWarpPerm(name);
		int sticky = knowledge.getWarpSticky(name);
		int temp = knowledge.getWarpTemp(name);
		int warpCounter = knowledge.getWarpCounter(name);

		// /thaumcraft warp add skips setWarpCounter; match Thaumcraft.addWarpToPlayer.
		if (warp > 0 && warpCounter < warp) {
			warpCounter = warp;
			knowledge.setWarpCounter(name, warpCounter);
		}

		int gear = getWarpFromGearSafe(player);

		if (warpCounter > 0 && (warp + gear) > 0) {
			boolean force = com.mrsand.StatBoostChanges.StatBoostConfig.vampireLordWarpForceProc;
			int r = player.worldObj.rand.nextInt(100);
			if (force || (double) r <= Math.sqrt(warpCounter)) {
				// Stock rewrites severity budget then decays counter (eff unused for lords).
				warpCounter = (int) (warpCounter - Math.max(5.0D, Math.sqrt(warpCounter) * 2.0D));
				knowledge.setWarpCounter(name, Math.max(0, warpCounter));

				try {
					PacketHandler.INSTANCE.sendTo(new PacketMiscEvent((short) 0), (EntityPlayerMP) player);
				} catch (Throwable ignored) {
				}

				pickAndApply(player, perm, sticky, temp);
				tryResearchGates(player, actualwarp);
			}
		}

		// Stock: always decay temp, even on miss.
		knowledge.addWarpTemp(name, -1);
		PacketHandler.INSTANCE.sendTo(
				new thaumcraft.common.lib.network.playerdata.PacketSyncWarp(player, (byte) 2),
				(EntityPlayerMP) player);
	}

	/**
	 * Config-interval driver called from {@code EventHandlerEntity} mixin for lords.
	 * Interval {@code 0} disables. Respects Warp Ward / wuss like stock.
	 */
	public static void tickLordWarpFromTcDriver(EntityPlayer player) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
		if (!(player instanceof EntityPlayerMP)) return;
		if (!DaywalkerControl.isVampireLord(player)) return;
		int interval = com.mrsand.StatBoostChanges.StatBoostConfig.vampireLordWarpCheckIntervalTicks;
		if (interval <= 0) return;
		try {
			if (thaumcraft.common.config.Config.wuss) return;
			int wardId = thaumcraft.common.config.Config.potionWarpWardID;
			if (wardId > 0 && player.isPotionActive(wardId)) return;
		} catch (Throwable ignored) {
		}
		if (player.ticksExisted <= 0 || player.ticksExisted % interval != 0) return;

		NBTTagCompound ed = player.getEntityData();
		int lastFire = ed.getInteger("bvWarpLastFireTick");
		boolean duplicateTick = lastFire == player.ticksExisted;
		ed.setInteger("bvWarpLastFireTick", player.ticksExisted);
		if (duplicateTick) return;
		checkWarpEvent(player);
	}

	/** Debug: force a remapped intrigue effect by name (bypasses warp counter chance). */
	public static boolean forceEffect(EntityPlayer player, String effectId) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return false;
		Integer outcome = effectOutcomeId(effectId);
		if (outcome == null) return false;
		String name = player.getCommandSenderName();
		PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
		int sticky = knowledge.getWarpSticky(name);
		applyOutcome(player, outcome.intValue(), sticky);
		return true;
	}

	/** Debug: sample the pool appropriate to current warp / cycle state. */
	public static void forceRandom(EntityPlayer player) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
		String name = player.getCommandSenderName();
		PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
		pickAndApply(player, knowledge.getWarpPerm(name), knowledge.getWarpSticky(name),
				knowledge.getWarpTemp(name));
	}

	public static int getWarpFromGear(EntityPlayer player) {
		return getWarpFromGearSafe(player);
	}

	public static int getDarkStage(EntityPlayer player) {
		migrateLegacyDarkNbt(player);
		VExtendedPlayer props = VExtendedPlayer.get(player);
		if (props != null) {
			return props.getInteger(PlayerKeys.WARP_DARK_STAGE);
		}
		return player.getEntityData().getInteger(LEGACY_DARK_STAGE);
	}

	public static boolean hasDarkCycled(EntityPlayer player) {
		migrateLegacyDarkNbt(player);
		VExtendedPlayer props = VExtendedPlayer.get(player);
		if (props != null) {
			return props.getBoolean(PlayerKeys.WARP_DARK_CYCLED);
		}
		return player.getEntityData().getBoolean(LEGACY_DARK_CYCLED);
	}

	/** Clears darkness arc so the next sticky/perm events replay follow→spread. */
	public static void resetDarkProgress(EntityPlayer player) {
		setDarkStage(player, 0);
		setDarkCycled(player, false);
	}

	private static void setDarkStage(EntityPlayer player, int stage) {
		VExtendedPlayer props = VExtendedPlayer.get(player);
		if (props != null) {
			props.setInteger(PlayerKeys.WARP_DARK_STAGE, stage);
		} else {
			player.getEntityData().setInteger(LEGACY_DARK_STAGE, stage);
		}
	}

	private static void setDarkCycled(EntityPlayer player, boolean cycled) {
		VExtendedPlayer props = VExtendedPlayer.get(player);
		if (props != null) {
			props.setBoolean(PlayerKeys.WARP_DARK_CYCLED, cycled);
		} else {
			player.getEntityData().setBoolean(LEGACY_DARK_CYCLED, cycled);
		}
	}

	/** One-time migrate from ephemeral entityData into durable VExtendedPlayer. */
	private static void migrateLegacyDarkNbt(EntityPlayer player) {
		VExtendedPlayer props = VExtendedPlayer.get(player);
		if (props == null) return;
		NBTTagCompound ed = player.getEntityData();
		if (ed.hasKey(LEGACY_DARK_STAGE) || ed.hasKey(LEGACY_DARK_CYCLED)) {
			if (!props.getData().hasKey(VExtendedPlayer.NBT_PREFIX + PlayerKeys.WARP_DARK_STAGE.name())) {
				props.setInteger(PlayerKeys.WARP_DARK_STAGE, ed.getInteger(LEGACY_DARK_STAGE));
			}
			if (!props.getData().hasKey(VExtendedPlayer.NBT_PREFIX + PlayerKeys.WARP_DARK_CYCLED.name())) {
				props.setBoolean(PlayerKeys.WARP_DARK_CYCLED, ed.getBoolean(LEGACY_DARK_CYCLED));
			}
			ed.removeTag(LEGACY_DARK_STAGE);
			ed.removeTag(LEGACY_DARK_CYCLED);
		}
	}

	/** Named effect ids for /bvwarptest effect. */
	public static Integer effectOutcomeId(String effectId) {
		if (effectId == null) return null;
		String id = effectId.toLowerCase();
		if ("nourished".equals(id)) return Integer.valueOf(OUT_NOURISHED);
		if ("blood".equals(id)) return Integer.valueOf(OUT_BLOOD);
		if ("bloodperm".equals(id) || "blood700".equals(id)) return Integer.valueOf(OUT_BLOOD_PERM);
		if ("whisper".equals(id) || "research".equals(id)) return Integer.valueOf(OUT_WHISPER);
		if ("haste".equals(id) || "fastness".equals(id)) return Integer.valueOf(OUT_HASTE);
		if ("recognize".equals(id)) return Integer.valueOf(OUT_DARK_0);
		if ("follow".equals(id)) return Integer.valueOf(OUT_DARK_1);
		if ("spread".equals(id)) return Integer.valueOf(OUT_DARK_2);
		if ("settle".equals(id)) return Integer.valueOf(OUT_DARK_3);
		if ("fog".equals(id)) return Integer.valueOf(OUT_FOG);
		return null;
	}

	public static String[] effectIds() {
		return new String[] {
				"nourished", "blood", "bloodperm", "whisper", "haste",
				"recognize", "follow", "spread", "settle", "fog"
		};
	}

	static void pickAndApply(EntityPlayer player, int perm, int sticky, int temp) {
		// Permanent or sticky overrides temp.
		if (perm >= 1 || sticky > 0) {
			applyStickyPermPath(player, perm, sticky);
			return;
		}
		if (temp > 0) {
			applyTempPool(player);
			return;
		}
	}

	private static void applyTempPool(EntityPlayer player) {
		int pick = player.worldObj.rand.nextInt(4);
		int outcome = pick == 0 ? OUT_NOURISHED : (pick == 1 ? OUT_BLOOD : (pick == 2 ? OUT_WHISPER : OUT_HASTE));
		applyOutcome(player, outcome, 0);
	}

	private static void applyStickyPermPath(EntityPlayer player, int perm, int sticky) {
		boolean cycled = hasDarkCycled(player);
		int stage = getDarkStage(player);
		if (stage < 0 || stage > DARK_ARC_LAST) stage = 0;

		if (stage > 0) {
			advanceDarkStage(player, stage, sticky);
			return;
		}

		if (!cycled) {
			advanceDarkStage(player, stage, sticky);
			return;
		}

		if (perm >= 1) {
			int pick = player.worldObj.rand.nextInt(3);
			if (pick == 0) {
				advanceDarkStage(player, 0, sticky);
			} else if (pick == 1) {
				applyOutcome(player, OUT_FOG, sticky);
			} else {
				applyOutcome(player, OUT_BLOOD_PERM, sticky);
			}
		} else {
			advanceDarkStage(player, 0, sticky);
		}
	}

	private static void advanceDarkStage(EntityPlayer player, int stage, int sticky) {
		int outcome = stage <= 0 ? OUT_DARK_1 : OUT_DARK_2;
		applyOutcome(player, outcome, sticky);
		if (stage >= DARK_ARC_LAST) {
			setDarkCycled(player, true);
			setDarkStage(player, 0);
		} else {
			setDarkStage(player, stage + 1);
		}
	}

	/** Stock research gates keyed off actualwarp (= perm+sticky). */
	private static void tryResearchGates(EntityPlayer player, int actualwarp) {
		try {
			String name = player.getCommandSenderName();
			if (actualwarp > 10
					&& !ThaumcraftApiHelper.isResearchComplete(name, "BATHSALTS")
					&& !ThaumcraftApiHelper.isResearchComplete(name, "@BATHSALTS")) {
				player.addChatMessage(new ChatComponentText(
						CHAT_PREFIX + StatCollector.translateToLocal("warp.text.8")));
				PacketHandler.INSTANCE.sendTo(
						new thaumcraft.common.lib.network.playerdata.PacketResearchComplete("@BATHSALTS"),
						(EntityPlayerMP) player);
				Thaumcraft.proxy.getResearchManager().completeResearch(player, "@BATHSALTS");
			}
			if (actualwarp > 25 && !ThaumcraftApiHelper.isResearchComplete(name, "ELDRITCHMINOR")) {
				invokeGrantResearch(player, 10);
				PacketHandler.INSTANCE.sendTo(
						new thaumcraft.common.lib.network.playerdata.PacketResearchComplete("ELDRITCHMINOR"),
						(EntityPlayerMP) player);
				Thaumcraft.proxy.getResearchManager().completeResearch(player, "ELDRITCHMINOR");
			}
			if (actualwarp > 50 && !ThaumcraftApiHelper.isResearchComplete(name, "ELDRITCHMAJOR")) {
				invokeGrantResearch(player, 20);
				PacketHandler.INSTANCE.sendTo(
						new thaumcraft.common.lib.network.playerdata.PacketResearchComplete("ELDRITCHMAJOR"),
						(EntityPlayerMP) player);
				Thaumcraft.proxy.getResearchManager().completeResearch(player, "ELDRITCHMAJOR");
			}
		} catch (Throwable ignored) {
		}
	}

	static void applyOutcome(EntityPlayer player, int outcome, int sticky) {
		switch (outcome) {
			case OUT_NOURISHED:
				replenishVis(player, 3);
				chat(player, "bv.warp.1");
				break;
			case OUT_BLOOD:
				WitcheryUtil.increaseBloodPower(player, BLOOD_RESTORE);
				chat(player, "bv.warp.2");
				break;
			case OUT_BLOOD_PERM:
				WitcheryUtil.increaseBloodPower(player, BLOOD_RESTORE_PERM);
				chat(player, "bv.warp.2");
				break;
			case OUT_WHISPER:
				invokeGrantResearch(player, 1);
				chat(player, "bv.warp.3");
				break;
			case OUT_HASTE: {
				int amp = Math.min(3, Math.max(0, sticky / 15));
				player.addPotionEffect(new PotionEffect(Potion.digSpeed.id, 5000, amp, true));
				chat(player, "bv.warp.9");
				break;
			}
			case OUT_DARK_0:
				chat(player, "bv.warp.12");
				break;
			case OUT_DARK_1:
				chat(player, "bv.warp.13");
				break;
			case OUT_DARK_2:
				VampireForestGrowth.darknessSpreadBurst(player);
				chat(player, "bv.warp.15");
				break;
			case OUT_DARK_3:
				chat(player, "bv.warp.14");
				break;
			case OUT_FOG:
				spawnFogAndGuardian(player);
				chat(player, "bv.warp.6");
				break;
			default:
				break;
		}
	}

	private static void spawnFogAndGuardian(EntityPlayer player) {
		if (!(player instanceof EntityPlayerMP)) return;
		try {
			PacketHandler.INSTANCE.sendTo(new PacketMiscEvent((short) 1), (EntityPlayerMP) player);
		} catch (Throwable ignored) {
		}
		if (hasThralledGuardian(player)) {
			return;
		}
		spawnThralledGuardian(player);
	}

	private static boolean hasThralledGuardian(EntityPlayer player) {
		World world = player.worldObj;
		@SuppressWarnings("unchecked")
		List<?> list = world.getEntitiesWithinAABB(
				thaumcraft.common.entities.monster.EntityEldritchGuardian.class,
				player.boundingBox.expand(64.0D, 32.0D, 64.0D));
		if (list == null) return false;
		for (Object o : list) {
			if (o instanceof net.minecraft.entity.EntityLiving
					&& WitcheryUtil.isThralledBy((net.minecraft.entity.EntityLiving) o, player)) {
				return true;
			}
		}
		return false;
	}

	private static void spawnThralledGuardian(EntityPlayer player) {
		World world = player.worldObj;
		thaumcraft.common.entities.monster.EntityEldritchGuardian guardian =
				new thaumcraft.common.entities.monster.EntityEldritchGuardian(world);
		int px = net.minecraft.util.MathHelper.floor_double(player.posX);
		int py = net.minecraft.util.MathHelper.floor_double(player.posY);
		int pz = net.minecraft.util.MathHelper.floor_double(player.posZ);
		for (int tries = 0; tries < 50; tries++) {
			int x = px + world.rand.nextInt(18) - 9;
			int y = py + world.rand.nextInt(6) - 2;
			int z = pz + world.rand.nextInt(18) - 9;
			guardian.setPosition(x + 0.5D, y, z + 0.5D);
			if (!world.checkNoEntityCollision(guardian.boundingBox)
					|| !world.getCollidingBoundingBoxes(guardian, guardian.boundingBox).isEmpty()
					|| world.isAnyLiquid(guardian.boundingBox)) {
				continue;
			}
			guardian.setAttackTarget(null);
			guardian.setRevengeTarget(null);
			world.spawnEntityInWorld(guardian);
			WitcheryUtil.startThrall(guardian, player, GUARDIAN_THRALL_TICKS);
			guardian.setAttackTarget(null);
			guardian.setRevengeTarget(null);
			return;
		}
	}

	private static void replenishVis(EntityPlayer player, int perAspect) {
		if (player.inventory == null) return;
		for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
			ItemStack stack = player.inventory.getStackInSlot(i);
			if (stack == null || !(stack.getItem() instanceof ItemWandCasting)) continue;
			ItemWandCasting wand = (ItemWandCasting) stack.getItem();
			List<Aspect> primals = Aspect.getPrimalAspects();
			for (int a = 0; a < primals.size(); a++) {
				wand.addVis(stack, primals.get(a), perAspect, true);
			}
		}
	}

	private static void chat(EntityPlayer player, String key) {
		String msg = StatCollector.translateToLocal(key);
		player.addChatMessage(new ChatComponentText(CHAT_PREFIX + msg));
	}

	private static int getWarpFromGearSafe(EntityPlayer player) {
		try {
			Method m = thaumcraft.common.lib.WarpEvents.class.getDeclaredMethod(
					"getWarpFromGear", EntityPlayer.class);
			m.setAccessible(true);
			return ((Integer) m.invoke(null, player)).intValue();
		} catch (Throwable t) {
			return 0;
		}
	}

	private static void invokeGrantResearch(EntityPlayer player, int chance) {
		try {
			if (grantResearchMethod == null) {
				grantResearchMethod = thaumcraft.common.lib.WarpEvents.class.getDeclaredMethod(
						"grantResearch", EntityPlayer.class, int.class);
				grantResearchMethod.setAccessible(true);
			}
			grantResearchMethod.invoke(null, player, Integer.valueOf(chance));
		} catch (Throwable ignored) {
		}
	}
}
