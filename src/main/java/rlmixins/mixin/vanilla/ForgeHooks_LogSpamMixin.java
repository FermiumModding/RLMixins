package rlmixins.mixin.vanilla;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraftforge.common.ForgeHooks;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ForgeHooks.class)
public abstract class ForgeHooks_LogSpamMixin {
	
	@WrapWithCondition(
			method = "lambda$loadAdvancements$0",
			at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;Ljava/lang/Throwable;)V"),
			remap = false
	)
	private static boolean rlmixins_forgeForgeHooks_loadAdvancements_errorThrowable(Logger instance, String message, Throwable throwable) {
		return false;
	}
}
