package com.mrsand.StatBoostChanges;

import cpw.mods.fml.common.Loader;

public class ModCompat {
	public static final boolean VAMPIRISM = Loader.isModLoaded("vampirism");
    public static final boolean LEGENDS = Loader.isModLoaded("legends");
    public static final boolean MORPH = Loader.isModLoaded("Morph");
    public static final boolean WITCHERY = Loader.isModLoaded("witchery");
	public static final boolean FORBIDDEN_MAGIC = Loader.isModLoaded("ForbiddenMagic");

}
