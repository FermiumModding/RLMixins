package rlmixins.mixin.foodexpansion;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import lellson.foodexpansion.items.ItemFoodBasic;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import javax.annotation.Nonnull;

@Mixin(ItemFoodBasic.class)
public abstract class ItemFoodBasic_EatingMixin extends ItemFood {
	
	@Shadow(remap = false) private PotionEffect[] effects;
	@Shadow(remap = false) private int probability;
	@Shadow(remap = false) private ItemStack returnItem;
	
	public ItemFoodBasic_EatingMixin(int amount, float saturation, boolean isWolfFood) {
		super(amount, saturation, isWolfFood);
	}
	
	/**
	 * Uses vanilla eating so only one item of the stack is eaten, and gives back one return item (default: bowl)
	 */
	@WrapMethod(
			method = "onItemUseFinish"
	)
	private ItemStack rlmixins_foodExpansionItemFoodBasic_onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity, Operation<ItemStack> original) {
		if(!world.isRemote && this.returnItem != null) {
			if(entity instanceof EntityPlayer) ((EntityPlayer)entity).inventory.addItemStackToInventory(this.returnItem.copy());
			else entity.dropItem(this.returnItem.getItem(), 1);
		}
		return super.onItemUseFinish(stack, world, entity);
	}
	
	@Override
	protected void onFoodEaten(@Nonnull ItemStack stack, World world, @Nonnull EntityPlayer player) {
		if(world.isRemote || this.effects == null) return;
		for(PotionEffect effect : this.effects) {
			if(world.rand.nextInt(this.probability) == 0) player.addPotionEffect(new PotionEffect(effect));
		}
	}
}
