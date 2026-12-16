package com.mrsand.StatBoostChanges.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.events.CommandThaumcraft;
import thaumcraft.common.lib.research.PlayerKnowledge;

/**
 * Stock {@code /thaumcraft warp} add never calls {@code setWarpCounter}, so natural
 * warp events never roll. Mirror {@code Thaumcraft.addWarpToPlayer}.
 */
@Mixin(value = CommandThaumcraft.class, remap = false)
public abstract class CommandThaumcraftMixin {

	@Inject(method = "addWarp", at = @At("RETURN"), remap = false)
	private void bvSyncWarpCounterAfterAdd(ICommandSender sender, EntityPlayerMP player, int amount,
			String type, CallbackInfo ci) {
		if (player == null) return;
		PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
		if (knowledge == null) return;
		String name = player.getCommandSenderName();
		knowledge.setWarpCounter(name, knowledge.getWarpTotal(name));
	}
}
