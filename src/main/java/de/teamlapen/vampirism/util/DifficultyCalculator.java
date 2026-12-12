package de.teamlapen.vampirism.util;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import cpw.mods.fml.common.FMLCommonHandler;
import de.teamlapen.vampirism.entity.player.VampirePlayer;

public class DifficultyCalculator {

	public static class Difficulty {
		public final int minLevel, maxLevel, avgLevel;

		private Difficulty(int mil, int mal, int al) {
			this.minLevel = mil;
			this.maxLevel = mal;
			this.avgLevel = al;
		}

		public boolean isZero() {
			return (minLevel == 0 && maxLevel == 0);
		}

		@Override
		public String toString() {
			return "Difficulty: min_" + minLevel + " max_" + maxLevel + " avg_" + avgLevel;
		}
	}

	public static interface IAdjustableLevel {
		/**
		 * @return The current level
		 */
		public int getLevel();

		/**
		 * @return Maximal existent level
		 */
		public int getMaxLevel();

		/**
		 * Set the level
		 * 
		 * @param level
		 */
		public void setLevel(int level);

		/**
		 * Calculate a (random) level under consideration of the given difficulty
		 * 
		 * @param d
		 * @return Can be under min or over max level
		 */
		public int suggestLevel(Difficulty d);

	}

	private static Difficulty calculateDifficulty(List<EntityPlayer> list) {
		if (list == null || list.isEmpty()) {
			return new Difficulty(0, 0, 0);
		}
		int min = Integer.MAX_VALUE;
		int max = Integer.MIN_VALUE;
		int sum = 0;
		for (EntityPlayer p : list) {
			int l = VampirePlayer.get(p).getLevel();
			if (l < min) {
				min = l;
			}
			if (l > max) {
				max = l;
			}
			sum += l;
		}
		return new Difficulty(min, max, Math.round(((float) sum) / (float) list.size()));
	}

	public static Difficulty getGlobalDifficulty() {
		if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
			throw new IllegalStateException("You can only use this method on server side");
		}
		return calculateDifficulty(MinecraftServer.getServer().getConfigurationManager().playerEntityList);
	}

	/**
	 * Players in a full-height box around (cX, cZ). Same sample used for baron/hunter level scaling.
	 */
	@SuppressWarnings("unchecked")
	public static List<EntityPlayer> getLocalPlayers(World w, double cX, double cZ, int r) {
		return w.getEntitiesWithinAABB(EntityPlayer.class, AxisAlignedBB.getBoundingBox(cX - r, 0, cZ - r, cX + r, 256, cZ + r));
	}

	public static Difficulty getLocalDifficulty(World w, double cX, double cZ, int r) {
		return calculateDifficulty(getLocalPlayers(w, cX, cZ, r));
	}

	public static Difficulty getWorldDifficulty(World w) {
		return calculateDifficulty(w.playerEntities);
	}

	/**
	 * Same player sample as {@link #getLocalDifficulty} (r=10, else world list).
	 * True when every nearby player is a Vampire Lord at {@link REFERENCE#HIGHEST_REACHABLE_LEVEL}.
	 */
	@SuppressWarnings("unchecked")
	public static boolean onlyMaxLevelVampireLordsNearby(World w, double x, double z) {
		if (w == null) return false;
		List<EntityPlayer> players = getLocalPlayers(w, x, z, 10);
		if (players == null || players.isEmpty()) {
			players = w.playerEntities;
		}
		if (players == null || players.isEmpty()) {
			return false;
		}
		boolean any = false;
		for (int i = 0; i < players.size(); i++) {
			EntityPlayer player = players.get(i);
			if (player == null) continue;
			any = true;
			VampirePlayer vp = VampirePlayer.get(player);
			if (!vp.isVampireLord() || vp.getLevel() < REFERENCE.HIGHEST_REACHABLE_LEVEL) {
				return false;
			}
		}
		return any;
	}

	/**
	 * True when at least one max-level Vampire Lord is within a full-height ±radius box around (x, z).
	 */
	public static boolean hasMaxLevelVampireLordNearby(World w, double x, double z, int radius) {
		if (w == null) return false;
		List<EntityPlayer> players = getLocalPlayers(w, x, z, radius);
		if (players == null || players.isEmpty()) {
			return false;
		}
		for (int i = 0; i < players.size(); i++) {
			EntityPlayer player = players.get(i);
			if (player == null) continue;
			VampirePlayer vp = VampirePlayer.get(player);
			if (vp != null && vp.isVampireLord() && vp.getLevel() >= REFERENCE.HIGHEST_REACHABLE_LEVEL) {
				return true;
			}
		}
		return false;
	}
}
