package com.mrsand.StatBoostChanges.mixins.late.legends;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mrsand.StatBoostChanges.StatBoostConfig;
import com.mrsand.StatBoostChanges.client.CoffinCamera;
import com.tihyo.legends.handlers.LegendsClientEventHandler;
import com.tihyo.legends.management.PlayerHelper;

import cpw.mods.fml.common.ObfuscationReflectionHelper;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Nest camera / fog gates against Legends client hooks (cancel-at-source, not BV ticks).
 * <ul>
 *   <li>{@code fogDensity}: optional coffin black fog via {@link StatBoostConfig#coffinNestFog}</li>
 *   <li>{@code onClientTick}: Legends rewrites {@code thirdPersonDistance} every client tick
 *       to {@code 4 * size}; while nest holds perspective, force nest distance instead</li>
 * </ul>
 */
@Mixin(value = LegendsClientEventHandler.class, remap = false)
public abstract class LegendsClientEventHandlerMixin {

	@Redirect(
			method = "fogDensity",
			at = @At(
					value = "INVOKE",
					target = "Lcom/tihyo/legends/management/PlayerHelper;isInCoffin(Lnet/minecraft/entity/player/EntityPlayer;)Z"
			)
	)
	private boolean bvGateCoffinNestFog(EntityPlayer player) {
		if (!StatBoostConfig.coffinNestFog) {
			return false;
		}
		return PlayerHelper.isInCoffin(player);
	}

	/**
	 * Legends {@code onClientTick} (END) always writes {@code EntityRenderer.thirdPersonDistance}
	 * (suit scale or {@code 4*size}). That undoes nest enter's short distance. When nest holds
	 * perspective, write nest distance (and temp) instead.
	 */
	@Redirect(
			method = "onClientTick",
			at = @At(
					value = "INVOKE",
					target = "Lcpw/mods/fml/common/ObfuscationReflectionHelper;setPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;[Ljava/lang/String;)V"
			)
	)
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private void bvNestThirdPersonDistance(Class clazz, Object instance, Object value, String[] names) {
		if (CoffinCamera.isHoldingNestPerspective()
				&& clazz == EntityRenderer.class
				&& isThirdPersonDistanceField(names)) {
			Float nestDist = Float.valueOf(CoffinCamera.NEST_THIRD_PERSON_DISTANCE);
			ObfuscationReflectionHelper.setPrivateValue(clazz, instance, nestDist, names);
			// Keep temp in sync so orientCamera does not keep lerping from Legends' 4.0
			ObfuscationReflectionHelper.setPrivateValue(clazz, instance, nestDist,
					new String[] { "thirdPersonDistanceTemp", "field_78491_C", "F" });
			return;
		}
		ObfuscationReflectionHelper.setPrivateValue(clazz, instance, value, names);
	}

	private static boolean isThirdPersonDistanceField(String[] names) {
		if (names == null) return false;
		for (int i = 0; i < names.length; i++) {
			String n = names[i];
			if ("thirdPersonDistance".equals(n) || "field_78490_B".equals(n) || "E".equals(n)) {
				return true;
			}
		}
		return false;
	}
}
