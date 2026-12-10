package rlmixins.mixin.vanilla;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.advancements.AdvancementManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AdvancementManager.class)
public abstract class AdvancementManager_LogSpamMixin {
	
	@WrapWithCondition(
			method = {"loadCustomAdvancements", "loadBuiltInAdvancements"},
			at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;)V", remap = false)
	)
	private boolean rlmixins_vanillaAdvancementManager_loadAdvancements_error(Logger instance, String message) {
		return false;
	}
	
	@WrapWithCondition(
			method = {"loadCustomAdvancements", "loadBuiltInAdvancements"},
			at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;Ljava/lang/Throwable;)V", remap = false)
	)
	private boolean rlmixins_vanillaAdvancementManager_loadAdvancements_errorThrowable(Logger instance, String message, Throwable throwable) {
		return false;
	}
}
