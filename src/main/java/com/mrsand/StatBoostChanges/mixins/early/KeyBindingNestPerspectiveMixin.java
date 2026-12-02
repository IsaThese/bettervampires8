package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mrsand.StatBoostChanges.client.CoffinCamera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

/**
 * While nested, cancel F5 ({@code keyBindTogglePerspective}) at {@code isPressed}
 * so perspective cannot leave nest third-person (mist-style cancel-at-source).
 */
@Mixin(KeyBinding.class)
public abstract class KeyBindingNestPerspectiveMixin {

	@Inject(method = "func_151468_f", at = @At("HEAD"), cancellable = true)
	private void bvCancelPerspectiveToggleWhileNested(CallbackInfoReturnable<Boolean> cir) {
		if (!CoffinCamera.isHoldingNestPerspective()) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.gameSettings == null) return;
		if ((Object) this != mc.gameSettings.keyBindTogglePerspective) return;
		cir.setReturnValue(Boolean.FALSE);
	}
}
