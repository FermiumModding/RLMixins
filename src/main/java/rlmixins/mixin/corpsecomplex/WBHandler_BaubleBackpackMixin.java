package rlmixins.mixin.corpsecomplex;

import c4.corpsecomplex.common.modules.compatibility.wearablebackpacks.WBHandler;
import c4.corpsecomplex.common.modules.inventory.helpers.DeathInventoryHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mcft.copy.backpacks.api.IBackpack;
import net.mcft.copy.backpacks.api.IBackpackData;
import net.mcft.copy.backpacks.misc.BackpackCapability;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(WBHandler.class)
public abstract class WBHandler_BaubleBackpackMixin extends DeathInventoryHandler {
	
	@Shadow(remap = false) private IBackpack playerBackpack;
	
	public WBHandler_BaubleBackpackMixin(EntityPlayer player, String modid) {
		super(player, modid);
	}
	
	/**
	 * A backpack in the bauble slot is left to the Baubles handler, only its contents are stored here.
	 * BaublesHandler_BaubleBackpackMixin puts them back into the backpack if the Baubles handler kept it.
	 */
	@WrapMethod(
			method = "storeInventory",
			remap = false
	)
	private void rlmixins_corpseComplexWBHandler_storeInventory(Operation<Void> original) {
		NBTTagCompound baubleBackpack = new NBTTagCompound();
		if(this.playerBackpack instanceof BackpackCapability && ((BackpackCapability)this.playerBackpack).stack.isEmpty() && !this.playerBackpack.getStack().isEmpty()) {
			IBackpackData data = this.playerBackpack.getData();
			if(data != null) baubleBackpack.setTag(BackpackCapability.TAG_DATA, data.serializeNBT());
		}
		else original.call();
		this.deathInventory.addStorage("rlmixins_baublebackpack", baubleBackpack);
	}
}
