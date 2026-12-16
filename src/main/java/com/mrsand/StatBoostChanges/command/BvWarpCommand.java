package com.mrsand.StatBoostChanges.command;

import java.util.Arrays;
import java.util.List;

import com.mrsand.StatBoostChanges.abilities.DaywalkerControl;
import com.mrsand.StatBoostChanges.common.handlers.VampireLordWarpEvents;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.research.PlayerKnowledge;

/**
 * OP debug command for Vampire Lord warp intrigue remaps.
 * Usage: /bvwarptest &lt;status|effect|random|help&gt; ...
 */
public class BvWarpCommand extends CommandBase {

	@Override
	public String getCommandName() {
		return "bvwarptest";
	}

	@Override
	public String getCommandUsage(ICommandSender sender) {
		return "/bvwarptest <status|effect <id>|random|resetdark|help> [player]";
	}

	@Override
	public int getRequiredPermissionLevel() {
		return 2;
	}

	@Override
	public void processCommand(ICommandSender sender, String[] args) {
		if (args == null || args.length == 0) {
			throw new WrongUsageException(getCommandUsage(sender));
		}

		String sub = args[0].toLowerCase();
		if ("help".equals(sub)) {
			sender.addChatMessage(new ChatComponentText(
					"Subcommands: status, effect <id>, random, resetdark, help"));
			sender.addChatMessage(new ChatComponentText(
					"Effects: " + Arrays.toString(VampireLordWarpEvents.effectIds())));
			return;
		}

		EntityPlayerMP target = resolvePlayer(sender, args, needsPlayerArg(sub) ? 2 : 1);
		if (target == null) {
			throw new WrongUsageException("Player required (console must pass a name)");
		}

		if ("status".equals(sub)) {
			printStatus(sender, target);
			return;
		}
		if ("random".equals(sub)) {
			VampireLordWarpEvents.forceRandom(target);
			sender.addChatMessage(new ChatComponentText(
					"Forced random remapped warp on " + target.getCommandSenderName()));
			return;
		}
		if ("resetdark".equals(sub)) {
			VampireLordWarpEvents.resetDarkProgress(target);
			sender.addChatMessage(new ChatComponentText(
					"Reset darkness arc on " + target.getCommandSenderName()
							+ " (stage=0, cycled=false)"));
			return;
		}
		if ("effect".equals(sub)) {
			if (args.length < 2) {
				throw new WrongUsageException("/bvwarptest effect <id> [player]");
			}
			String effectId = args[1];
			if (!VampireLordWarpEvents.forceEffect(target, effectId)) {
				throw new WrongUsageException(
						"Unknown effect '" + effectId + "'. Use /bvwarptest help");
			}
			sender.addChatMessage(new ChatComponentText(
					"Forced effect '" + effectId.toLowerCase() + "' on " + target.getCommandSenderName()));
			return;
		}

		throw new WrongUsageException(getCommandUsage(sender));
	}

	private static boolean needsPlayerArg(String sub) {
		return "effect".equals(sub);
	}

	private static EntityPlayerMP resolvePlayer(ICommandSender sender, String[] args, int playerArgIndex) {
		if (args.length > playerArgIndex) {
			return getPlayer(sender, args[playerArgIndex]);
		}
		if (sender instanceof EntityPlayerMP) {
			return (EntityPlayerMP) sender;
		}
		return null;
	}

	private static void printStatus(ICommandSender sender, EntityPlayer player) {
		PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
		String name = player.getCommandSenderName();
		int perm = knowledge.getWarpPerm(name);
		int sticky = knowledge.getWarpSticky(name);
		int temp = knowledge.getWarpTemp(name);
		int total = knowledge.getWarpTotal(name);
		int gear = VampireLordWarpEvents.getWarpFromGear(player);
		int counter = knowledge.getWarpCounter(name);
		double chance = Math.sqrt(Math.max(0, counter));
		boolean lord = DaywalkerControl.isVampireLord(player);

		sender.addChatMessage(new ChatComponentText("--- bvwarptest status: " + name + " ---"));
		sender.addChatMessage(new ChatComponentText("Vampire Lord: " + lord));
		sender.addChatMessage(new ChatComponentText(
				"Warp perm/sticky/temp/total: " + perm + "/" + sticky + "/" + temp + "/" + total
						+ " (+gear " + gear + ")"));
		sender.addChatMessage(new ChatComponentText(
				"Counter: " + counter + "  chance gate: roll(100) < " + String.format("%.1f", chance)
						+ " (need high counter)"));
		String path;
		if (perm >= 1 || sticky > 0) {
			path = perm >= 1 ? "sticky/perm (follow→spread; perm fog/blood700)" : "sticky (follow→spread)";
		} else if (temp > 0) {
			path = "temp-only";
		} else {
			path = "none";
		}
		sender.addChatMessage(new ChatComponentText(
				"Pool: " + path
						+ "  darkStage: " + VampireLordWarpEvents.getDarkStage(player)
						+ " (0=follow,1=spread)  cycled: "
						+ VampireLordWarpEvents.hasDarkCycled(player)));
		int interval = com.mrsand.StatBoostChanges.StatBoostConfig.vampireLordWarpCheckIntervalTicks;
		boolean force = com.mrsand.StatBoostChanges.StatBoostConfig.vampireLordWarpForceProc;
		sender.addChatMessage(new ChatComponentText(
				"Check interval: " + interval + " ticks"
						+ (interval > 0 ? (" (~" + String.format("%.1f", interval / 20.0F) + "s)") : " (off)")
						+ "  forceProc: " + force));
		if (!lord) {
			sender.addChatMessage(new ChatComponentText(
					"Note: remaps only apply to Vampire Lords; stock TC warp runs otherwise."));
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	public List addTabCompletionOptions(ICommandSender sender, String[] args) {
		if (args.length == 1) {
			return getListOfStringsMatchingLastWord(args,
					new String[] { "status", "effect", "random", "resetdark", "help" });
		}
		if (args.length == 2 && "effect".equalsIgnoreCase(args[0])) {
			return getListOfStringsMatchingLastWord(args, VampireLordWarpEvents.effectIds());
		}
		if ((args.length == 2 && !"effect".equalsIgnoreCase(args[0]))
				|| (args.length == 3 && "effect".equalsIgnoreCase(args[0]))) {
			return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
		}
		return null;
	}
}
