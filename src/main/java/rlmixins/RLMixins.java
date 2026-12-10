package rlmixins;

import net.minecraft.world.storage.loot.functions.LootFunctionManager;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.Instance;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rlmixins.handlers.ConfigHandler;
import rlmixins.handlers.ConfigMigrationHandler;
import rlmixins.loot.EnchantSpecific;
import rlmixins.loot.PotionSpecific;
import rlmixins.proxy.CommonProxy;
import rlmixins.util.ConfigMigrator;

@Mod(modid = RLMixins.MODID, version = RLMixins.VERSION, name = RLMixins.NAME, dependencies = "required:fermiumbooter@[1.6.0,);before:fermiummixins")
public class RLMixins {
    
    public static final String MODID = "rlmixins";
    public static final String VERSION = "1.4.8";
    public static final String NAME = "RLMixins";
    public static final Logger LOGGER = LogManager.getLogger();

    @SidedProxy(clientSide = "rlmixins.proxy.ClientProxy", serverSide = "rlmixins.proxy.CommonProxy")
    public static CommonProxy PROXY;
	
	@Instance(MODID)
	public static RLMixins instance;

    public RLMixins() {
        ConfigMigrator.migrateAnnotationConfig(MODID, ConfigMigrationHandler.CFG_VERSION, ConfigMigrationHandler::migrate);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        RLMixins.PROXY.registerSubscribers();
        
        if(ConfigHandler.RLMIXINS_CONFIG.additionalLootFunctions) {
            LootFunctionManager.registerFunction(new EnchantSpecific.Serializer());
            LootFunctionManager.registerFunction(new PotionSpecific.Serializer());
        }
    }
}