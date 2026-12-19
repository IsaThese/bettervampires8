package com.mrsand.StatBoostChanges;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

@LateMixin
public class LateMixinsLoader implements ILateMixinLoader {

	public String getMixinConfig() {
		return "latemixin.statboo.json";
	}
	public List<String> getMixins(Set<String> loadedMods) {
		List<String> mixins = new ArrayList<String>();

		// --- WITCHERY & LEGENDS BOTH REQUIRED ---
		if (loadedMods.contains("witchery") && loadedMods.contains("legends")) {
			mixins.add("EntityWitchHunterMixin");
			mixins.add("ItemVampireClothesMixin");
			mixins.add("legends.DamageHelperWitcheryClothesMixin");
			mixins.add("legends.LegacyPowerMorphBatMixin");
			mixins.add("legends.LegacyPowerMorphMistMixin");
			mixins.add("legends.LegacyPowerMorphWolfMixin");
			mixins.add("legends.LegacyVampireMixin");
			mixins.add("legends.MorphWolfMixin");
			mixins.add("legends.PlayerHelperBloodSyncMixin");
			mixins.add("legends.PowersHandlerMixin");
			mixins.add("ShapeshiftMixin");
		}

		// --- LEGENDS ONLY REQUIRED ---
		if (loadedMods.contains("legends")) {
			mixins.add("legends.BlockAltarMixin");
			mixins.add("legends.DamageHelperColossalMixin");
			mixins.add("legends.DamageHelperKnockbackMixin");
			mixins.add("legends.EntityHerobrineHostilityMixin");
			mixins.add("legends.EntitySmartCreatureHostilityMixin");
			mixins.add("legends.EntitySmartWaterCreatureHostilityMixin");
			mixins.add("legends.EntityVampireMixin");
			mixins.add("legends.BattlebournBatHordeMixin");
			mixins.add("legends.BattlebournBloodDrainMixin");
			mixins.add("legends.BlockHorrorCoffinMixin");
			mixins.add("legends.HorrorCommonEventHandlerMixin");
			mixins.add("legends.LegendsClientEventHandlerMixin");
			mixins.add("legends.LegendsAbilitiesPacketMixin");
			mixins.add("legends.LegendsHelperGetTargetNameMixin");
			mixins.add("legends.LegacyHelperMixin");
			mixins.add("legends.LegacyPowerFormAbilityMixin");
			mixins.add("legends.LegacyPowerTransvectionMixin");
			mixins.add("legends.ModelDraculaMixin");
			mixins.add("legends.ModelVampireTeethMixin");
			mixins.add("legends.MorphBatMixin");
			mixins.add("legends.MorphHelperMixin");
			mixins.add("legends.RenderPlayerHandMorphProbeMixin");
			mixins.add("legends.PlayerHelperMixin");
			mixins.add("legends.RegisterBlocksMixin");
			mixins.add("legends.RegisterHorrorBlocksMixin");
			mixins.add("legends.StatusAcrobaticsMixin");

		}

		if (loadedMods.contains("witchery")) {
			mixins.add("BlockCoffinMixin");
			mixins.add("CreatureUtilMixin");
			mixins.add("ExtendedPlayerMixin");
			mixins.add("ExtendedVillagerMixin");
			mixins.add("GenericEventsMixin");
			mixins.add("ItemGeneralMixin");
			mixins.add("ItemGlassGobletMixin");
		}

		if (loadedMods.contains("vampirism")) {
			mixins.add("BlockCoffinVampirismMixin");
			mixins.add("VampirePlayerMixin");
		}

		if (loadedMods.contains("Thaumcraft")) {
			mixins.add("thaumcraft.EntityTaintSpiderMixin");
			mixins.add("thaumcraft.EntityTaintSwarmMixin");
			mixins.add("thaumcraft.EntityTaintSporeMixin");
			mixins.add("thaumcraft.EntityThaumicSlimeMixin");
			mixins.add("thaumcraft.BlockFluxGooMixin");
			mixins.add("thaumcraft.BlockFluxGasMixin");
			mixins.add("thaumcraft.BlockTaintFibresMixin");
			mixins.add("thaumcraft.BlockTaintMixin");
			mixins.add("thaumcraft.PotionFluxTaintMixin");
			mixins.add("thaumcraft.TileCrucibleMixin");
			mixins.add("thaumcraft.TileInfusionMatrixMixin");
			mixins.add("thaumcraft.BlockEssentiaReservoirMixin");
			mixins.add("thaumcraft.WarpEventsMixin");
			mixins.add("thaumcraft.EventHandlerEntityMixin");
			mixins.add("thaumcraft.CommandThaumcraftMixin");
			mixins.add("thaumcraft.PotionThaumarhiaMixin");
		}

		if (loadedMods.contains("ForbiddenMagic")) {
			mixins.add("forbiddenmagic.TaintedWandUpdateMixin");
		}

		if (loadedMods.contains("millenaire")) {
			mixins.add("millenaire.RenderMillVillagerTextureMixin");
		}

		if (loadedMods.contains("HardcoreQuesting")) {
			mixins.add("hqm.QuestTaskItemsDetectMixin");
			mixins.add("hqm.QuestTaskItemsMixin");
		}

		return mixins;
	}
}
