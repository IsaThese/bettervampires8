package com.mrsand.StatBoostChanges.util;

import java.util.Random;

import com.mrsand.StatBoostChanges.StatBoostConfig;

import de.teamlapen.vampirism.ModBiomes;
import de.teamlapen.vampirism.ModBlocks;
import de.teamlapen.vampirism.biome.BiomeVampireForest;
import de.teamlapen.vampirism.entity.player.VampirePlayer;
import de.teamlapen.vampirism.util.REFERENCE;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import thaumcraft.common.config.Config;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.lib.utils.Utils;
import thaumcraft.common.lib.world.ThaumcraftWorldGenerator;

/**
 * Vampire Forest expansion: fluid taint-to-forest near max-level lords,
 * and warp darkness that spreads contiguous Tainted Land for conversion to eat.
 */
public final class VampireForestGrowth {

	/** Radius around a max-level lord for forest conversion and 4x taint spread. */
	public static final int FOREST_CONVERSION_RADIUS = 160;
	/**
	 * Darkness-spread Chebyshev radius (was ~2 from 20 nearest columns; +3 → 5).
	 * All non-VF ground columns in this square are tainted like TC Bottle Taint.
	 */
	public static final int DARKNESS_TAINT_RADIUS = 5;
	/** 3×3 chunk window for VF-density conversion check. */
	public static final int REMNANT_CHUNK_SPAN = 3;
	/** Conversion succeeds when ≥ this many VF biome columns are in the chunk window. */
	public static final int REMNANT_VF_MIN = 4;
	/** Half-extent of lord 9×9 block area (inclusive |dx|,|dz| ≤ 4). */
	public static final int LORD_CONVERT_HALF = 4;
	/** Instant taint→VF while onGround: Chebyshev range around the lord. */
	public static final int STAND_ON_TAINT_RANGE = 3;
	/** Hole fill: look this far along each cardinal for surrounding VF. */
	public static final int VF_HOLE_RANGE = 8;
	/** Hole fill: how many of the 4 cardinals must see VF (was 4; looser = more fills). */
	public static final int VF_HOLE_MIN_SIDES = 3;
	/** Hole fill: also try neighboring columns in this Chebyshev radius around the lord. */
	public static final int VF_HOLE_FILL_RADIUS = 2;

	private VampireForestGrowth() {}

	public static boolean isVampireForest(BiomeGenBase biome) {
		return biome instanceof BiomeVampireForest
				|| (biome != null && ModBiomes.biomeVampireForest != null
						&& biome.biomeID == ModBiomes.biomeVampireForest.biomeID);
	}

	public static boolean isVampireForestAt(World world, int x, int z) {
		return world != null && isVampireForest(world.getBiomeGenForCoords(x, z));
	}

	public static boolean isTaintBiome(BiomeGenBase biome) {
		if (biome == null) return false;
		if ("thaumcraft.common.lib.world.biomes.BiomeGenTaint".equals(biome.getClass().getName())) {
			return true;
		}
		try {
			if (biome.biomeID == Config.biomeTaintID) {
				return true;
			}
		} catch (Throwable ignored) {
		}
		return biome.biomeName != null && biome.biomeName.toLowerCase().contains("taint");
	}

	public static boolean isTaintBiomeAt(World world, int x, int z) {
		return world != null && isTaintBiome(world.getBiomeGenForCoords(x, z));
	}

	public static void setVampireForestAt(World world, int x, int z) {
		if (world == null || world.isRemote || ModBiomes.biomeVampireForest == null) return;
		Utils.setBiomeAt(world, x, z, ModBiomes.biomeVampireForest);
	}

	public static void setTaintBiomeAt(World world, int x, int z) {
		if (world == null || world.isRemote) return;
		BiomeGenBase taint = ThaumcraftWorldGenerator.biomeTaint;
		if (taint == null) return;
		Utils.setBiomeAt(world, x, z, taint);
	}

	/**
	 * Passive: convert taint→forest near a max-level Vampire Lord (fluid edge, remnant rules).
	 * Effective rate is config columns/sec × {@link StatBoostConfig#vampireBiomeSpreadRateMultiplier}.
	 */
	public static void tickPassiveNearLord(EntityPlayer player) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;

		VampirePlayer vp = VampirePlayer.get(player);
		if (vp == null || !vp.isVampireLord() || vp.getLevel() < REFERENCE.HIGHEST_REACHABLE_LEVEL) {
			return;
		}

		World world = player.worldObj;
		Random rand = world.rand;
		int px = MathHelper.floor_double(player.posX);
		int pz = MathHelper.floor_double(player.posZ);

		// Instant: onGround hole-fill + taint→VF within STAND_ON_TAINT_RANGE.
		tryStandOnConvert(player, world, px, pz, rand);

		int baseRate = StatBoostConfig.vampireBiomeSpreadColumnsPerSecond;
		if (baseRate <= 0) return;
		if (player.ticksExisted % 20 != 0) return;

		int mult = StatBoostConfig.vampireBiomeSpreadRateMultiplier;
		if (mult < 1) mult = 1;
		// Overall 1/5 for both sides; taint then runs at half of that.
		int rawRate = baseRate * mult;
		int forestRate = Math.max(1, rawRate / 5);
		int taintRate = Math.max(1, forestRate / 2);
		int converted = 0;
		int remnantBlocked = 0;
		int attempts = forestRate * 6;
		// Remnant survival only while the lord is NOT standing on the ground.
		// OnGround: clear freely (no remnant holdouts) and do not grow more taint.
		boolean onGround = player.onGround;

		for (int i = 0; i < attempts && converted < forestRate; i++) {
			int[] cand = pickConversionCandidate(world, player, px, pz, rand, i == 0);
			if (cand == null) continue;
			int x = cand[0];
			int z = cand[1];
			if (!isTaintBiomeAt(world, x, z) || isVampireForestAt(world, x, z)) continue;
			if (!withinRadius(px, pz, x, z, FOREST_CONVERSION_RADIUS)) continue;
			if (!onGround) {
				int rem = mayConvertRemnantDetail(world, x, z, px, pz);
				if (rem < 0) {
					remnantBlocked++;
					continue;
				}
			}

			setVampireForestAt(world, x, z);
			cleanupAfterConvert(world, x, z, rand);
			converted++;
		}
		if (!onGround) {
			tickPassiveTaintSpread(player, world, px, pz, rand, taintRate);
		}
	}

	/**
	 * OnGround: fill VF holes under the lord, and instantly convert tainted land within
	 * {@link #STAND_ON_TAINT_RANGE} to Vampire Forest.
	 */
	private static void tryStandOnConvert(EntityPlayer player, World world, int px, int pz, Random rand) {
		if (!player.onGround) return;

		tryFillVfHole(player, world, px, pz, rand);

		int converted = 0;
		int r = STAND_ON_TAINT_RANGE;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				int x = px + dx;
				int z = pz + dz;
				if (isVampireForestAt(world, x, z)) continue;
				if (!isTaintColumn(world, x, z, MathHelper.floor_double(player.posY))) continue;
				setVampireForestAt(world, x, z);
				cleanupAfterConvert(world, x, z, rand);
				converted++;
			}
		}
	}

	/**
	 * Fill VF generation holes near the lord: non-VF / non-taint columns that still see
	 * Vampire Forest on enough cardinal sides within {@link #VF_HOLE_RANGE}.
	 */
	private static void tryFillVfHole(EntityPlayer player, World world, int px, int pz, Random rand) {
		int filled = 0;
		int r = VF_HOLE_FILL_RADIUS;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				int x = px + dx;
				int z = pz + dz;
				if (isVampireForestAt(world, x, z)) continue;
				if (isTaintBiomeAt(world, x, z)) continue; // taint handled by stand-on range
				if (!isEnclosedVfHole(world, x, z)) continue;
				setVampireForestAt(world, x, z);
				cleanupAfterConvert(world, x, z, rand);
				filled++;
			}
		}
	}

	/** True when ≥ {@link #VF_HOLE_MIN_SIDES} cardinals see VF within {@link #VF_HOLE_RANGE}. */
	private static boolean isEnclosedVfHole(World world, int x, int z) {
		boolean east = false, west = false, south = false, north = false;
		for (int d = 1; d <= VF_HOLE_RANGE; d++) {
			if (!east && isVampireForestAt(world, x + d, z)) east = true;
			if (!west && isVampireForestAt(world, x - d, z)) west = true;
			if (!south && isVampireForestAt(world, x, z + d)) south = true;
			if (!north && isVampireForestAt(world, x, z - d)) north = true;
			if (east && west && south && north) break;
		}
		int sides = (east ? 1 : 0) + (west ? 1 : 0) + (south ? 1 : 0) + (north ? 1 : 0);
		return sides >= VF_HOLE_MIN_SIDES;
	}

	private static boolean isTaintColumn(World world, int x, int z, int preferY) {
		if (isTaintBiomeAt(world, x, z)) return true;
		int gy = findSolidGroundY(world, x, z, preferY);
		if (gy < 1) return false;
		Block surface = world.getBlock(x, gy, z);
		if (surface == ConfigBlocks.blockTaint || surface == ConfigBlocks.blockTaintFibres) return true;
		Block above = world.getBlock(x, gy + 1, z);
		return above == ConfigBlocks.blockTaintFibres;
	}

	/**
	 * First attempt prefers under-lord taint; later attempts find VF-edge taint (fluid growth).
	 */
	private static int[] pickConversionCandidate(World world, EntityPlayer player, int px, int pz,
			Random rand, boolean preferUnderLord) {
		if (preferUnderLord && isTaintBiomeAt(world, px, pz) && !isVampireForestAt(world, px, pz)) {
			return new int[] { px, pz };
		}

		int r = FOREST_CONVERSION_RADIUS;
		for (int n = 0; n < 48; n++) {
			int x = px + rand.nextInt(r * 2 + 1) - r;
			int z = pz + rand.nextInt(r * 2 + 1) - r;
			if (!isTaintBiomeAt(world, x, z) || isVampireForestAt(world, x, z)) continue;
			if (!touchesVampireForest(world, x, z)) continue;
			return new int[] { x, z };
		}
		return null;
	}

	/**
	 * Conversion allowed when: ≥{@link #REMNANT_VF_MIN} VF columns in the 3×3 chunk window,
	 * or isolated (no taint neighbors + 8 VF), or lord within 9×9 blocks.
	 */
	public static boolean mayConvertRemnant(World world, int x, int z, int lordX, int lordZ) {
		return mayConvertRemnantDetail(world, x, z, lordX, lordZ) >= 0;
	}

	/** @return 1=VF density, 2=isolated, 3=lord 9x9, -1=blocked */
	public static int mayConvertRemnantDetail(World world, int x, int z, int lordX, int lordZ) {
		int vfCount = countVampireForestInChunkWindow(world, x, z);
		boolean vfOk = vfCount >= REMNANT_VF_MIN;
		boolean isolated = isIsolatedTaintSurroundedByForest(world, x, z);
		boolean lordIn9x9 = Math.abs(x - lordX) <= LORD_CONVERT_HALF
				&& Math.abs(z - lordZ) <= LORD_CONVERT_HALF;
		int result = -1;
		if (vfOk) result = 1;
		else if (isolated) result = 2;
		else if (lordIn9x9) result = 3;
		return result;
	}

	/**
	 * Active taint expansion at the same columns/sec as forest conversion.
	 * Edge-aware: finds taint columns, then grows into a free cardinal neighbor
	 * (same idea as forest eating VF-edge taint). Always paints Tainted Land biome.
	 */
	private static void tickPassiveTaintSpread(EntityPlayer player, World world, int px, int pz,
			Random rand, int rate) {
		if (ConfigBlocks.blockTaint == null || ConfigBlocks.blockTaintFibres == null) return;
		int placed = 0;
		int soils = 0;
		int fibres = 0;
		int miss = 0;
		int attempts = rate * 6;
		for (int i = 0; i < attempts && placed < rate; i++) {
			int[] cand = pickTaintSpreadCandidate(world, px, pz, rand, i == 0);
			if (cand == null) {
				miss++;
				continue;
			}
			int x = cand[0];
			int z = cand[1];
			int groundY = findSolidGroundY(world, x, z, MathHelper.floor_double(player.posY));
			if (groundY < 1) continue;
			setTaintBiomeAt(world, x, z);
			Block surface = world.getBlock(x, groundY, z);
			boolean soil = false;
			if (isReplaceableWithTaintSoil(surface)) {
				world.setBlock(x, groundY, z, ConfigBlocks.blockTaint, 1, 3);
				soils++;
				soil = true;
				TaintSurfaceHelper.replaceFlowerAboveWithTaintGrass(world, x, groundY, z);
			}
			int above = groundY + 1;
			if (above < world.getHeight() && world.isAirBlock(x, above, z)) {
				world.setBlock(x, above, z, ConfigBlocks.blockTaintFibres, soil && rand.nextBoolean() ? 1 : 0, 3);
				fibres++;
			}
			placed++;
		}
	}

	/**
	 * Pick a non-taint, non-VF column adjacent to taint within the conversion radius.
	 * Prefers under-lord / local taint (darkness seeds), then samples farther out.
	 */
	private static int[] pickTaintSpreadCandidate(World world, int px, int pz, Random rand,
			boolean preferUnderLord) {
		if (preferUnderLord) {
			int[] near = freeNeighborOfTaint(world, px, pz, px, pz, rand);
			if (near != null) return near;
			if (isTaintBiomeAt(world, px, pz) && !isVampireForestAt(world, px, pz)) {
				int[] fromLord = pickFreeNeighbor(world, px, pz, px, pz, rand);
				if (fromLord != null) return fromLord;
			}
		}

		// Local first: darkness / remnant seeds are near the lord, not randomly in ±160.
		int[] local = sampleTaintEdgeInRadius(world, px, pz, rand, 32, 64);
		if (local != null) return local;
		return sampleTaintEdgeInRadius(world, px, pz, rand, FOREST_CONVERSION_RADIUS, 48);
	}

	/** Sample taint columns in radius r; return a free cardinal neighbor if any. */
	private static int[] sampleTaintEdgeInRadius(World world, int px, int pz, Random rand, int r,
			int tries) {
		for (int n = 0; n < tries; n++) {
			int tx = px + rand.nextInt(r * 2 + 1) - r;
			int tz = pz + rand.nextInt(r * 2 + 1) - r;
			if (!isTaintBiomeAt(world, tx, tz) || isVampireForestAt(world, tx, tz)) continue;
			int[] free = pickFreeNeighbor(world, tx, tz, px, pz, rand);
			if (free != null) return free;
		}
		return null;
	}

	/** If (x,z) touches taint, return a free neighbor of that taint edge (or of x,z itself). */
	private static int[] freeNeighborOfTaint(World world, int x, int z, int lordX, int lordZ, Random rand) {
		if (isVampireForestAt(world, x, z) || isTaintBiomeAt(world, x, z)) return null;
		if (!touchesTaint(world, x, z)) return null;
		if (!withinRadius(lordX, lordZ, x, z, FOREST_CONVERSION_RADIUS)) return null;
		return new int[] { x, z };
	}

	/** Cardinal neighbor of a taint column that is free (not taint, not VF) and in radius. */
	private static int[] pickFreeNeighbor(World world, int tx, int tz, int lordX, int lordZ, Random rand) {
		int[][] dirs = new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
		// Shuffle lightly so growth is not always +X first.
		for (int i = dirs.length - 1; i > 0; i--) {
			int j = rand.nextInt(i + 1);
			int[] tmp = dirs[i];
			dirs[i] = dirs[j];
			dirs[j] = tmp;
		}
		for (int i = 0; i < dirs.length; i++) {
			int nx = tx + dirs[i][0];
			int nz = tz + dirs[i][1];
			if (!withinRadius(lordX, lordZ, nx, nz, FOREST_CONVERSION_RADIUS)) continue;
			if (isVampireForestAt(world, nx, nz)) continue;
			if (isTaintBiomeAt(world, nx, nz)) continue;
			return new int[] { nx, nz };
		}
		return null;
	}

	/** Inclusive block bounds of the 3×3 chunk window centered on the candidate's chunk. */
	private static int[] chunkWindowBounds(int x, int z) {
		int cx = x >> 4;
		int cz = z >> 4;
		int half = REMNANT_CHUNK_SPAN / 2; // 1 for span 3 → [cx-1, cx+1]
		int minCx = cx - half;
		int maxCx = cx + half;
		int minCz = cz - half;
		int maxCz = cz + half;
		return new int[] {
				minCx << 4,
				((maxCx + 1) << 4) - 1,
				minCz << 4,
				((maxCz + 1) << 4) - 1
		};
	}

	/** Count Vampire Forest biome columns in the 3×3 chunk window; early-out at {@link #REMNANT_VF_MIN}. */
	public static int countVampireForestInChunkWindow(World world, int x, int z) {
		int[] b = chunkWindowBounds(x, z);
		int count = 0;
		for (int bx = b[0]; bx <= b[1]; bx++) {
			for (int bz = b[2]; bz <= b[3]; bz++) {
				if (isVampireForestAt(world, bx, bz)) {
					count++;
					if (count >= REMNANT_VF_MIN) {
						return count;
					}
				}
			}
		}
		return count;
	}

	/** No taint neighbors and all 8 surrounding columns are Vampire Forest. */
	private static boolean isIsolatedTaintSurroundedByForest(World world, int x, int z) {
		if (touchesTaint(world, x, z)) return false;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				if (!isVampireForestAt(world, x + dx, z + dz)) return false;
			}
		}
		return true;
	}

	private static boolean touchesTaint(World world, int x, int z) {
		return isTaintBiomeAt(world, x + 1, z)
				|| isTaintBiomeAt(world, x - 1, z)
				|| isTaintBiomeAt(world, x, z + 1)
				|| isTaintBiomeAt(world, x, z - 1);
	}

	private static boolean touchesVampireForest(World world, int x, int z) {
		return isVampireForestAt(world, x + 1, z)
				|| isVampireForestAt(world, x - 1, z)
				|| isVampireForestAt(world, x, z + 1)
				|| isVampireForestAt(world, x, z - 1);
	}

	private static boolean withinRadius(int ox, int oz, int x, int z, int radius) {
		int dx = x - ox;
		int dz = z - oz;
		return dx * dx + dz * dz <= radius * radius;
	}

	/**
	 * 3×3 footprint cleanup + 2-deep cursed earth on every column (grass/dirt/soil).
	 */
	private static void cleanupAfterConvert(World world, int cx, int cz, Random rand) {
		int surfaceY = world.getHeightValue(cx, cz);
		int minY = Math.max(1, surfaceY - 8);
		int maxY = Math.min(world.getHeight() - 1, surfaceY + 2);

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int x = cx + dx;
				int z = cz + dz;
				for (int y = minY; y <= maxY; y++) {
					cleanupBlockAt(world, x, y, z, rand);
				}
				// Same cursed-earth dig as center — grass/dirt under plants must convert.
				convertColumnSoilToCursedEarth(world, x, z);
			}
		}
	}

	/** Top 2 soil-like blocks → cursed earth; skip plants/flowers without aborting the dig. */
	private static void convertColumnSoilToCursedEarth(World world, int x, int z) {
		int yTop = world.getHeightValue(x, z) - 1;
		if (yTop < 1) yTop = 1;
		int converted = 0;
		for (int y = yTop; y >= 1 && converted < 2; y--) {
			Block b = world.getBlock(x, y, z);
			if (b == null || b.isAir(world, x, y, z)) continue;
			if (isPlantOrFlowerSkip(b) || b == Blocks.tallgrass || b == Blocks.deadbush
					|| b == ConfigBlocks.blockTaintFibres) {
				continue;
			}
			if (isSoilLikeForCursedEarth(b)) {
				if (b != ModBlocks.cursedEarth && b != ModBlocks.cursedFarmland) {
					world.setBlock(x, y, z, ModBlocks.cursedEarth, 0, 3);
				}
				converted++;
				continue;
			}
			if (b == ConfigBlocks.blockTaint) {
				int meta = world.getBlockMetadata(x, y, z);
				if (meta == 1) {
					world.setBlock(x, y, z, ModBlocks.cursedEarth, 0, 3);
					converted++;
					continue;
				}
			}
			// Hard block (stone, etc.) — stop digging this column.
			break;
		}
	}

	private static boolean isSoilLikeForCursedEarth(Block b) {
		if (b == null) return false;
		if (b == Blocks.dirt || b == Blocks.grass || b == Blocks.farmland
				|| b == Blocks.mycelium) {
			return true;
		}
		return b == ModBlocks.cursedEarth || b == ModBlocks.cursedFarmland;
	}

	/** Plants / flowers — skip when digging for soil (do not abort the dig). */
	private static boolean isPlantOrFlowerSkip(Block b) {
		if (b == ModBlocks.vampireFlower
				|| b == Blocks.red_flower
				|| b == Blocks.yellow_flower
				|| b == Blocks.double_plant
				|| b == Blocks.tallgrass
				|| b == Blocks.deadbush) {
			return true;
		}
		Block special = TaintSurfaceHelper.botaniaSpecialFlower();
		return special != null && b == special;
	}

	/** Place vampire orchid or poppy at (x,y,z). */
	private static void placeOrchidOrPoppy(World world, int x, int y, int z, Random rand) {
		if (rand.nextBoolean()) {
			world.setBlock(x, y, z, ModBlocks.vampireFlower, 0, 3);
		} else {
			world.setBlock(x, y, z, Blocks.red_flower, 0, 3);
		}
	}

	/**
	 * Tainted grass → weighted surface: 5% Nightshade Primus, 47.5% tall grass,
	 * ~15.833% each poppy / vampire orchid / sapling (oak/spruce/dark oak).
	 */
	private static String convertTaintedGrass(World world, int x, int y, int z, Random rand) {
		float r = rand.nextFloat();
		if (r < 0.05F) {
			if (TaintSurfaceHelper.placeNightshadePrimus(world, x, y, z)) {
				return "nightshadePrimus";
			}
			world.setBlock(x, y, z, ModBlocks.vampireFlower, 0, 3);
			return "orchidFallback";
		}
		r -= 0.05F;
		if (r < 0.475F) {
			world.setBlock(x, y, z, Blocks.tallgrass, 1, 3);
			return "tallgrass";
		}
		r -= 0.475F;
		final float third = 0.15833333F;
		if (r < third) {
			world.setBlock(x, y, z, Blocks.red_flower, 0, 3);
			return "poppy";
		}
		r -= third;
		if (r < third) {
			world.setBlock(x, y, z, ModBlocks.vampireFlower, 0, 3);
			return "orchid";
		}
		int pick = rand.nextInt(3);
		int sapMeta = pick == 0 ? 0 : (pick == 1 ? 1 : 5); // oak, spruce, dark oak
		world.setBlock(x, y, z, Blocks.sapling, sapMeta, 3);
		return "sapling" + sapMeta;
	}

	private static void cleanupBlockAt(World world, int x, int y, int z, Random rand) {
		Block b = world.getBlock(x, y, z);
		if (b == ConfigBlocks.blockFluxGoo || b == ConfigBlocks.blockFluxGas) {
			world.setBlockToAir(x, y, z);
			return;
		}
		// Grass / dirt / farmland / mycelium → cursed earth (lord-driven VF must match taint cleanup).
		if (isSoilLikeForCursedEarth(b) && b != ModBlocks.cursedEarth && b != ModBlocks.cursedFarmland) {
			world.setBlock(x, y, z, ModBlocks.cursedEarth, 0, 3);
			return;
		}
		// Any flower on/above converted land → orchid or poppy (skip if already orchid).
		if (b == Blocks.red_flower || b == Blocks.yellow_flower) {
			placeOrchidOrPoppy(world, x, y, z, rand);
			return;
		}
		if (b == Blocks.double_plant) {
			int meta = world.getBlockMetadata(x, y, z);
			if ((meta & 8) != 0) {
				world.setBlockToAir(x, y, z);
				if (y > 1 && world.getBlock(x, y - 1, z) == Blocks.double_plant) {
					placeOrchidOrPoppy(world, x, y - 1, z, rand);
				} else {
					placeOrchidOrPoppy(world, x, y, z, rand);
				}
			} else {
				if (y + 1 < world.getHeight() && world.getBlock(x, y + 1, z) == Blocks.double_plant) {
					world.setBlockToAir(x, y + 1, z);
				}
				placeOrchidOrPoppy(world, x, y, z, rand);
			}
			return;
		}
		if (b == ConfigBlocks.blockTaintFibres) {
			int meta = world.getBlockMetadata(x, y, z);
			if (meta == 1) {
				convertTaintedGrass(world, x, y, z, rand);
			} else if (meta == 2 || meta == 3 || meta == 4) {
				placeOrchidOrPoppy(world, x, y, z, rand);
			} else {
				world.setBlockToAir(x, y, z);
			}
			return;
		}
		if (b == ConfigBlocks.blockTaint) {
			int meta = world.getBlockMetadata(x, y, z);
			if (meta == 0) {
				return;
			}
			if (meta == 1) {
				world.setBlock(x, y, z, ModBlocks.cursedEarth, 0, 3);
			} else {
				world.setBlockToAir(x, y, z);
			}
		}
	}

	/**
	 * Warp darkness-spread: mimic TC Bottle Taint on the nearest ground columns under the lord
	 * (works when flying — resolves solid ground below). Biome + tainted soil/fibres, never VF.
	 */
	public static void darknessSpreadBurst(EntityPlayer player) {
		if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
		BiomeGenBase taintBiome = ThaumcraftWorldGenerator.biomeTaint;
		if (taintBiome == null) {
			return;
		}
		if (ConfigBlocks.blockTaint == null || ConfigBlocks.blockTaintFibres == null) {
			return;
		}

		World world = player.worldObj;
		Random rand = world.rand;
		int px = MathHelper.floor_double(player.posX);
		int pz = MathHelper.floor_double(player.posZ);
		int startY = MathHelper.floor_double(player.posY);

		int biomes = 0;
		int soils = 0;
		int fibres = 0;
		int columnsDone = 0;
		int skippedVf = 0;
		int noGround = 0;
		int r = DARKNESS_TAINT_RADIUS;

		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				int x = px + dx;
				int z = pz + dz;
				if (isVampireForestAt(world, x, z)) {
					skippedVf++;
					continue;
				}
				int groundY = findSolidGroundY(world, x, z, startY);
				if (groundY < 1) {
					noGround++;
					continue;
				}

				// Biome always — stone/hard ground still becomes Tainted Land.
				setTaintBiomeAt(world, x, z);
				biomes++;
				columnsDone++;

				Block surface = world.getBlock(x, groundY, z);
				boolean soil = false;
				if (isReplaceableWithTaintSoil(surface)) {
					world.setBlock(x, groundY, z, ConfigBlocks.blockTaint, 1, 3);
					soils++;
					soil = true;
					TaintSurfaceHelper.replaceFlowerAboveWithTaintGrass(world, x, groundY, z);
				}

				int aboveY = groundY + 1;
				if (aboveY < world.getHeight() && world.isAirBlock(x, aboveY, z)) {
					int fibreMeta = soil && rand.nextBoolean() ? 1 : 0;
					world.setBlock(x, aboveY, z, ConfigBlocks.blockTaintFibres, fibreMeta, 3);
					fibres++;
				}
			}
		}

	}

	/**
	 * Top solid non-liquid block under the lord column. Starts near player Y (or heightmap if below)
	 * so flying lords still taint the ground, not sky air.
	 */
	private static int findSolidGroundY(World world, int x, int z, int preferY) {
		int top = world.getHeightValue(x, z);
		int start = Math.max(preferY, top);
		if (start >= world.getHeight()) start = world.getHeight() - 1;
		for (int y = start; y >= 1; y--) {
			Block b = world.getBlock(x, y, z);
			if (b == null || b.isAir(world, x, y, z)) continue;
			if (b.getMaterial().isLiquid()) continue;
			// Treat leaves/plants as non-ground — keep scanning.
			if (!b.getMaterial().isSolid()) continue;
			if (b == ConfigBlocks.blockTaintFibres) continue;
			return y;
		}
		return -1;
	}

	private static boolean isReplaceableWithTaintSoil(Block b) {
		if (b == null) return false;
		if (b == Blocks.dirt || b == Blocks.grass || b == Blocks.farmland
				|| b == Blocks.mycelium || b == Blocks.sand || b == Blocks.gravel) {
			return true;
		}
		if (b == ModBlocks.cursedEarth || b == ModBlocks.cursedFarmland) {
			return true;
		}
		// Already tainted soil — refresh ok; crusted left alone.
		if (b == ConfigBlocks.blockTaint) {
			return true; // meta applied as 1
		}
		return false;
	}

	/** Used by fibres mixin: max-level lord within conversion radius of a block. */
	public static boolean hasMaxLevelLordNearBlock(World world, int x, int z) {
		return de.teamlapen.vampirism.util.DifficultyCalculator.hasMaxLevelVampireLordNearby(
				world, x + 0.5D, z + 0.5D, FOREST_CONVERSION_RADIUS);
	}
}
