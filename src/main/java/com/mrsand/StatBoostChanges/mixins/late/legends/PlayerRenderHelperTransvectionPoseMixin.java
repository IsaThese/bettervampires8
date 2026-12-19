package com.mrsand.StatBoostChanges.mixins.late.legends;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.tihyo.legends.management.PlayerRenderHelper;
import com.tihyo.legends.management.properties.LegendsProperties;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/**
 * Stock transvection pose requires four air blocks below the feet and no
 * vertical collision. Near the floor that fails and the walk cycle plays.
 * While Transvection is on, keep the levitation pose at any height.
 */
@Mixin(value = PlayerRenderHelper.class, remap = false)
public abstract class PlayerRenderHelperTransvectionPoseMixin {

	@Redirect(
			method = "setRotationAngles",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/World;func_147437_c(III)Z"
			)
	)
	private static boolean bvTransvectionPoseIgnoreGroundDistance(World world, int x, int y, int z,
			ModelBiped model, float limbSwing, float limbSwingAmount, float ageInTicks,
			float netHeadYaw, float headPitch, float scale, Entity entity) {
		if (isTransvectionPose(entity)) {
			return true;
		}
		return world.isAirBlock(x, y, z);
	}

	@Redirect(
			method = "setRotationAngles",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/entity/Entity;field_70122_E:Z"
			)
	)
	private static boolean bvTransvectionPoseIgnoreOnGround(Entity entity,
			ModelBiped model, float limbSwing, float limbSwingAmount, float ageInTicks,
			float netHeadYaw, float headPitch, float scale, Entity rendered) {
		if (isTransvectionPose(rendered) || isTransvectionPose(entity)) {
			return false;
		}
		return entity.onGround;
	}

	@Redirect(
			method = "setRotationAngles",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/entity/Entity;field_70124_G:Z"
			)
	)
	private static boolean bvTransvectionPoseIgnoreVerticalCollision(Entity entity,
			ModelBiped model, float limbSwing, float limbSwingAmount, float ageInTicks,
			float netHeadYaw, float headPitch, float scale, Entity rendered) {
		if (isTransvectionPose(rendered) || isTransvectionPose(entity)) {
			return false;
		}
		return entity.isCollidedVertically;
	}

	private static boolean isTransvectionPose(Entity entity) {
		if (!(entity instanceof EntityPlayer)) return false;
		try {
			Object tv = LegendsProperties.TRANSVECTION.get(entity);
			return tv instanceof Boolean && ((Boolean) tv).booleanValue();
		} catch (Throwable ignored) {
			return false;
		}
	}
}
