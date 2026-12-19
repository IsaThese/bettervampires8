package com.mrsand.StatBoostChanges.abilities;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.mrsand.StatBoostChanges.util.LegendsUtil;
import com.mrsand.StatBoostChanges.util.VampirismUtil;
import com.tihyo.legends.legacy.LegacyHelper;
import com.tihyo.legends.legacy.LegacyPower;

import cpw.mods.fml.common.Loader;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Ability use vs sun/daytime. Separate from sun <em>burn</em> ({@link BvSunDamage} /
 * {@link DaywalkerControl#isVampireLord}).
 * <p>
 * Uses {@link GeneralUtil#isDay} / {@link GeneralUtil#isInLight} (same as old BV /
 * {@code VampirePlayer#isInSunlight}), <b>not</b> {@code World#isDaytime()} — vanilla
 * {@code isDaytime()} stays true until ~midnight, so {@code /time set night} still
 * looked like day and blocked the pie.
 */
public final class VampireSunRules {

	private static final Logger LOG = LogManager.getLogger("BetterVampires.SunRules");
	/** Set true temporarily to spam pie/canUse diagnostics into latest.log */
	public static boolean DEBUG = false;
	private static int debugThrottle;

	private VampireSunRules() {}

	public static boolean isEnabled() {
		return StatBoostConfig.removeLegacyDaywalker;
	}

	/** Open to the sky (not under a roof). Null-safe: assume covered if unknown. */
	public static boolean canSeeSky(EntityPlayer player) {
		if (player == null || player.worldObj == null) return false;
		World world = player.worldObj;
		int x = MathHelper.floor_double(player.posX);
		int y = MathHelper.floor_double(player.posY + player.getEyeHeight());
		int z = MathHelper.floor_double(player.posZ);
		return world.canBlockSeeTheSky(x, y, z);
	}

	/**
	 * Calendar day for ability bans. Sun-safe biomes (vampire forest / ominous)
	 * always count as night via {@link GeneralUtil#isDay} /
	 * {@link VampirismUtil#isInSunSafeBiome}. Null world → not day (do not block).
	 */
	public static boolean isDaytime(EntityPlayer player) {
		if (player == null || player.worldObj == null) return false;
		try {
			return GeneralUtil.isDay(player);
		} catch (Throwable t) {
			LOG.warn("[SunRules] isDaytime failed for {}: {}", safeName(player), t.toString());
			return false;
		}
	}

	public static boolean isInSunSafeBiome(EntityPlayer player) {
		if (player == null || !Loader.isModLoaded("vampirism")) return false;
		try {
			return VampirismUtil.isInSunSafeBiome(player);
		} catch (Throwable t) {
			return false;
		}
	}

	/**
	 * True sunlight exposure (brightness + sky). Matches pie's historic
	 * {@code VampirePlayer#isInSunlight} / {@link GeneralUtil#isInLight}.
	 */
	public static boolean isInSunlight(EntityPlayer player) {
		if (player == null || player.worldObj == null) return false;
		try {
			return GeneralUtil.isInLight(player);
		} catch (Throwable t) {
			LOG.warn("[SunRules] isInSunlight failed for {}: {}", safeName(player), t.toString());
			return false;
		}
	}

	/**
	 * True when overworld weather is raining (vanilla WorldInfo / {@code world.isRaining()}).
	 * Used only for the mist/weather daytime allowlist — not for unlocking all lord powers.
	 */
	public static boolean isRainingForPowers(EntityPlayer player) {
		if (player == null || player.worldObj == null) return false;
		try {
			if (player.worldObj.isRaining()) return true;
			return com.mrsand.StatBoostChanges.util.LordWeather.isStorming(player.worldObj);
		} catch (Throwable t) {
			return false;
		}
	}

	/**
	 * Lord daytime shade for mist/weather only: under a roof <em>or</em> raining
	 * (open sky in the rain counts like shade for those two skills).
	 */
	public static boolean lordDaytimeShade(EntityPlayer player) {
		return !canSeeSky(player) || isRainingForPowers(player);
	}

	/**
	 * General Legends/Vampirism powers may not start (and morphs/fury should strip).
	 * Lords: any calendar daytime (rain does <em>not</em> unlock morphs/fury/etc.).
	 * Mist + weather stay available via {@link #canStartMist} / {@link #canStartWeather}
	 * and pie exemptions. Non-lords: true sunlight.
	 */
	public static boolean generalPowersBlocked(EntityPlayer player) {
		if (!isEnabled() || player == null) return false;
		try {
			boolean lord = DaywalkerControl.isVampireLord(player);
			boolean blocked = lord ? isDaytime(player) : isInSunlight(player);
			debugMaybe(player, lord, blocked);
			return blocked;
		} catch (Throwable t) {
			LOG.warn("[SunRules] generalPowersBlocked NPE/error for {}: {}", safeName(player), t.toString());
			return false;
		}
	}

	/**
	 * Start mist: non-lord needs shade; lord needs night, under roof, or rain
	 * (same shade rule as weather — not full daytime power unlock).
	 */
	public static boolean canStartMist(EntityPlayer player) {
		if (!isEnabled() || player == null) return true;
		try {
			if (DaywalkerControl.isVampireLord(player)) {
				return !isDaytime(player) || lordDaytimeShade(player);
			}
			return !isInSunlight(player);
		} catch (Throwable t) {
			LOG.warn("[SunRules] canStartMist failed: {}", t.toString());
			return true;
		}
	}

	/**
	 * Change weather: lords — night, under roof by day, or already raining
	 * (so the skill can clear/toggle outdoors once the storm is up).
	 */
	public static boolean canStartWeather(EntityPlayer player) {
		if (!isEnabled() || player == null) return true;
		try {
			if (!DaywalkerControl.isVampireLord(player)) {
				return !isInSunlight(player);
			}
			return !isDaytime(player) || lordDaytimeShade(player);
		} catch (Throwable t) {
			LOG.warn("[SunRules] canStartWeather failed: {}", t.toString());
			return true;
		}
	}

	/** Auto-clear mist (non-lords in sun only). Lords keep mist until they exit. */
	public static boolean shouldForceClearMist(EntityPlayer player) {
		if (!isEnabled() || player == null) return false;
		if (DaywalkerControl.isVampireLord(player)) return false;
		return isInSunlight(player);
	}

	/**
	 * Auto-clear bat/beast/wolf/fury/vision/bloodlust.
	 * Does <em>not</em> apply to fangs or vampire bite (always usable, like original BV).
	 */
	public static boolean shouldForceClearForms(EntityPlayer player) {
		return generalPowersBlocked(player);
	}

	/**
	 * Bat form may not start during calendar daytime (sun-safe biomes count as night via
	 * {@link #isDaytime}). Rain does not unlock bat. Demorph is never blocked by this.
	 * Other dimensions: not blocked when {@link StatBoostConfig#daylightOnlyAffectsOverworld}.
	 */
	public static boolean batFormBlocked(EntityPlayer player) {
		if (!isEnabled() || player == null) return false;
		return isDaytime(player);
	}

	/**
	 * Transvection uses the same calendar-day gate as bat form.
	 * Vampire / ominous woods count as night via {@link #isDaytime}, so lords
	 * and regular vampires may still hover there during the day.
	 * Other dimensions stay allowed when {@link StatBoostConfig#daylightOnlyAffectsOverworld}.
	 */
	public static boolean transvectionBlocked(EntityPlayer player) {
		return batFormBlocked(player);
	}

	/**
	 * Hide vampire cape/coat apparel. Same calendar gate as bat form:
	 * overworld day outside vampire/ominous woods → hide; night, sun-safe biome,
	 * or other dimensions (bat allowed) → show. Not true-sunlight exposure.
	 */
	public static boolean shouldHideVampireApparel(EntityPlayer player) {
		if (player == null) return false;
		return batFormBlocked(player);
	}

	/** Strip bat when daytime outside sun-safe biomes. */
	public static boolean shouldForceClearBat(EntityPlayer player) {
		return batFormBlocked(player);
	}

	/**
	 * Vampire Lord combat-fire immunity uses the same calendar-day gate as bat form:
	 * immune at night, in other dimensions, and sun-safe biomes; <em>not</em> during
	 * overworld daytime. Sun/sunlight damage is never covered by this.
	 */
	public static boolean lordFireImmune(EntityPlayer player) {
		if (player == null || !DaywalkerControl.isVampireLord(player)) return false;
		return !batFormBlocked(player);
	}

	/**
	 * LegendsAbilitiesPacket blocks every key when {@code getWeaknesses} is true.
	 * Daytime under roof / in rain allowlist (lords): mist only among morphs.
	 * Always allowed (like original BV): fangs, bite, blood vision; bat key for demorph.
	 * <p>
	 * Packet {@code keyTag} is <em>not</em> always the ability slot:
	 * 0→1, 1→2, 2→3, 3→6, 4→4, 5→5, 6→7 (see LegendsAbilitiesPacket.receive).
	 */
	public static boolean allowsLegendsKeyDuringWeakness(EntityPlayer player, int keyTag) {
		if (player == null) return false;
		try {
			// Fixed specialization slot used by LegacyPowerFangs
			if (keyTag == 13) return true;

			int slot = legendsAbilitySlotForKeyTag(keyTag);
			LegacyPower power = LegacyHelper.getAbility(player, slot);
			if (power == null && slot != keyTag) {
				power = LegacyHelper.getAbility(player, keyTag);
			}
			if (power == null) return false;
			String name = power.getName();
			if (name == null) return false;
			// Always usable in sun/day (not shade-gated)
			if ("fangs".equals(name) || "fangs2".equals(name)
					|| "vampireBite".equals(name) || "bvVampireBite".equals(name)
					|| "bloodVision".equals(name)) {
				if (DEBUG) {
					LOG.info("[SunRules] allow keyTag={} slot={} power={}", keyTag, slot, name);
				}
				return true;
			}
			// Bat key must reach demorph even when weaknesses are active (day/sun).
			if ("morphBat".equals(name)) {
				return true;
			}
			// Mist: demist anytime while misted (pie InvisibilitySkill); start needs canStartMist
			if ("morpMist".equals(name) || "morphVampireMist".equals(name)) {
				return LegendsUtil.isMist(player) || canStartMist(player);
			}
			return false;
		} catch (Throwable t) {
			LOG.warn("[SunRules] allowsLegendsKeyDuringWeakness failed: {}", t.toString());
			return false;
		}
	}

	/** Map LegendsAbilitiesPacket keyTag → LegacyHelper.getAbility slot. */
	public static int legendsAbilitySlotForKeyTag(int keyTag) {
		switch (keyTag) {
			case 0: return 1;
			case 1: return 2;
			case 2: return 3;
			case 3: return 6;
			case 4: return 4;
			case 5: return 5;
			case 6: return 7;
			case 7: return 8;
			default: return keyTag;
		}
	}

	private static boolean isMistPowerName(String name) {
		return "morpMist".equals(name) || "morphVampireMist".equals(name);
	}

	/**
	 * {@code canUseKey(keyTag)} calls {@code canPerformAbility(player, keyTag)} with the
	 * packet keyTag, not the ability slot. Mist may sit on a remapped slot (e.g. keyTag 3 →
	 * slot 6), so check both the raw index and the mapped slot / findAbility slot.
	 */
	public static boolean isMistAbilityKey(EntityPlayer player, int keyOrSlot) {
		if (player == null) return false;
		try {
			LegacyPower direct = LegacyHelper.getAbility(player, keyOrSlot);
			if (direct != null && isMistPowerName(direct.getName())) return true;
			int mapped = legendsAbilitySlotForKeyTag(keyOrSlot);
			if (mapped != keyOrSlot) {
				LegacyPower mappedPower = LegacyHelper.getAbility(player, mapped);
				if (mappedPower != null && isMistPowerName(mappedPower.getName())) return true;
			}
			int mistSlot = LegacyHelper.findAbility(player, "morpMist");
			if (mistSlot <= 0) mistSlot = LegacyHelper.findAbility(player, "morphVampireMist");
			if (mistSlot <= 0) return false;
			return keyOrSlot == mistSlot || mapped == mistSlot;
		} catch (Throwable t) {
			return false;
		}
	}

	/** One-shot dump when pie builds the skill list (client). */
	public static void debugPieSnapshot(EntityPlayer player) {
		if (!DEBUG || player == null) return;
		boolean lord = false;
		try {
			lord = DaywalkerControl.isVampireLord(player);
		} catch (Throwable ignored) {}
		long time = player.worldObj != null ? (player.worldObj.getWorldTime() % 24000L) : -1L;
		boolean vanillaDay = player.worldObj != null && player.worldObj.isDaytime();
		LOG.info("[SunRules/pie] player={} side={} lord={} worldTime={} utilIsDay={} vanillaIsDaytime={} sunSafeBiome={} inLight={} seeSky={} generalBlocked={} canMist={} canWeather={}",
				safeName(player),
				player.worldObj != null && player.worldObj.isRemote ? "client" : "server",
				lord,
				time,
				isDaytime(player),
				vanillaDay,
				isInSunSafeBiome(player),
				isInSunlight(player),
				canSeeSky(player),
				generalPowersBlocked(player),
				canStartMist(player),
				canStartWeather(player));
	}

	private static void debugMaybe(EntityPlayer player, boolean lord, boolean blocked) {
		if (!DEBUG || player == null || player.worldObj == null) return;
		// Throttle: every ~5s per side while evaluating
		if ((++debugThrottle) % 100 != 0) return;
		long time = player.worldObj.getWorldTime() % 24000L;
		LOG.info("[SunRules] {} lord={} blocked={} time={} utilDay={} vanillaDay={} sunSafeBiome={} light={} sky={}",
				safeName(player), lord, blocked, time, isDaytime(player),
				player.worldObj.isDaytime(), isInSunSafeBiome(player), isInSunlight(player), canSeeSky(player));
	}

	private static String safeName(EntityPlayer player) {
		try {
			return player.getCommandSenderName();
		} catch (Throwable t) {
			return "?";
		}
	}
}
