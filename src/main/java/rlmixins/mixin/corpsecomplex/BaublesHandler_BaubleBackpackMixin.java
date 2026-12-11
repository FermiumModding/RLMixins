package rlmixins.mixin.corpsecomplex;

import c4.corpsecomplex.common.modules.compatibility.baubles.BaublesHandler;
import c4.corpsecomplex.common.modules.inventory.capability.IDeathInventory;
import c4.corpsecomplex.common.modules.inventory.helpers.DeathStackHandler;
import net.mcft.copy.backpacks.api.BackpackHelper;
import net.mcft.copy.backpacks.api.IBackpack;
import net.mcft.copy.backpacks.api.IBackpackData;
import net.mcft.copy.backpacks.api.IBackpackType;
import net.mcft.copy.backpacks.misc.BackpackCapability;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaublesHandler.class)
public abstract class BaublesHandler_BaubleBackpackMixin extends DeathStackHandler {
	
	public BaublesHandler_BaubleBackpackMixin(EntityPlayer player, String modid) {
		super(player, modid);
	}
	
	/**
	 * Gives a kept bauble backpack back the contents stored by WBHandler_BaubleBackpackMixin
	 */
	@Inject(
			method = "retrieveInventory",
			at = @At("TAIL"),
			remap = false
	)
	private void rlmixins_corpseComplexBaublesHandler_retrieveInventory(IDeathInventory oldDeathInventory, CallbackInfo ci) {
		NBTTagCompound baubleBackpack = oldDeathInventory.getStorage("rlmixins_baublebackpack");
		if(baubleBackpack == null || !baubleBackpack.hasKey(BackpackCapability.TAG_DATA)) return;
		
		IBackpack backpack = this.player.getCapability(IBackpack.CAPABILITY, null);
		if(backpack == null || backpack.getData() != null) return;
		ItemStack stack = backpack.getStack();
		IBackpackType type = BackpackHelper.getBackpackType(stack);
		if(type == null) return;
		
		IBackpackData data = type.createBackpackData(stack);
		data.deserializeNBT(baubleBackpack.getTag(BackpackCapability.TAG_DATA));
		backpack.setData(data);
	}
}
