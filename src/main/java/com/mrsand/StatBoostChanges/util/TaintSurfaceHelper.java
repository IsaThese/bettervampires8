package com.mrsand.StatBoostChanges.util;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockFlower;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import thaumcraft.common.config.ConfigBlocks;

/**
 * Taint surface rules: flowers above tainted soil become taint grass (no item drops).
 */
public final class TaintSurfaceHelper {

	private TaintSurfaceHelper() {}

	public static boolean isFlowerLike(Block b) {
		if (b == null || b == Blocks.air) return false;
		if (b instanceof BlockFlower) return true;
		if (b == Blocks.red_flower || b == Blocks.yellow_flower || b == Blocks.double_plant) return true;
		if (b instanceof BlockBush && b != Blocks.tallgrass && b != Blocks.deadbush
				&& b != ConfigBlocks.blockTaintFibres) {
			// Botania mystical flowers etc. extend BlockBush
			String name = Block.blockRegistry.getNameForObject(b);
			if (name != null && (name.contains("flower") || name.contains("Flower"))) {
				return true;
			}
		}
		return false;
	}

	/** Clear a plant/flower without item drops (flag 2 = client sync, no neighbor cascade). */
	public static void clearNoDrop(World world, int x, int y, int z) {
		if (world == null || world.isRemote) return;
		Block b = world.getBlock(x, y, z);
		if (b == Blocks.double_plant) {
			int meta = world.getBlockMetadata(x, y, z);
			if ((meta & 8) != 0) {
				world.setBlock(x, y, z, Blocks.air, 0, 2);
				if (y > 1) world.setBlock(x, y - 1, z, Blocks.air, 0, 2);
			} else {
				if (y + 1 < world.getHeight()) world.setBlock(x, y + 1, z, Blocks.air, 0, 2);
				world.setBlock(x, y, z, Blocks.air, 0, 2);
			}
			return;
		}
		world.setBlock(x, y, z, Blocks.air, 0, 2);
	}

	/**
	 * After tainted soil is at (x,y,z): if a flower is above, remove it (no drop) and place taint grass.
	 */
	public static void replaceFlowerAboveWithTaintGrass(World world, int x, int soilY, int z) {
		if (world == null || world.isRemote) return;
		if (ConfigBlocks.blockTaintFibres == null) return;
		int ay = soilY + 1;
		if (ay >= world.getHeight()) return;
		Block above = world.getBlock(x, ay, z);
		if (!isFlowerLike(above)) return;
		clearNoDrop(world, x, ay, z);
		world.setBlock(x, ay, z, ConfigBlocks.blockTaintFibres, 1, 3);
	}

	/**
	 * Before TC overwrites a flower column with fibres: clear flower with no drop so setBlock does not drop it.
	 */
	public static void clearFlowerAtIfPresent(World world, int x, int y, int z) {
		if (world == null || world.isRemote) return;
		if (isFlowerLike(world.getBlock(x, y, z))) {
			clearNoDrop(world, x, y, z);
		}
	}

	/** Botania special-flower block; null if Botania absent. */
	public static Block botaniaSpecialFlower() {
		return GameRegistry.findBlock("Botania", "specialFlower");
	}

	/** SubTile id for Nightshade Primus. */
	public static final String BOTANIA_NIGHTSHADE_PRIMUS = "nightshadePrime";

	/**
	 * Place a Nightshade Primus at (x,y,z) and lock its Primus locus coords so Botania
	 * does not air the flower next tick. Returns false if Botania is missing or placement fails.
	 */
	public static boolean placeNightshadePrimus(World world, int x, int y, int z) {
		Block special = botaniaSpecialFlower();
		if (special == null || world == null || world.isRemote) return false;
		if (!world.setBlock(x, y, z, special, 0, 3)) return false;
		try {
			Object te = world.getTileEntity(x, y, z);
			if (te == null) return false;
			te.getClass().getMethod("setSubTile", String.class).invoke(te, BOTANIA_NIGHTSHADE_PRIMUS);
			Object sub = te.getClass().getMethod("getSubTile").invoke(te);
			if (sub == null) return false;
			// Bind spawn coords — without this, SubTileDaybloom.onUpdate airs Primus immediately.
			sub.getClass().getMethod("setPrimusPosition").invoke(sub);
			world.markBlockForUpdate(x, y, z);
			return true;
		} catch (Throwable t) {
			return false;
		}
	}
}
