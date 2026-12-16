package com.mrsand.StatBoostChanges.common.handlers;

import com.mrsand.StatBoostChanges.util.GeneralUtil;
import com.mrsand.StatBoostChanges.util.VampireForestGrowth;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import de.teamlapen.vampirism.util.DifficultyCalculator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import thaumcraft.common.config.Config;

/**
 * Thaumcraft 4 taint & flux integration:
 * - When a max-level Vampire Lord is within {@link #TAINT_PACIFY_RADIUS} blocks (full-height AABB),
 *   all Thaumcraft {@code ITaintedMob} entities are pacified and cannot attack anything, and
 *   non-player mobs take no taint damage.
 * - Any vampire player ({@link GeneralUtil#isVampire}) is immune to taint damage and flux/taint
 *   potion effects (Flux Taint, Flux Flu / Vis Exhaust).
 */
public class ThaumcraftTaintHandler {

	public static final int TAINT_PACIFY_RADIUS = 32;

	private static final Class<?> TAINTED_MOB_CLASS = resolveTaintedMobClass();

	private static Class<?> resolveTaintedMobClass() {
		try {
			return Class.forName("thaumcraft.api.entities.ITaintedMob");
		} catch (Throwable t) {
			return null;
		}
	}

	public static boolean isInTaintedLand(World world, int x, int z) {
		if (world == null) return false;
		BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
		if (biome == null) return false;
		if ("thaumcraft.common.lib.world.biomes.BiomeGenTaint".equals(biome.getClass().getName())) {
			return true;
		}
		return biome.biomeName != null && biome.biomeName.toLowerCase().contains("taint");
	}

	/**
	 * Suppress apparatus flux goo/gas spills in Tainted Land always, or in Vampire Forest
	 * when a max-level Vampire Lord is within {@link VampireForestGrowth#FOREST_CONVERSION_RADIUS}.
	 */
	public static boolean shouldSuppressFluxSpill(World world, int x, int z) {
		if (isInTaintedLand(world, x, z)) return true;
		return VampireForestGrowth.isVampireForestAt(world, x, z)
				&& VampireForestGrowth.hasMaxLevelLordNearBlock(world, x, z);
	}

	private static boolean isTaintedMob(Entity entity) {
		return entity != null && TAINTED_MOB_CLASS != null && TAINTED_MOB_CLASS.isInstance(entity);
	}

	private static boolean isLordNearby(Entity entity) {
		if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) {
			return false;
		}
		return DifficultyCalculator.hasMaxLevelVampireLordNearby(
				entity.worldObj, entity.posX, entity.posZ, TAINT_PACIFY_RADIUS);
	}

	private static void clearMobTargets(EntityLivingBase entity) {
		if (entity.getAITarget() != null) {
			entity.setRevengeTarget(null);
		}
		if (entity instanceof EntityLiving) {
			EntityLiving living = (EntityLiving) entity;
			if (living.getAttackTarget() != null) {
				living.setAttackTarget(null);
			}
		}
		if (entity instanceof EntityCreature) {
			EntityCreature creature = (EntityCreature) entity;
			if (creature.getEntityToAttack() != null) {
				creature.setTarget(null);
			}
		}
	}

	private static boolean isTaintedMobAttack(DamageSource source) {
		if (source == null) return false;
		if (isTaintedMob(source.getEntity()) || isTaintedMob(source.getSourceOfDamage())) {
			return true;
		}
		String type = source.damageType;
		return "swarm".equals(type) || "tentacle".equals(type);
	}

	private static boolean isTaintDamage(DamageSource source) {
		return source != null && "taint".equals(source.damageType);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onSetAttackTarget(LivingSetAttackTargetEvent event) {
		if (event.target == null) return;
		// Thralled Eldritch Guardians never target their Vampire Lord controller.
		if (event.entityLiving instanceof net.minecraft.entity.EntityLiving
				&& event.target instanceof EntityPlayer
				&& event.entityLiving.getClass().getName().contains("EntityEldritchGuardian")
				&& com.mrsand.StatBoostChanges.util.WitcheryUtil.isThralledBy(
						(net.minecraft.entity.EntityLiving) event.entityLiving, (EntityPlayer) event.target)) {
			clearMobTargets(event.entityLiving);
			return;
		}
		if (!isTaintedMob(event.entityLiving)) return;
		if (isLordNearby(event.entityLiving)) {
			clearMobTargets(event.entityLiving);
		}
	}

	@SubscribeEvent
	public void onLivingUpdate(LivingUpdateEvent event) {
		EntityLivingBase entity = event.entityLiving;
		if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) return;
		if (entity instanceof EntityPlayer && GeneralUtil.isVampire((EntityPlayer) entity)) {
			EntityPlayer player = (EntityPlayer) entity;
			if (Config.potionTaintPoisonID > 0 && entity.isPotionActive(Config.potionTaintPoisonID)) {
				entity.removePotionEffect(Config.potionTaintPoisonID);
			}
			if (Config.potionVisExhaustID > 0 && entity.isPotionActive(Config.potionVisExhaustID)) {
				entity.removePotionEffect(Config.potionVisExhaustID);
			}
			VampireForestGrowth.tickPassiveNearLord(player);
			return;
		}
		if (!isTaintedMob(entity)) return;
		if (isLordNearby(entity)) {
			clearMobTargets(entity);
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onLivingAttack(LivingAttackEvent event) {
		EntityLivingBase victim = event.entityLiving;
		if (victim == null || victim.worldObj == null || victim.worldObj.isRemote) return;
		DamageSource source = event.source;
		if (isTaintedMobAttack(source)) {
			Entity attacker = source.getEntity() != null ? source.getEntity() : source.getSourceOfDamage();
			if (isLordNearby(victim) || (attacker != null && isLordNearby(attacker))) {
				event.setCanceled(true);
				if (attacker instanceof EntityLivingBase) {
					clearMobTargets((EntityLivingBase) attacker);
				}
				return;
			}
		}
		if (isTaintDamage(source)) {
			if (victim instanceof EntityPlayer) {
				if (GeneralUtil.isVampire((EntityPlayer) victim)) {
					event.setCanceled(true);
				}
			} else if (isLordNearby(victim)) {
				event.setCanceled(true);
			}
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onLivingHurt(LivingHurtEvent event) {
		EntityLivingBase victim = event.entityLiving;
		if (victim == null || victim.worldObj == null || victim.worldObj.isRemote) return;
		DamageSource source = event.source;
		if (isTaintedMobAttack(source)) {
			Entity attacker = source.getEntity() != null ? source.getEntity() : source.getSourceOfDamage();
			if (isLordNearby(victim) || (attacker != null && isLordNearby(attacker))) {
				event.setCanceled(true);
				return;
			}
		}
		if (isTaintDamage(source)) {
			if (victim instanceof EntityPlayer) {
				if (GeneralUtil.isVampire((EntityPlayer) victim)) {
					event.setCanceled(true);
				}
			} else if (isLordNearby(victim)) {
				event.setCanceled(true);
			}
		}
	}
}
