package rlmixins.mixin.dynamictrees;

import com.ferreusveritas.dynamictrees.entities.EntityFallingTree;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.PrintStream;

@Mixin(EntityFallingTree.class)
public abstract class EntityFallingTree_BranchErrorsMixin {
	
	@WrapWithCondition(
			method = "setData",
			at = @At(value = "INVOKE", target = "Ljava/io/PrintStream;println(Ljava/lang/String;)V"),
			remap = false
	)
	private boolean rlmixins_dynamicTreesEntityFallingTree_setData_println(PrintStream instance, String s) {
		return false;
	}
	
	@WrapWithCondition(
			method = "setData",
			at = @At(value = "INVOKE", target = "Ljava/lang/Exception;printStackTrace()V"),
			remap = false
	)
	private boolean rlmixins_dynamicTreesEntityFallingTree_setData_printStackTrace(Exception instance) {
		return false;
	}
}
