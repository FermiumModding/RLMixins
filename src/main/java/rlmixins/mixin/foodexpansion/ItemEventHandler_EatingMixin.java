package rlmixins.mixin.foodexpansion;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import lellson.foodexpansion.items.ItemEventHandler;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemEventHandler.class)
public abstract class ItemEventHandler_EatingMixin {
	
	/**
	 * Bowls are given back in ItemFoodBasic_EatingMixin instead of swapping the eaten stack here
	 */
	@WrapMethod(
			method = "itemUsed",
			remap = false
	)
	private void rlmixins_foodExpansionItemEventHandler_itemUsed(LivingEntityUseItemEvent.Finish event, Operation<Void> original) {
		//noop
	}
}
