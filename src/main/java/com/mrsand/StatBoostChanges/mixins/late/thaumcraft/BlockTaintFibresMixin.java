package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import java.util.Random;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.common.handlers.ThaumcraftTaintHandler;
import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.mrsand.StatBoostChanges.util.TaintSurfaceHelper;
import com.mrsand.StatBoostChanges.util.VampireForestGrowth;

import de.teamlapen.vampirism.util.DifficultyCalculator;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import thaumcraft.common.blocks.BlockTaintFibres;
import thaumcraft.common.config.Config;

@Mixin(value = BlockTaintFibres.class, remap = false)
public abstract class BlockTaintFibresMixin {

	private static final ThreadLocal<World> SPREAD_WORLD = new ThreadLocal<World>();
	private static final ThreadLocal<int[]> SPREAD_POS = new ThreadLocal<int[]>();

	@Inject(method = "func_149670_a", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipTaintFibresForVampire(World world, int x, int y, int z, Entity entity, CallbackInfo ci) {
		if (entity instanceof EntityPlayer && GeneralUtil.isVampire((EntityPlayer) entity)) {
			ci.cancel();
		}
	}

	/**
	 * Before fibres overwrite a flower column: clear flower with no drops, then let TC place fibres/grass.
	 */
	@Inject(method = "spreadFibres", at = @At("HEAD"), remap = false)
	private static void bvClearFlowerBeforeFibreSpread(World world, int x, int y, int z,
			CallbackInfoReturnable<Boolean> cir) {
		if (world == null || world.isRemote) return;
		TaintSurfaceHelper.clearFlowerAtIfPresent(world, x, y, z);
	}

	/** Spore stalks: do not convert/spawn spores while a max-level Vampire Lord is nearby. */
	@Inject(method = "func_149674_a", at = @At("HEAD"), cancellable = true, remap = false)
	private void bvSkipSporeStalkTickNearLord(World world, int x, int y, int z, Random rand, CallbackInfo ci) {
		if (world == null || world.isRemote) return;
		if (DifficultyCalculator.hasMaxLevelVampireLordNearby(world, x, z, ThaumcraftTaintHandler.TAINT_PACIFY_RADIUS)) {
			ci.cancel();
		}
	}

	/**
	 * Never overwrite Vampire Forest. Capture position for spread boost near max-level lords.
	 */
	@Inject(method = "taintBiomeSpread", at = @At("HEAD"), cancellable = true, remap = false)
	private static void bvTaintSpreadHead(World world, int x, int y, int z, Random rand, Block block,
			CallbackInfo ci) {
		if (world != null && VampireForestGrowth.isVampireForestAt(world, x, z)) {
			ci.cancel();
			return;
		}
		SPREAD_WORLD.set(world);
		SPREAD_POS.set(new int[] { x, z });
	}

	@Inject(method = "taintBiomeSpread", at = @At("RETURN"), remap = false)
	private static void bvTaintSpreadReturn(World world, int x, int y, int z, Random rand, Block block,
			CallbackInfo ci) {
		SPREAD_WORLD.remove();
		SPREAD_POS.remove();
	}

	/**
	 * Stock chance: {@code nextInt(taintSpreadRate * 5) == 0}. Near a max-level lord within
	 * {@link VampireForestGrowth#FOREST_CONVERSION_RADIUS}, boost matches passive rates:
	 * overall ×1/5 then taint ×1/2 → effective multiplier = configMult / 10.
	 */
	@Redirect(
			method = "taintBiomeSpread",
			at = @At(value = "INVOKE", target = "Ljava/util/Random;nextInt(I)I"),
			remap = false)
	private static int bvFasterTaintSpreadNearLord(Random random, int bound) {
		int expected = Config.taintSpreadRate * 5;
		int useBound = bound;
		int mult = StatBoostConfig.vampireBiomeSpreadRateMultiplier;
		if (bound == expected && bound > 0) {
			World world = SPREAD_WORLD.get();
			int[] pos = SPREAD_POS.get();
			if (world != null && pos != null
					&& VampireForestGrowth.hasMaxLevelLordNearBlock(world, pos[0], pos[1])) {
				if (mult < 1) mult = 1;
				// Same as passive: /5 overall, /2 for taint → /10.
				int effMult = Math.max(1, mult / 10);
				useBound = Math.max(1, bound / effMult);
			}
		}
		return random.nextInt(useBound);
	}
}

