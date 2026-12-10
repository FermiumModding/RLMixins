package rlmixins.config;

import fermiumbooter.annotations.MixinConfig;
import net.minecraftforge.common.config.Config;
import rlmixins.RLMixins;
import rlmixins.util.ModLoadedUtil;

@MixinConfig(name = RLMixins.MODID)
public class FoodExpansionConfig {
	
	@Config.Comment("Fixes FoodExpansion's food bowls deleting whole stacks when eaten, not returning bowls correctly and applying potions on clientside")
	@Config.Name("Eating Fix (FoodExpansion)")
	@Config.RequiresMcRestart
	@MixinConfig.MixinToggle(lateMixin = "mixins.rlmixins.late.foodexpansion.eating.json", defaultValue = false)
	@MixinConfig.CompatHandling(
			modid = ModLoadedUtil.FoodExpansion_MODID,
			desired = true,
			reason = "Requires mod to properly function"
	)
	public boolean eatingFix = false;
}
