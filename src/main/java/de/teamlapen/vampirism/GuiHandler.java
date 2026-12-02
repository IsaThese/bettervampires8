package de.teamlapen.vampirism;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import cpw.mods.fml.common.network.IGuiHandler;
import de.teamlapen.vampirism.client.gui.GUIBloodAltar4;
import de.teamlapen.vampirism.client.gui.GUIConvertBack;
import de.teamlapen.vampirism.client.gui.GUIMinionControl;
import de.teamlapen.vampirism.client.gui.GUISelectSkill;
import de.teamlapen.vampirism.tileEntity.TileEntityBloodAltar4;

/**
 * Gui handler used to open GUI's
 */
public class GuiHandler implements IGuiHandler {
	public final static int ID_ALTAR_4 = 0;
	public final static int ID_CONVERT_BACK = 1;
	public final static int ID_SKILL = 2;
	public final static int ID_MINION_CONTROL = 3;

	@Override
	public Object getClientGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
		if (ID == ID_ALTAR_4) {
			TileEntityBloodAltar4 tile = (TileEntityBloodAltar4) world.getTileEntity(x, y, z);
			return new GUIBloodAltar4(player.inventory, tile);
		}
		if (ID == ID_CONVERT_BACK) {
			return new GUIConvertBack();
		}
		if (ID == ID_SKILL) {
			return bvOpenSkillGui();
		}
		if (ID == ID_MINION_CONTROL) {
			return new GUIMinionControl();
		}
		return null;
	}

	/** Debug-instrumented skill GUI open — keep until post-fix verification. */
	private static Object bvOpenSkillGui() {
		// #region agent log
		ClassLoader cl = GuiHandler.class.getClassLoader();
		boolean alreadyLoaded = false;
		try {
			java.lang.reflect.Method find = ClassLoader.class.getDeclaredMethod("findLoadedClass", String.class);
			find.setAccessible(true);
			alreadyLoaded = find.invoke(cl, "de.teamlapen.vampirism.client.gui.GUISelectSkill") != null;
		} catch (Throwable ignored) {
		}
		String jarHint = "unknown";
		try {
			java.net.URL url = cl.getResource("de/teamlapen/vampirism/client/gui/GUISelectSkill.class");
			jarHint = url == null ? "null-url" : String.valueOf(url);
		} catch (Throwable t) {
			jarHint = "url-ex:" + t.getClass().getSimpleName();
		}
		boolean pieBytes = false;
		try {
			pieBytes = cl.getResource("de/teamlapen/vampirism/client/gui/GUIPieMenu.class") != null;
		} catch (Throwable ignored) {
		}
		com.mrsand.StatBoostChanges.util.AgentDebugLog.log("A", "GuiHandler.bvOpenSkillGui:pre",
				"opening skill GUI",
				"{\"alreadyLoaded\":" + alreadyLoaded + ",\"pieMenuResource\":" + pieBytes + ",\"loader\":\""
						+ cl.getClass().getName() + "\",\"classUrl\":\""
						+ jarHint.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}");
		try {
			Object gui = new GUISelectSkill();
			com.mrsand.StatBoostChanges.util.AgentDebugLog.log("B", "GuiHandler.bvOpenSkillGui:ok",
					"GUISelectSkill constructed",
					"{\"guiClass\":\"" + gui.getClass().getName() + "\"}");
			return gui;
		} catch (NoClassDefFoundError t) {
			com.mrsand.StatBoostChanges.util.AgentDebugLog.logThrowable("C", "GuiHandler.bvOpenSkillGui:ncdfe",
					"GUISelectSkill NoClassDefFoundError", t);
			return null;
		} catch (Throwable t) {
			com.mrsand.StatBoostChanges.util.AgentDebugLog.logThrowable("D", "GuiHandler.bvOpenSkillGui:new",
					"GUISelectSkill construct failed", t);
			return null;
		}
		// #endregion
	}

	@Override
	public Object getServerGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
		if (ID == ID_ALTAR_4) {
			TileEntityBloodAltar4 tile = (TileEntityBloodAltar4) world.getTileEntity(x, y, z);
			return tile.getNewInventoryContainer(player.inventory);
		}
		return null;
	}

}
