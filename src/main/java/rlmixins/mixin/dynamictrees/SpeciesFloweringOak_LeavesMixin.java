package rlmixins.mixin.dynamictrees;

import biomesoplenty.api.enums.BOPTrees;
import biomesoplenty.common.block.BlockBOPLeaves;
import com.ferreusveritas.dynamictrees.trees.Species;
import com.ferreusveritas.dynamictrees.trees.TreeFamily;
import dynamictreesbop.trees.species.SpeciesFloweringOak;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpeciesFloweringOak.class)
public abstract class SpeciesFloweringOak_LeavesMixin extends Species {
	
	@Shadow(remap = false)
	protected abstract void setDefaultGrowingParameters();
	
	@Inject(
			method = "<init>(Lcom/ferreusveritas/dynamictrees/trees/TreeFamily;)V",
			at = @At(value = "INVOKE", target = "Ldynamictreesbop/trees/species/SpeciesFloweringOak;addValidLeavesBlocks([Lcom/ferreusveritas/dynamictrees/api/treedata/ILeavesProperties;)V", shift = At.Shift.AFTER),
			remap = false
	)
	private void rlmixins_dynamicTreesBopSpeciesFloweringOak_init(TreeFamily treeFamily, CallbackInfo ci) {
		this.setDefaultGrowingParameters();
		this.setRequiresTileEntity(true);
		treeFamily.addConnectableVanillaLeaves(
				state -> state.getBlock() instanceof BlockBOPLeaves && state.getValue(((BlockBOPLeaves)state.getBlock()).variantProperty) == BOPTrees.FLOWERING
		);
	}
}
