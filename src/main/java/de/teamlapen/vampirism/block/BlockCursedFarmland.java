package de.teamlapen.vampirism.block;

import java.util.Random;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.teamlapen.vampirism.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Tilled cursed earth. Looks like vanilla farmland; reverts to cursed earth when dry/trampled.
 */
public class BlockCursedFarmland extends BasicBlock {

	public static final String name = "cursedFarmland";

	@SideOnly(Side.CLIENT)
	private IIcon iconDry;
	@SideOnly(Side.CLIENT)
	private IIcon iconWet;

	public BlockCursedFarmland() {
		super(Material.ground, name);
		this.setTickRandomly(true);
		this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.9375F, 1.0F);
		this.setHardness(0.6F);
		this.setStepSound(soundTypeGravel);
		this.setHarvestLevel("shovel", 0);
		this.setLightOpacity(255);
		this.setCreativeTab(null);
		this.setBlockTextureName("farmland");
	}

	@Override
	public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
		return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
	}

	@Override
	public boolean isOpaqueCube() {
		return false;
	}

	@Override
	public boolean renderAsNormalBlock() {
		return false;
	}

	@Override
	public void updateTick(World world, int x, int y, int z, Random rand) {
		int meta = world.getBlockMetadata(x, y, z);
		if (!hasWater(world, x, y, z) && !world.canLightningStrikeAt(x, y + 1, z)) {
			if (meta > 0) {
				world.setBlockMetadataWithNotify(x, y, z, meta - 1, 2);
			} else if (!hasCrops(world, x, y, z)) {
				revertToCursedEarth(world, x, y, z);
			}
		} else if (meta < 7) {
			world.setBlockMetadataWithNotify(x, y, z, 7, 2);
		}
	}

	@Override
	public void onFallenUpon(World world, int x, int y, int z, Entity entity, float fallDistance) {
		if (!world.isRemote && world.rand.nextFloat() < fallDistance - 0.5F) {
			if (!(entity instanceof EntityPlayer) && !world.getGameRules().getGameRuleBooleanValue("mobGriefing")) {
				return;
			}
			revertToCursedEarth(world, x, y, z);
		}
	}

	@Override
	public boolean canSustainPlant(IBlockAccess world, int x, int y, int z, ForgeDirection direction, IPlantable plantable) {
		EnumPlantType type = plantable.getPlantType(world, x, y + 1, z);
		if (type == EnumPlantType.Crop || type == EnumPlantType.Plains) {
			return true;
		}
		return plantable instanceof BlockBush || plantable instanceof BlockFlower;
	}

	@Override
	public boolean isFertile(World world, int x, int y, int z) {
		return world.getBlockMetadata(x, y, z) > 0;
	}

	@Override
	public Item getItemDropped(int meta, Random rand, int fortune) {
		return Item.getItemFromBlock(ModBlocks.cursedEarth);
	}

	@Override
	public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
		super.onNeighborBlockChange(world, x, y, z, block);
		Material above = world.getBlock(x, y + 1, z).getMaterial();
		if (above.isSolid()) {
			revertToCursedEarth(world, x, y, z);
		}
	}

	@SideOnly(Side.CLIENT)
	@Override
	public IIcon getIcon(int side, int meta) {
		if (side == 1) {
			return meta > 0 ? this.iconWet : this.iconDry;
		}
		return Blocks.dirt.getBlockTextureFromSide(side);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public void registerBlockIcons(IIconRegister reg) {
		this.iconDry = reg.registerIcon("farmland_dry");
		this.iconWet = reg.registerIcon("farmland_wet");
	}

	private static void revertToCursedEarth(World world, int x, int y, int z) {
		world.setBlock(x, y, z, ModBlocks.cursedEarth);
	}

	private static boolean hasCrops(World world, int x, int y, int z) {
		Block above = world.getBlock(x, y + 1, z);
		return above instanceof IPlantable
				&& canSustainPlantStatic(world, x, y, z, (IPlantable) above);
	}

	private static boolean canSustainPlantStatic(World world, int x, int y, int z, IPlantable plantable) {
		EnumPlantType type = plantable.getPlantType(world, x, y + 1, z);
		return type == EnumPlantType.Crop || type == EnumPlantType.Plains
				|| plantable instanceof BlockBush || plantable instanceof BlockFlower;
	}

	private static boolean hasWater(World world, int x, int y, int z) {
		for (int dx = x - 4; dx <= x + 4; dx++) {
			for (int dy = y; dy <= y + 1; dy++) {
				for (int dz = z - 4; dz <= z + 4; dz++) {
					if (world.getBlock(dx, dy, dz).getMaterial() == Material.water) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
