package rlmixins.mixin.bountifulbaubles;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cursedflames.bountifulbaubles.item.ModItems;
import cursedflames.bountifulbaubles.loot.ModLoot;
import net.minecraft.item.Item;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rlmixins.handlers.ConfigHandler;

@Mixin(ModLoot.class)
public abstract class ModLoot_HorseshoeWeightMixin {
	
	@WrapOperation(
			method = "onLootTablesLoaded",
			at = @At(value = "NEW", target = "(Lnet/minecraft/item/Item;II[Lnet/minecraft/world/storage/loot/functions/LootFunction;[Lnet/minecraft/world/storage/loot/conditions/LootCondition;Ljava/lang/String;)Lnet/minecraft/world/storage/loot/LootEntryItem;", ordinal = 5),
			remap = false
	)
	private static LootEntryItem rlmixins_bountifulBaublesModLoot_onLootTablesLoaded(Item item, int weight, int quality, LootFunction[] functions, LootCondition[] conditions, String entryName, Operation<LootEntryItem> original) {
		if(item == ModItems.trinketLuckyHorseshoe) weight = ConfigHandler.BOUNTIFULBAUBLES_CONFIG.luckyHorseshoeWeight;
		return original.call(item, weight, quality, functions, conditions, entryName);
	}
}
