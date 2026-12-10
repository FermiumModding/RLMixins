package rlmixins.config;

import fermiumbooter.annotations.MixinConfig;
import net.minecraftforge.common.config.Config;
import rlmixins.RLMixins;
import rlmixins.util.ModLoadedUtil;

@MixinConfig(name = RLMixins.MODID)
public class DynamicTreesConfig {
	
	@Config.Comment("Suppresses falling tree missing branch errors in the log (Not needed with DramaticTrees)")
	@Config.Name("Suppress Branch Errors (DynamicTrees)")
	@Config.RequiresMcRestart
	@MixinConfig.MixinToggle(lateMixin = "mixins.rlmixins.late.dynamictrees.brancherrors.json", defaultValue = false)
	@MixinConfig.CompatHandling(
			modid = ModLoadedUtil.DynamicTrees_MODID,
			targetVersionRange = "(,1.12.2-0.9.29]",
			desired = true,
			warnIngame = false,
			reason = "Requires original DynamicTrees, DramaticTrees doesn't print these errors"
	)
	public boolean suppressBranchErrors = false;
	
	@Config.Comment("Fixes Flowering Oak Leaves not working properly on Dynamic Trees (Not needed with DynamicTreesBOP 1.5.2+)")
	@Config.Name("Flowering Oak Fix (DynamicTreesBOP)")
	@Config.RequiresMcRestart
	@MixinConfig.MixinToggle(lateMixin = "mixins.rlmixins.late.dynamictrees.floweringoak.json", defaultValue = false)
	@MixinConfig.CompatHandling(
			modid = ModLoadedUtil.DynamicTreesBOP_MODID,
			targetVersionRange = "(,1.12.2-1.5.2)",
			desired = true,
			warnIngame = false,
			reason = "Requires DynamicTreesBOP before 1.5.2, already fixed in 1.5.2"
	)
	public boolean floweringOakFix = false;
}
