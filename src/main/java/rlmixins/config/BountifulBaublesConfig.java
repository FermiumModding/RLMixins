package rlmixins.config;

import fermiumbooter.annotations.MixinConfig;
import net.minecraftforge.common.config.Config;
import rlmixins.RLMixins;
import rlmixins.util.ModLoadedUtil;

@MixinConfig(name = RLMixins.MODID)
public class BountifulBaublesConfig {
	
	@Config.Comment("Allows for changing the dungeon weight of the Lucky Horseshoe")
	@Config.Name("Allow Changing Lucky Horseshoe Weight (BountifulBaubles)")
	@Config.RequiresMcRestart
	@MixinConfig.MixinToggle(lateMixin = "mixins.rlmixins.late.bountifulbaubles.horseshoeweight.json", defaultValue = false)
	@MixinConfig.CompatHandling(
			modid = ModLoadedUtil.BountifulBaubles_MODID,
			desired = true,
			reason = "Requires mod to properly function"
	)
	public boolean luckyHorseshoeWeightTweak = false;
	
	@Config.Comment("Weight of the Lucky Horseshoe in dungeon loot tables" + "\n" +
			"Requires \"Allow Changing Lucky Horseshoe Weight (BountifulBaubles)\" enabled")
	@Config.Name("Lucky Horseshoe Dungeon Weight")
	@Config.RangeInt(min = 0)
	@Config.RequiresMcRestart
	public int luckyHorseshoeWeight = 10;
}
