package rlmixins.config;

import fermiumbooter.annotations.MixinConfig;
import net.minecraftforge.common.config.Config;
import rlmixins.RLMixins;
import rlmixins.util.ModLoadedUtil;

@MixinConfig(name = RLMixins.MODID)
public class CorpseComplexConfig {
	
	@Config.Comment("Fixes CorpseComplex deleting Wearable Backpacks or their contents when they are equipped as a bauble.\n" +
			"Backpacks in the bauble slot are then kept according to \"Keep Baubles\" instead of \"Keep Wearable Backpack\"")
	@Config.Name("Bauble Backpack Fix (CorpseComplex/WearableBackpacks)")
	@Config.RequiresMcRestart
	@MixinConfig.MixinToggle(lateMixin = "mixins.rlmixins.late.corpsecomplex.baublebackpack.json", defaultValue = false)
	@MixinConfig.CompatHandling(
			modid = ModLoadedUtil.CorpseComplex_MODID,
			desired = true,
			reason = "Requires mod to properly function"
	)
	@MixinConfig.CompatHandling(
			modid = ModLoadedUtil.WearableBackpacks_MODID,
			desired = true,
			reason = "Requires mod to properly function"
	)
	public boolean baubleBackpackFix = false;
}
