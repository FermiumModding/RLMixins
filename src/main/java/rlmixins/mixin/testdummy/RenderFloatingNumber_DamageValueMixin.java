package rlmixins.mixin.testdummy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "boni.dummy.client.RenderFloatingNumber")
public abstract class RenderFloatingNumber_DamageValueMixin {
    
    @ModifyConstant(
            method = "doRender(Lboni/dummy/EntityFloatingNumber;DDDFF)V",
            constant = @Constant(floatValue = 2.0F),
            remap = false
    )
    private float rlmixins_testDummyRenderFloatingNumber_doRender(float constant) {
        return 1.0F;
    }
}
