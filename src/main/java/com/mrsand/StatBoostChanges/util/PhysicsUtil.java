package com.mrsand.StatBoostChanges.util;

import java.util.List;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.tihyo.legends.management.LegendsHelper;
import com.tihyo.legends.management.PlayerHelper;
import com.tihyo.legends.management.properties.LegendsProperties;

import cpw.mods.fml.common.Loader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockGlass;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWeb;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class PhysicsUtil {

	public static void handlePhasingPhysics(EntityPlayer player) {
	    World world = player.worldObj;
	    
	    // We use the player's bounding box to find exactly which blocks they occupy.
	    // We shrink it slightly (0.05) so we don't count blocks we are just "touching."
	    AxisAlignedBB box = player.boundingBox.contract(0.05D, 0.05D, 0.05D);
	    
	    int minX = MathHelper.floor_double(box.minX);
	    int maxX = MathHelper.floor_double(box.maxX);
	    int minY = MathHelper.floor_double(box.minY);
	    int maxY = MathHelper.floor_double(box.maxY);
	    int minZ = MathHelper.floor_double(box.minZ);
	    int maxZ = MathHelper.floor_double(box.maxZ);
	
	    boolean isStuck = false;
	    boolean canPhase = false;
	    boolean onPorousFloor = false;
	
	    // Track for nudging
	    double targetX = player.posX;
	    double targetZ = player.posZ;
	    double bestDist = 999.0D;
	
	    // 1. COLLISION & SCANNING (Combined for efficiency)
	    for (int x = minX - 1; x <= maxX + 1; x++) {
	        for (int z = minZ - 1; z <= maxZ + 1; z++) {
	            for (int y = minY; y <= maxY + 1; y++) {
	                Block block = world.getBlock(x, y, z);
	                
	                // --- STUCK CHECK ---
	                // If any block inside our ACTUAL bounding box is solid and non-porous
	                if (x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ) {
	                    if (block.getMaterial().isSolid() && !PhysicsUtil.isBlockPorous(block)) {
	                        isStuck = true;
	                    }
	                }
	
	                // --- PHASING SCAN ---
	                if (PhysicsUtil.isBlockPorous(block)) {
	                    canPhase = true;
	                }
	
	                // Check for 1-block gaps or air nearby
	                Block feetBlock = world.getBlock(x, MathHelper.floor_double(player.posY), z);
	                Block headBlock = world.getBlock(x, MathHelper.floor_double(player.posY + 1.0D), z);
	                
	                boolean isGap = (feetBlock.getMaterial() == Material.air || PhysicsUtil.isBlockPorous(feetBlock)) && 
	                                (headBlock.getMaterial().isSolid() && !PhysicsUtil.isBlockPorous(headBlock));
	                boolean isSafe = (feetBlock.getMaterial() == Material.air && headBlock.getMaterial() == Material.air);
	
	                if (isGap || isSafe) {
	                    canPhase = true;
	                    double dSq = player.getDistanceSq(x + 0.5D, player.posY, z + 0.5D);
	                    if (dSq < bestDist) {
	                        bestDist = dSq;
	                        targetX = x + 0.5D;
	                        targetZ = z + 0.5D;
	                    }
	                }
	
	                // Porous Floor Check (py - 1)
	                if (y == MathHelper.floor_double(player.posY - 0.1D) && PhysicsUtil.isBlockPorous(block)) {
	                    onPorousFloor = true;
	                }
	            }
	        }
	    }
	
	    // 2. PHYSICS EXECUTION
	    if (canPhase || onPorousFloor || isStuck) {
	        player.noClip = true;
	
	        // Nudge toward openings
	        if (canPhase && bestDist > 0.1D) {
	            player.motionX += (targetX - player.posX) * 0.05D;
	            player.motionZ += (targetZ - player.posZ) * 0.05D;
	        }
	
	        // Vertical Logic
	        if (player.isSneaking()) {
	            player.motionY = -0.15D;
	        } 
	        else if (player.isJumping) { // isJumping
	            player.motionY = 0.2D;
	        } 
	        else if (isStuck) {
	            // THE ANTI-FLICKER DRIFT:
	            // Constant upward pressure ensures we break out of floors.
	            player.motionY = 0.12D; 
	            
	            // If stuck in a floor, provide a hard nudge to exit the block faster
	            if (world.isAirBlock(MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posY + 1.5D), MathHelper.floor_double(player.posZ))) {
	                player.motionY = 0.2D;
	            }
	        } 
	        else {
	            player.motionY = 0.0D; // Neutral buoyancy
	        }
	        return;
	    }
	
	// 3. CLEANUP
	    if (!player.capabilities.isCreativeMode) {
	        player.noClip = false;
	    }
	}

	/**
	 * Mist-form phasing (original BV buoyancy + L8 always-noClip).
	 * Hover at foot level (motionY=0); sneak to sink; jump to rise.
	 * Stuck escape ignores sole-overlap with the floor under always-noClip.
	 */
	public static void handleMistPhasing(EntityPlayer player) {
		if (player == null || player.worldObj == null) return;
		World world = player.worldObj;

		AxisAlignedBB box = player.boundingBox.contract(0.05D, 0.05D, 0.05D);
		int minX = MathHelper.floor_double(box.minX);
		int maxX = MathHelper.floor_double(box.maxX);
		int minY = MathHelper.floor_double(box.minY);
		int maxY = MathHelper.floor_double(box.maxY);
		int minZ = MathHelper.floor_double(box.minZ);
		int maxZ = MathHelper.floor_double(box.maxZ);
		// Don't treat the block under the soles as "stuck" (always-noClip sinks slightly).
		int stuckMinY = MathHelper.floor_double(player.posY + 0.2D);

		boolean isStuck = false;
		boolean canPhase = false;
		boolean onPorousFloor = false;
		double targetX = player.posX;
		double targetZ = player.posZ;
		double bestDist = 999.0D;

		for (int x = minX - 1; x <= maxX + 1; x++) {
			for (int z = minZ - 1; z <= maxZ + 1; z++) {
				for (int y = minY; y <= maxY + 1; y++) {
					Block block = world.getBlock(x, y, z);

					if (x >= minX && x <= maxX && y >= stuckMinY && y <= maxY && z >= minZ && z <= maxZ) {
						if (block.getMaterial().isSolid() && !isBlockPorous(block)) {
							isStuck = true;
						}
					}

					if (isBlockPorous(block)) {
						canPhase = true;
					}

					Block feetBlock = world.getBlock(x, MathHelper.floor_double(player.posY), z);
					Block headBlock = world.getBlock(x, MathHelper.floor_double(player.posY + 1.0D), z);
					boolean isGap = (feetBlock.getMaterial() == Material.air || isBlockPorous(feetBlock))
							&& (headBlock.getMaterial().isSolid() && !isBlockPorous(headBlock));
					boolean isSafe = feetBlock.getMaterial() == Material.air && headBlock.getMaterial() == Material.air;
					if (isGap || isSafe) {
						canPhase = true;
						double dSq = player.getDistanceSq(x + 0.5D, player.posY, z + 0.5D);
						if (dSq < bestDist) {
							bestDist = dSq;
							targetX = x + 0.5D;
							targetZ = z + 0.5D;
						}
					}

					if (y == MathHelper.floor_double(player.posY - 0.1D) && isBlockPorous(block)) {
						onPorousFloor = true;
					}
				}
			}
		}

		if (player.isEntityInsideOpaqueBlock()) {
			isStuck = true;
		}

		player.noClip = true;

		if ((canPhase || onPorousFloor) && bestDist > 0.1D && bestDist < 4.0D) {
			player.motionX += (targetX - player.posX) * 0.05D;
			player.motionZ += (targetZ - player.posZ) * 0.05D;
		}

		// Vertical: hover unless sneak/jump/stuck (flight lift stays cancelled)
		if (player.isSneaking()) {
			player.motionY = StatBoostConfig.mistSinkSpeed;
		} else if (player.isJumping) {
			player.motionY = StatBoostConfig.mistJumpSpeed;
		} else if (isStuck) {
			player.motionY = 0.12D;
			if (world.isAirBlock(
					MathHelper.floor_double(player.posX),
					MathHelper.floor_double(player.posY + 1.5D),
					MathHelper.floor_double(player.posZ))) {
				player.motionY = 0.2D;
			}
		} else {
			player.motionY = 0.0D; // Neutral buoyancy — hover; shift to sink
		}

		applyMistHorizontalSpeed(player);
	}

	/** WASD push + speed cap while misted (config-tuned). */
	private static void applyMistHorizontalSpeed(EntityPlayer player) {
		float forward = player.moveForward;
		float strafe = player.moveStrafing;
		if (forward != 0.0F || strafe != 0.0F) {
			float len = MathHelper.sqrt_float(forward * forward + strafe * strafe);
			if (len < 1.0E-4F) return;
			forward /= len;
			strafe /= len;
			float yaw = player.rotationYaw * (float) Math.PI / 180.0F;
			double sin = MathHelper.sin(yaw);
			double cos = MathHelper.cos(yaw);
			double speed = StatBoostConfig.mistHorizontalSpeed;
			player.motionX += (strafe * cos - forward * sin) * speed;
			player.motionZ += (forward * cos + strafe * sin) * speed;
		}

		double max = StatBoostConfig.mistMaxHorizontalSpeed;
		if (max <= 0.0D) return;
		double horiz = Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
		if (horiz > max) {
			double scale = max / horiz;
			player.motionX *= scale;
			player.motionZ *= scale;
		}
	}

	/** Re-assert after Legends LivingUpdate clears noClip on non-phasing players. */
	public static void ensureMistNoClip(EntityPlayer player) {
		if (player == null) return;
		player.noClip = true;
	}

	/** Maximum horizontal humanoid transvection speed in blocks per tick. True Form is unchanged. */
	public static final float HUMANOID_TRANSVECTION_HOVER_SPEED = 0.06F;

	/** Minimum gap between transvection feet and the floor, in blocks. */
	public static final double TRANSVECTION_GROUND_CLEARANCE = 0.1D;

	/**
	 * Unmorphed airborne humanoid transvection. True Form and other morphs stay stock.
	 * Grounded players walk normally even while transvection stays on.
	 */
	public static boolean isHumanoidTransvectionHover(EntityPlayer player) {
		if (player == null || !Loader.isModLoaded("legends")) return false;
		if (player.onGround) return false;
		if (player.capabilities != null && player.capabilities.isFlying) return false;
		try {
			if (com.tihyo.legends.morph.MorphHelper.isMorphed(player)
					|| com.tihyo.legends.morph.MorphHelper.isDraculaTrueForm(player)) {
				return false;
			}
			Object tv = LegendsProperties.TRANSVECTION.get(player);
			return tv instanceof Boolean && ((Boolean) tv).booleanValue();
		} catch (Throwable ignored) {
			return false;
		}
	}

	/** Cap humanoid hover motion to {@link #HUMANOID_TRANSVECTION_HOVER_SPEED}. */
	public static void clampHumanoidTransvectionSpeed(EntityPlayer player) {
		if (!isHumanoidTransvectionHover(player)) return;
		double max = HUMANOID_TRANSVECTION_HOVER_SPEED;
		double horiz = Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
		if (horiz > max && horiz > 1.0E-12D) {
			double scale = max / horiz;
			player.motionX *= scale;
			player.motionZ *= scale;
		}
	}

	/**
	 * Transvection: sneak alone sinks, jump alone rises. Sneak+jump locks altitude
	 * so only horizontal movement remains (Legends skips hover lock while sneaking).
	 */
	public static void tickTransvectionAltitudeLock(EntityPlayer player) {
		if (player == null || !Loader.isModLoaded("legends")) return;
		Boolean active = (Boolean) LegendsProperties.TRANSVECTION.get(player);
		if (active == null || !active.booleanValue()) return;
		if (player.capabilities != null && player.capabilities.isFlying) return;
		if (player.isSneaking() && player.isJumping) {
			player.motionY = 0.0D;
		}
	}

	/**
	 * LivingUpdate, before vanilla travel: if the next move would put the feet
	 * inside {@link #TRANSVECTION_GROUND_CLEARANCE}, stop the descent.
	 * Also lift immediately when already too close or inside the floor.
	 */
	public static void tickTransvectionGroundClearanceBeforeMove(EntityPlayer player) {
		applyTransvectionGroundClearance(player, true);
	}

	/**
	 * PlayerTick END, after movement: snap back up if travel still left the
	 * player on or inside the floor.
	 */
	public static void tickTransvectionGroundClearanceAfterMove(EntityPlayer player) {
		applyTransvectionGroundClearance(player, false);
	}

	private static void applyTransvectionGroundClearance(EntityPlayer player, boolean predictNextMove) {
		if (player == null || player.worldObj == null || player.boundingBox == null) return;
		if (!Loader.isModLoaded("legends")) return;
		double clearance = TRANSVECTION_GROUND_CLEARANCE;
		if (player.capabilities != null && player.capabilities.isFlying) return;
		try {
			Object tv = LegendsProperties.TRANSVECTION.get(player);
			if (!(tv instanceof Boolean) || !((Boolean) tv).booleanValue()) return;
		} catch (Throwable ignored) {
			return;
		}

		double surface = findTransvectionGroundSurface(player);
		if (Double.isNaN(surface)) return;

		double feet = player.boundingBox.minY;
		double minFeet = surface + clearance;
		double nextFeet = predictNextMove ? feet + player.motionY : feet;
		if (feet + 1.0E-4D >= minFeet && nextFeet + 1.0E-4D >= minFeet) {
			if (player.onGround && feet < minFeet + 0.05D) {
				player.onGround = false;
			}
			return;
		}

		if (predictNextMove && feet + 1.0E-4D >= minFeet && player.motionY < 0.0D) {
			player.motionY = minFeet - feet;
			if (player.motionY > 0.0D) player.motionY = 0.0D;
			player.fallDistance = 0.0F;
			player.onGround = false;
			return;
		}

		double targetPosY = player.posY + (minFeet - feet);
		snapTransvectionFeet(player, targetPosY);
	}

	/** Highest solid surface under the player's feet, or {@code NaN} if none is close. */
	private static double findTransvectionGroundSurface(EntityPlayer player) {
		AxisAlignedBB bb = player.boundingBox;
		AxisAlignedBB probe = AxisAlignedBB.getBoundingBox(
				bb.minX + 0.001D,
				bb.minY - 3.0D,
				bb.minZ + 0.001D,
				bb.maxX - 0.001D,
				bb.minY + 1.0D,
				bb.maxZ - 0.001D);
		List colliding = player.worldObj.getCollidingBoundingBoxes(player, probe);
		if (colliding == null || colliding.isEmpty()) return Double.NaN;
		double best = Double.NaN;
		for (int i = 0; i < colliding.size(); i++) {
			Object raw = colliding.get(i);
			if (!(raw instanceof AxisAlignedBB)) continue;
			AxisAlignedBB box = (AxisAlignedBB) raw;
			if (box.maxY > bb.minY + 1.0D) continue;
			if (Double.isNaN(best) || box.maxY > best) {
				best = box.maxY;
			}
		}
		return best;
	}

	private static void snapTransvectionFeet(EntityPlayer player, double targetPosY) {
		double dy = targetPosY - player.posY;
		player.posY = targetPosY;
		player.boundingBox.offset(0.0D, dy, 0.0D);
		if (player.motionY < 0.0D) {
			player.motionY = 0.0D;
		}
		player.fallDistance = 0.0F;
		player.onGround = false;
		player.isCollidedVertically = false;
	}

	/** NBT: post-ability hover grace after Slam/Storm/teleport/etc. */
	public static final String NBT_TV_BAT_GRACE = "bvTvBatHoverGrace";
	/** Set while Castlevania mid-teleport noClip is active; cleared after safe eject. */
	public static final String NBT_DRACULA_TELEPORT_CLIP = "bvDraculaTeleportClip";
	/** NBT: frozen hover Y while a Legends ability interrupts Transvection physics. */
	public static final String NBT_TV_BAT_HOLD_Y = "bvTvBatHoldY";
	/** Hold hover this many ticks after ability flags clear (Horror re-lock gap). */
	private static final int TV_ABILITY_GRACE_TICKS = 25;
	/** Y jumps larger than this are treated as ability teleports (re-anchor, don't snap back). */
	private static final double TV_ABILITY_TELEPORT_DELTA = 0.75D;

	/**
	 * LivingUpdate: while Transvection + Legends ability interaction, freeze anchor Y
	 * and cancel downward motion (Bat Slam, Castlevania teleport, anim overrides, …).
	 */
	public static void tickTransvectionDuringBatAbilities(EntityPlayer player) {
		if (player == null || player.worldObj == null || !Loader.isModLoaded("legends")) return;
		if (!updateTvAbilityGrace(player)) {
			player.getEntityData().removeTag(NBT_TV_BAT_HOLD_Y);
			return;
		}
		if (player.capabilities != null && player.capabilities.isFlying) return;
		if (player.isSneaking()) {
			player.getEntityData().removeTag(NBT_TV_BAT_HOLD_Y);
			return;
		}
		if (!player.getEntityData().hasKey(NBT_TV_BAT_HOLD_Y)) {
			player.getEntityData().setDouble(NBT_TV_BAT_HOLD_Y, player.posY);
		}
		if (player.motionY < 0.0D) {
			player.motionY = 0.0D;
		}
		player.fallDistance = 0.0F;
	}

	/**
	 * PlayerTick END: restore gravity-sunk Y, but re-anchor when Legends teleports the player.
	 */
	public static void tickTransvectionBatHoverEnd(EntityPlayer player) {
		if (player == null || player.worldObj == null || !Loader.isModLoaded("legends")) return;
		if (!shouldHoldTvAbilityHover(player)) {
			player.getEntityData().removeTag(NBT_TV_BAT_HOLD_Y);
			return;
		}
		if (player.capabilities != null && player.capabilities.isFlying) return;
		if (player.isSneaking()) {
			player.getEntityData().removeTag(NBT_TV_BAT_HOLD_Y);
			return;
		}
		if (player.getEntityData().hasKey(NBT_TV_BAT_HOLD_Y)) {
			double holdY = player.getEntityData().getDouble(NBT_TV_BAT_HOLD_Y);
			double dy = player.posY - holdY;
			if (Math.abs(dy) > TV_ABILITY_TELEPORT_DELTA) {
				// Castlevania teleport / ability move — follow new altitude.
				player.getEntityData().setDouble(NBT_TV_BAT_HOLD_Y, player.posY);
			} else if (dy < -1.0E-3D) {
				forcePlayerY(player, holdY);
			}
		}
		if (player.motionY < 0.0D) {
			player.motionY = 0.0D;
		}
		player.fallDistance = 0.0F;
		player.onGround = false;
	}

	private static void forcePlayerY(EntityPlayer player, double holdY) {
		double x = player.posX;
		double z = player.posZ;
		float yaw = player.rotationYaw;
		float pitch = player.rotationPitch;
		player.motionY = 0.0D;
		player.fallDistance = 0.0F;
		player.onGround = false;
		if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) {
			EntityPlayerMP mp = (EntityPlayerMP) player;
			if (mp.playerNetServerHandler != null) {
				mp.playerNetServerHandler.setPlayerLocation(x, holdY, z, yaw, pitch);
				return;
			}
		}
		player.setPosition(x, holdY, z);
		player.lastTickPosY = holdY;
		player.prevPosY = holdY;
	}

	/** @return true while Transvection should suppress ability-induced fall */
	private static boolean updateTvAbilityGrace(EntityPlayer player) {
		Boolean active = (Boolean) LegendsProperties.TRANSVECTION.get(player);
		if (active == null || !active.booleanValue()) {
			player.getEntityData().removeTag(NBT_TV_BAT_GRACE);
			return false;
		}
		boolean busy = isLegendsAbilityInterruptingHover(player);
		int grace = player.getEntityData().getInteger(NBT_TV_BAT_GRACE);
		if (busy) {
			grace = TV_ABILITY_GRACE_TICKS;
			player.getEntityData().setInteger(NBT_TV_BAT_GRACE, grace);
		} else if (grace > 0) {
			grace--;
			if (grace > 0) {
				player.getEntityData().setInteger(NBT_TV_BAT_GRACE, grace);
			} else {
				player.getEntityData().removeTag(NBT_TV_BAT_GRACE);
			}
		}
		return busy || grace > 0;
	}

	/**
	 * Legends cast/anim windows that skip Horror hover or override levitation pose
	 * (Bat Slam/Storm/Swarm, Castlevania teleport, general {@code isInAnimation}, etc.).
	 */
	public static boolean isLegendsAbilityInterruptingHover(EntityPlayer player) {
		if (player == null || !Loader.isModLoaded("legends")) return false;
		if (isBatAbilityActive(player)) return true;
		if (intProp(LegendsProperties.DRACULA_TELEPORT, player) > 0) return true;
		try {
			if (intProp(LegendsProperties.DRAKYULA_TELEPORT, player) > 0) return true;
		} catch (Throwable ignored) {
		}
		try {
			if (PlayerHelper.isInAnimation(player)) return true;
		} catch (Throwable ignored) {
		}
		try {
			if (PlayerHelper.overrideFlyingAnimation(player)) return true;
		} catch (Throwable ignored) {
		}
		return false;
	}

	public static boolean shouldHoldTvAbilityHover(EntityPlayer player) {
		if (player == null || !Loader.isModLoaded("legends")) return false;
		Boolean active = (Boolean) LegendsProperties.TRANSVECTION.get(player);
		if (active == null || !active.booleanValue()) return false;
		return isLegendsAbilityInterruptingHover(player) || getTvBatGrace(player) > 0;
	}

	/** @deprecated use {@link #shouldHoldTvAbilityHover} */
	public static boolean shouldHoldTvBatHover(EntityPlayer player) {
		return shouldHoldTvAbilityHover(player);
	}

	public static boolean isBatAbilityActive(EntityPlayer player) {
		return intProp(LegendsProperties.BAT_SLAM, player) > 0
				|| intProp(LegendsProperties.BAT_STORM, player) > 0
				|| intProp(LegendsProperties.BAT_SWARMING, player) > 0
				|| intProp(LegendsProperties.BAT_HORDE, player) > 0
				|| intProp(LegendsProperties.BAT_ATTACK, player) > 0;
	}

	/**
	 * Mid Castlevania teleport: noClip while moving (timer {@code 1..165}), then mist-style
	 * {@link #ejectFromSolidsIfNeeded} when the phase ends so the player is not stuck in solids.
	 * Call from player tick START (client + server) like mist phasing.
	 */
	public static void tickDraculaTeleportPhasing(EntityPlayer player) {
		if (player == null || player.worldObj == null || !Loader.isModLoaded("legends")) return;
		boolean moving = LegendsAbilityBridge.isDraculaTeleportMoving(player);
		boolean wasClip = player.getEntityData().getBoolean(NBT_DRACULA_TELEPORT_CLIP);
		if (moving) {
			player.noClip = true;
			player.getEntityData().setBoolean(NBT_DRACULA_TELEPORT_CLIP, true);
			return;
		}
		if (!wasClip) return;
		// Phase ended — eject like mist end.
		if (!ejectFromSolidsIfNeeded(player, true)) {
			player.noClip = true;
			return;
		}
		player.getEntityData().setBoolean(NBT_DRACULA_TELEPORT_CLIP, false);
		if (!player.capabilities.isCreativeMode) {
			player.noClip = false;
		}
	}

	public static int getTvBatGrace(EntityPlayer player) {
		return player != null ? player.getEntityData().getInteger(NBT_TV_BAT_GRACE) : 0;
	}

	private static int intProp(LegendsProperties prop, EntityPlayer player) {
		Object o = prop.get(player);
		return o instanceof Integer ? ((Integer) o).intValue() : 0;
	}

	/** Default human standing height used when bat morph hitbox has not expanded yet. */
	private static final float HUMAN_WIDTH = 0.6F;
	private static final float HUMAN_HEIGHT = 1.8F;

	/**
	 * Coffin leave / mist-style: find nearest 2-high air with solid floor near an origin.
	 * Returned coords are the feet air cell (stand on top of block at y-1).
	 * Skips the avoided column when avoidY &gt;= 0 (typically the coffin block).
	 */
	public static ChunkCoordinates findSafeStandNear(World world, EntityPlayer player,
			int ox, int oy, int oz, int radius,
			int avoidX, int avoidY, int avoidZ) {
		if (world == null) return null;

		double bestDistSq = -1.0D;
		ChunkCoordinates best = null;
		double originX = ox + 0.5D;
		double originY = oy;
		double originZ = oz + 0.5D;

		for (int x = ox - radius; x <= ox + radius; x++) {
			for (int z = oz - radius; z <= oz + radius; z++) {
				for (int y = oy - 2; y <= oy + 4; y++) {
					if (avoidY >= 0 && x == avoidX && z == avoidZ && (y == avoidY || y == avoidY + 1)) {
						continue;
					}
					if (!isTwoHighStand(world, x, y, z)) continue;

					double dx = (x + 0.5D) - originX;
					double dy = y - originY;
					double dz = (z + 0.5D) - originZ;
					double distSq = dx * dx + dy * dy + dz * dz;
					// Prefer same/adjacent Y to nest, then closer XZ.
					double score = distSq + (Math.abs(y - oy) * 2.0D);
					if (best == null || score < bestDistSq) {
						bestDistSq = score;
						best = new ChunkCoordinates(x, y, z);
					}
				}
			}
		}
		return best;
	}

	/** True if (x,y,z) and (x,y+1,z) are air and (x,y-1,z) is a solid/opaque non-coffin floor. */
	public static boolean isTwoHighStand(World world, int x, int y, int z) {
		if (world == null) return false;
		if (!world.isAirBlock(x, y, z) || !world.isAirBlock(x, y + 1, z)) return false;
		Block floor = world.getBlock(x, y - 1, z);
		if (floor == null || floor.getMaterial() == Material.air) return false;
		if (isHorrorCoffinBlock(floor) || isHorrorCoffinBlock(world.getBlock(x, y, z))) return false;
		// Skip columns that still contain a coffin (2-block beds).
		for (int cy = y - 1; cy <= y + 2; cy++) {
			if (isHorrorCoffinBlock(world.getBlock(x, cy, z))) return false;
		}
		return floor.getMaterial().isSolid() || floor.isOpaqueCube();
	}

	private static boolean isHorrorCoffinBlock(Block block) {
		if (block == null) return false;
		String name = block.getClass().getName();
		return name.startsWith("com.tihyo.horror.blocks.BlockCoffin");
	}

	/**
	 * Place player standing in a safe feet-air cell. Uses posY = feetY + yOffset
	 * (Legends/Forge standing convention), unlike raw mist {@link #ejectFromSolidsIfNeeded}
	 * which passes block Y straight into setPosition.
	 */
	public static boolean teleportToSafeStand(EntityPlayer player, ChunkCoordinates feetAir) {
		return teleportToSafeStand(player, feetAir, true);
	}

	/**
	 * @param zeroMotion false for client double-Y corrections so walk/look are not frozen each snap
	 */
	public static boolean teleportToSafeStand(EntityPlayer player, ChunkCoordinates feetAir, boolean zeroMotion) {
		if (player == null || player.worldObj == null || feetAir == null) return false;
		float yOff = player.yOffset;
		if (yOff < 0.5F) {
			yOff = 1.62F;
		}
		double x = feetAir.posX + 0.5D;
		double y = feetAir.posY + yOff;
		double z = feetAir.posZ + 0.5D;
		player.ySize = 0.0F;
		player.setPosition(x, y, z);
		player.fallDistance = 0.0F;
		player.onGround = true;
		if (zeroMotion) {
			player.motionX = 0.0D;
			player.motionY = 0.0D;
			player.motionZ = 0.0D;
		}
		return true;
	}

	/**
	 * After coffin leave placement: if still colliding/inside opaque, mist-search a safe stand
	 * near the nest and teleport with correct yOffset.
	 * @return true if a teleport was performed; false if already safe or no spot found
	 */
	public static boolean ejectFromSolidsCoffinLeave(EntityPlayer player, int nestX, int nestY, int nestZ) {
		if (player == null || player.worldObj == null) return false;

		// Standing entity Y includes yOffset (teleportToSafeStand); mist path does not.
		boolean stuck = player.isEntityInsideOpaqueBlock() || needsSolidEject(player, true, true);
		AxisAlignedBB bb = player.boundingBox;
		if (!stuck && bb != null) {
			// Feet inside a solid block → buried.
			int feetBlock = MathHelper.floor_double(bb.minY + 0.01D);
			Block atFeet = player.worldObj.getBlock(MathHelper.floor_double(player.posX), feetBlock,
					MathHelper.floor_double(player.posZ));
			if (atFeet != null && atFeet.getMaterial() != Material.air
					&& (atFeet.getMaterial().isSolid() || atFeet.isOpaqueCube())) {
				stuck = true;
			}
		}
		if (!stuck) return false;

		int ox = nestX;
		int oy = nestY;
		int oz = nestZ;
		if (oy < 0) {
			ox = MathHelper.floor_double(player.posX);
			oy = MathHelper.floor_double(player.posY - player.yOffset);
			oz = MathHelper.floor_double(player.posZ);
		}

		ChunkCoordinates stand = findSafeStandNear(player.worldObj, player, ox, oy, oz, 5, nestX, nestY, nestZ);
		if (stand == null) {
			stand = findSafeStandNear(player.worldObj, player,
					MathHelper.floor_double(player.posX),
					MathHelper.floor_double(player.posY - player.yOffset),
					MathHelper.floor_double(player.posZ),
					5, nestX, nestY, nestZ);
		}
		if (stand == null) {
			player.noClip = true;
			return false;
		}
		teleportToSafeStand(player, stand);
		return true;
	}

	/**
	 * After mist/bat exit: if embedded, teleport to nearest 2-high air with solid floor.
	 * Prefer calling after human hitbox is restored (bat is 0.8 tall and fits in 1-high gaps).
	 * @return true if safe (or not stuck); false if still stuck (kept noClip for retry)
	 */
	public static boolean ejectFromSolidsIfNeeded(EntityPlayer player) {
		return ejectFromSolidsIfNeeded(player, false);
	}

	/**
	 * @param forceHumanSize treat as 0.6×1.8 even if entity BB is still bat-sized (post-demorph lag)
	 */
	@SuppressWarnings("unchecked")
	public static boolean ejectFromSolidsIfNeeded(EntityPlayer player, boolean forceHumanSize) {
		if (player == null || player.worldObj == null) return true;
		World world = player.worldObj;

		if (!needsSolidEject(player, forceHumanSize)) {
			return true;
		}

		int px = MathHelper.floor_double(player.posX);
		int py = MathHelper.floor_double(player.posY);
		int pz = MathHelper.floor_double(player.posZ);

		double bestGroundedDistSq = -1.0D;
		double gX = 0, gY = 0, gZ = 0;
		boolean foundGrounded = false;

		for (int x = px - 5; x <= px + 5; x++) {
			for (int z = pz - 5; z <= pz + 5; z++) {
				for (int y = py - 2; y <= py + 4; y++) {
					if (!world.isAirBlock(x, y, z) || !world.isAirBlock(x, y + 1, z)) continue;

					Block floor = world.getBlock(x, y - 1, z);
					boolean hasGround = floor.getMaterial().isSolid() || floor.isOpaqueCube();
					if (!hasGround) continue; // final snap must stand on solid/opaque

					double dx = (x + 0.5D) - player.posX;
					double dy = y - player.posY;
					double dz = (z + 0.5D) - player.posZ;
					double distSq = dx * dx + dy * dy + dz * dz;
					if (!foundGrounded || distSq < bestGroundedDistSq) {
						bestGroundedDistSq = distSq;
						gX = x + 0.5D;
						gY = y;
						gZ = z + 0.5D;
						foundGrounded = true;
					}
				}
			}
		}

		if (foundGrounded) {
			player.setPositionAndUpdate(gX, gY, gZ);
			return true;
		}

		player.noClip = true;
		return false;
	}

	@SuppressWarnings("unchecked")
	private static boolean needsSolidEject(EntityPlayer player, boolean forceHumanSize) {
		return needsSolidEject(player, forceHumanSize, false);
	}

	/**
	 * @param entityYIncludesOffset true after coffin leave / teleportToSafeStand (posY = feet + yOffset).
	 *        Mist demorph leaves entity Y at block feet and must keep this false.
	 */
	@SuppressWarnings("unchecked")
	private static boolean needsSolidEject(EntityPlayer player, boolean forceHumanSize,
			boolean entityYIncludesOffset) {
		if (player.isEntityInsideOpaqueBlock()) return true;

		float yOff = player.yOffset;
		if (entityYIncludesOffset && yOff < 0.5F) {
			yOff = 1.62F;
		}
		double feetY = entityYIncludesOffset ? (player.posY - yOff) : player.posY;
		int fx = MathHelper.floor_double(player.posX);
		int fy = MathHelper.floor_double(feetY);
		int fz = MathHelper.floor_double(player.posZ);
		World world = player.worldObj;
		// Always require 2-high standing room for human/post-bat; bat BB alone would miss 1-high gaps.
		if (!world.isAirBlock(fx, fy, fz) || !world.isAirBlock(fx, fy + 1, fz)) {
			return true;
		}

		AxisAlignedBB box = player.boundingBox;
		if (forceHumanSize || (box != null && (box.maxY - box.minY) < 1.5D)) {
			double hw = HUMAN_WIDTH * 0.5D;
			box = AxisAlignedBB.getBoundingBox(
					player.posX - hw, feetY, player.posZ - hw,
					player.posX + hw, feetY + HUMAN_HEIGHT, player.posZ + hw);
		}
		List colliding = world.getCollidingBoundingBoxes(player, box);
		return colliding != null && !colliding.isEmpty();
	}

	public static boolean isBlockPorous(Block block) {
		return 
				//				block instanceof net.minecraft.block.BlockFence || 
				block instanceof net.minecraft.block.BlockPane || // Glass panes & Iron bars
				block instanceof net.minecraft.block.BlockDoor || 
				block instanceof net.minecraft.block.BlockTrapDoor ||
				block instanceof net.minecraft.block.BlockWeb ||
				block instanceof net.minecraft.block.BlockLeaves ||
				block instanceof BlockGlass || 
				block instanceof BlockStainedGlass ||
				block instanceof BlockStainedGlassPane;
		//				block instanceof BlockWall;
	}

	private static boolean isPathPassable(World world, EntityPlayer player, int tx, int tz) {
		int px = MathHelper.floor_double(player.posX);
		int py = MathHelper.floor_double(player.posY);
		int pz = MathHelper.floor_double(player.posZ);
	
		// Get the blocks the player is currently occupying or about to occupy
		// We check the path by looking at the blocks between current (px, pz) and target (tx, tz)
		int stepX = Integer.compare(tx, px);
		int stepZ = Integer.compare(tz, pz);
	
		// We check the "Intervening" blocks
		for (int ix = px; ix != tx + stepX; ix += (stepX == 0 ? 1 : stepX)) {
			for (int iz = pz; iz != tz + stepZ; iz += (stepZ == 0 ? 1 : stepZ)) {
	
				Block bFeet = world.getBlock(ix, py, iz);
				Block bHead = world.getBlock(ix, py + 1, iz);
	
				// LOGIC: Is this specific 1x2 column "Passable"?
				// - FULL PHASE: Both blocks are Porous or Air.
				// - SQUEEZE: Bottom is Porous/Air, Top is Solid.
				// - BLOCKED: Bottom is a Solid non-porous block.
	
				boolean feetPassable = (bFeet.getMaterial() == Material.air || isBlockPorous(bFeet));
	
				if (!feetPassable) return false; // If feet are blocked by solid stone, the mist stops.
	
				// If the code reaches here, the feet are clear. 
				// We don't care if the head is solid (that's the squeeze) 
				// but we MUST ensure the head isn't a "Forbidden" solid like Obsidian or Bedrock if you want.
	
				if (stepX == 0 && stepZ == 0) break; // Safety break
			}
			if (stepX == 0) break; // Safety break
		}
		return true;
	}

	/** Exact Legends 5 {@code LegendsMathHelper.rayTrace}: getPosition + getLook. */
	public static MovingObjectPosition rayTrace(EntityLivingBase entity, double distance, float partialTicks) {
		Vec3 vec3 = entity.getPosition(partialTicks);
		Vec3 vec31 = entity.getLook(partialTicks);
		Vec3 vec32 = vec3.addVector(vec31.xCoord * distance, vec31.yCoord * distance, vec31.zCoord * distance);
		return entity.worldObj.func_147447_a(vec3, vec32, false, false, true);
	}

	/** Exact Legends 5 {@code LegendsHelper.getTargetFromCrosshairs}. */
	public static EntityLivingBase getTargetFromCrosshairs(EntityPlayer player, float partialTicks, double distance) {
		double d0 = distance;
		MovingObjectPosition posHit = rayTrace((EntityLivingBase) player, d0, partialTicks);
		double d1 = d0;
		Vec3 vec3 = player.getPosition(partialTicks);
		Vec3 vec31 = player.getLook(partialTicks);
		Vec3 vec32 = vec3.addVector(vec31.xCoord * d0, vec31.yCoord * d0, vec31.zCoord * d0);
		Entity pointedEntity = null;
		Vec3 vec33 = null;
		float f1 = 1.0F;
		List<Entity> list = player.worldObj.getEntitiesWithinAABBExcludingEntity((Entity) player, player.boundingBox
				.addCoord(vec31.xCoord * d0, vec31.yCoord * d0, vec31.zCoord * d0).expand(f1, f1, f1));
		double d2 = d1;
		for (int i = 0; i < list.size(); i++) {
			Entity entity = list.get(i);
			if (entity.canBeCollidedWith()) {
				float f2 = entity.getCollisionBorderSize();
				AxisAlignedBB axisalignedbb = entity.boundingBox.expand(f2, f2, f2);
				MovingObjectPosition movingobjectposition = axisalignedbb.calculateIntercept(vec3, vec32);
				if (axisalignedbb.isVecInside(vec3)) {
					if (0.0D < d2 || d2 == 0.0D) {
						pointedEntity = entity;
						vec33 = (movingobjectposition == null) ? vec3 : movingobjectposition.hitVec;
						d2 = 0.0D;
					}
				} else if (movingobjectposition != null) {
					double d3 = vec3.distanceTo(movingobjectposition.hitVec);
					if (d3 < d2 || d2 == 0.0D)
						if (entity == player.ridingEntity && !entity.canRiderInteract()) {
							if (d2 == 0.0D) {
								pointedEntity = entity;
								vec33 = movingobjectposition.hitVec;
							}
						} else {
							pointedEntity = entity;
							vec33 = movingobjectposition.hitVec;
							d2 = d3;
						}
				}
			}
		}
		if (pointedEntity != null && (d2 < d1 || posHit == null))
			posHit = new MovingObjectPosition(pointedEntity, vec33);
		if (posHit != null)
			if (posHit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY)
				if (posHit.entityHit instanceof EntityLivingBase)
					return (EntityLivingBase) posHit.entityHit;
		return null;
	}

	/**
	 * Prefer {@link LegendsHelper#getTarget} for mastery — it syncs {@code CURRENT_TARGET_ID}.
	 * This local copy matches Legends 5 crosshair math for other BV call sites.
	 */
	public static EntityLivingBase getTarget(EntityPlayer player, double distance) {
		return LegendsHelper.getTarget(player, distance);
	}

	public static boolean isMobLookingAtPlayer(EntityLivingBase mob, EntityPlayer player, double angleTolerance) {
		// 1. Calculate the vector from the Mob's eyes to the Player's eyes
		// We normalize it so it has a length of 1.0
		Vec3 mobPos = Vec3.createVectorHelper(mob.posX, mob.posY + mob.getEyeHeight(), mob.posZ);
		Vec3 playerPos = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
	
		Vec3 targetVec = playerPos.subtract(mobPos).normalize();
	
		// 2. Get the Mob's ACTUAL head look vector (Using your custom code)
		Vec3 mobLookVec = PhysicsUtil.getHeadLookVec(mob).normalize();
	
		// 3. Dot Product: Compare the two vectors
		// 1.0 = Looking directly at you
		// 0.0 = Looking 90 degrees away
		// -1.0 = Looking directly opposite
		double dot = targetVec.dotProduct(mobLookVec);
	
		// 4. Check if the line of sight is clear (No walls)
		boolean canSee = mob.canEntityBeSeen(player);
	
		// 5. FINAL VERDICT: Must have clear LoS AND be facing the player
		return canSee && dot > angleTolerance;
	}

	public static Vec3 getHeadLookVec(EntityLivingBase entity) {
		float yaw = entity.rotationYawHead;
		float pitch = entity.rotationPitch;
		float f = 0.017453292F; // Degrees to Radians conversion
	
		// FIX: Removed " - (float)Math.PI"
		// This flips the vector 180 degrees to point forward
		float f1 = MathHelper.cos(-yaw * f);
		float f2 = MathHelper.sin(-yaw * f);
		float f3 = -MathHelper.cos(-pitch * f);
		float f4 = MathHelper.sin(-pitch * f);
	
		return Vec3.createVectorHelper((double) (f2 * f3), (double) f4, (double) (f1 * f3));
	}

}
