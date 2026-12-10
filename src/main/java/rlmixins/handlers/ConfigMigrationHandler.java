package rlmixins.handlers;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;
import rlmixins.RLMixins;
import rlmixins.util.ConfigMigrator;

/**
 * Migrates rlmixins.cfg files from before RLMixins 1.4.0, which split RLMixins into RLMixins and FermiumMixins.
 * <p>
 * The mapping is read from {@value #MAPPING}, structured as mod -> new category -> old category -> old name -> new name.
 * An empty new name keeps the old name. "oldDefaults" holds the defaults of the old entries, as old category -> old name -> default.
 * Booleans missing there default to false.
 * <p>
 * An old value is ported if it was changed from its old default or if the default changed, and only if the new entry is missing or still at its current default.
 * Old subcategories (maps) are merged, keeping existing keys.
 * <p>
 * The entries that went to FermiumMixins are written into fermiummixins.cfg, even if FermiumMixins isn't installed yet, so its first start picks them up.
 */
public class ConfigMigrationHandler {

	public static final String CFG_VERSION = "1.4.0";

	private static final String MAPPING = "/rlmixins/configmigration_1.4.0.json";
	private static final String[] OLD_CATEGORIES = {"Toggle Mixins", "Server Options", "Client Options"};
	private static final String FERMIUMMIXINS = "fermiummixins";
	private static final String FERMIUMMIXINS_CONFIG_HANDLER = "fermiummixins.handlers.ConfigHandler";

	public static void migrate(Configuration config, @Nullable ArtifactVersion fileVersion) {
		if(ConfigMigrator.isOlderThan(fileVersion, "1.4.0")) migratePreSplit(config);
	}

	private static void migratePreSplit(Configuration config) {
		boolean hasOldCategories = false;
		for(String category : OLD_CATEGORIES) hasOldCategories |= config.hasCategory("general." + category);
		if(!hasOldCategories) return;

		JsonObject mapping = readMapping();
		JsonObject oldDefaults = mapping.getAsJsonObject("oldDefaults");
		migrateEntries(config, config, mapping.getAsJsonObject(RLMixins.MODID), oldDefaults, readDefaults(ConfigHandler.class));

		File fmFile = new File(Loader.instance().getConfigDir(), FERMIUMMIXINS + ".cfg");
		boolean fmFileExisted = fmFile.exists();
		Map<String, Map<String, Object>> fmDefaults = Loader.isModLoaded(FERMIUMMIXINS) ? readFermiumMixinsDefaults() : null;
		Configuration fm = new Configuration(fmFile);
		migrateEntries(config, fm, mapping.getAsJsonObject(FERMIUMMIXINS), oldDefaults, fmDefaults);
		migrateAvoidOceans(config, fm, fmDefaults);
		if(fm.hasChanged()) fm.save();
		else if(!fmFileExisted && !fmFile.delete()) RLMixins.LOGGER.warn("Failed to delete empty {}", fmFile);

		for(String category : OLD_CATEGORIES) ConfigMigrator.removeCategory(config, "general." + category);
		RLMixins.LOGGER.warn("Migrated pre-1.4.0 RLMixins config into rlmixins.cfg and fermiummixins.cfg, restart the game once for the mixin toggles to take effect.");
	}

	/**
	 * "Random Respawn Avoid Oceans" became a biome type blacklist
	 */
	private static void migrateAvoidOceans(Configuration src, Configuration fm, @Nullable Map<String, Map<String, Object>> fmDefaults) {
		Property avoidOceans = ConfigMigrator.getProperty(src, "general.Server Options", "Random Respawn Avoid Oceans");
		if(avoidOceans == null) return;
		String category = "general.Vanilla Config";
		String name = "Respawn Protection Biome Type Blacklist";
		Property biomeTypes = new Property(name, avoidOceans.getBoolean() ? new String[]{"OCEAN"} : new String[0], Property.Type.STRING);
		Map<String, Object> categoryDefaults = fmDefaults == null ? null : fmDefaults.get(category.toLowerCase(Locale.ROOT));
		copy(biomeTypes, new String[0], fm, category, name, categoryDefaults == null ? null : categoryDefaults.get(name), categoryDefaults != null);
	}

	private static JsonObject readMapping() {
		try(InputStream stream = ConfigMigrationHandler.class.getResourceAsStream(MAPPING); Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		}
		catch(Exception ex) {
			throw new RuntimeException("Failed to read RLMixins config migration mapping " + MAPPING, ex);
		}
	}

	@Nullable
	private static Map<String, Map<String, Object>> readFermiumMixinsDefaults() {
		try {
			return readDefaults(Class.forName(FERMIUMMIXINS_CONFIG_HANDLER, true, ConfigMigrationHandler.class.getClassLoader()));
		}
		catch(Throwable ex) {
			RLMixins.LOGGER.warn("Failed to read FermiumMixins config defaults, only missing entries will be migrated", ex);
			return null;
		}
	}

	/**
	 * Reads the default values of a @Config class with one object per category, as lowercase category -> name -> default.
	 * Only works before Forge loaded the config into it.
	 */
	@Nullable
	private static Map<String, Map<String, Object>> readDefaults(Class<?> configClass) {
		Map<String, Map<String, Object>> defaults = new HashMap<>();
		try {
			for(Field categoryField : configClass.getFields()) {
				if(!Modifier.isStatic(categoryField.getModifiers())) continue;
				Object category = categoryField.get(null);
				if(category == null || category.getClass().isPrimitive() || category instanceof String) continue;
				Map<String, Object> values = new HashMap<>();
				for(Field field : category.getClass().getFields()) {
					if(Modifier.isStatic(field.getModifiers())) continue;
					values.put(getConfigName(field), field.get(category));
				}
				defaults.put(("general." + getConfigName(categoryField)).toLowerCase(Locale.ROOT), values);
			}
		}
		catch(ReflectiveOperationException ex) {
			RLMixins.LOGGER.warn("Failed to read config defaults of {}, only missing entries will be migrated", configClass.getName(), ex);
			return null;
		}
		return defaults;
	}

	private static String getConfigName(Field field) {
		Config.Name name = field.getAnnotation(Config.Name.class);
		return name != null ? name.value() : field.getName();
	}

	private static void migrateEntries(Configuration src, Configuration dst, JsonObject mapping, JsonObject oldDefaults, @Nullable Map<String, Map<String, Object>> newDefaults) {
		for(Map.Entry<String, JsonElement> newCategory : mapping.entrySet()) {
			String dstCategory = "general." + newCategory.getKey();
			Map<String, Object> categoryDefaults = newDefaults == null ? null : newDefaults.get(dstCategory.toLowerCase(Locale.ROOT));
			for(Map.Entry<String, JsonElement> oldCategory : newCategory.getValue().getAsJsonObject().entrySet()) {
				String srcCategory = "general." + oldCategory.getKey();
				JsonObject categoryOldDefaults = oldDefaults.getAsJsonObject(oldCategory.getKey());
				for(Map.Entry<String, JsonElement> entry : oldCategory.getValue().getAsJsonObject().entrySet()) {
					String srcName = entry.getKey();
					String dstName = entry.getValue().getAsString().isEmpty() ? srcName : entry.getValue().getAsString();
					Object oldDefault = categoryOldDefaults == null ? null : fromJson(categoryOldDefaults.get(srcName));
					Object newDefault = categoryDefaults == null ? null : categoryDefaults.get(dstName);
					copy(src, srcCategory, srcName, oldDefault, dst, dstCategory, dstName, newDefault, categoryDefaults != null);
				}
			}
		}
	}

	private static void copy(Configuration src, String srcCategory, String srcName, @Nullable Object oldDefault,
							 Configuration dst, String dstCategory, String dstName, @Nullable Object newDefault, boolean knowsNewDefault) {
		ConfigCategory subCategory = ConfigMigrator.getCategory(src, srcCategory + Configuration.CATEGORY_SPLITTER + srcName);
		if(subCategory != null) {
			ConfigCategory target = dst.getCategory(dstCategory + Configuration.CATEGORY_SPLITTER + dstName);
			for(Map.Entry<String, Property> entry : subCategory.getValues().entrySet()) {
				if(!target.containsKey(entry.getKey())) target.put(entry.getKey(), entry.getValue());
			}
			return;
		}

		Property property = ConfigMigrator.getProperty(src, srcCategory, srcName);
		if(property != null) copy(property, oldDefault, dst, dstCategory, dstName, newDefault, knowsNewDefault);
	}

	private static void copy(Property property, @Nullable Object oldDefault,
							 Configuration dst, String dstCategory, String dstName, @Nullable Object newDefault, boolean knowsNewDefault) {
		if(oldDefault == null && property.getType() == Property.Type.BOOLEAN) oldDefault = false;
		boolean isOldDefault = isDefault(property, oldDefault);
		if(isOldDefault && knowsNewDefault && isDefault(property, newDefault)) return;

		Property existing = ConfigMigrator.getProperty(dst, dstCategory, dstName);
		if(existing == null) {
			Property copy = property.isList()
					? new Property(dstName, property.getStringList(), property.getType())
					: new Property(dstName, property.getString(), property.getType());
			dst.getCategory(dstCategory).put(dstName, copy);
		}
		else if(!existing.isList() && !property.isList() && existing.getString().equals(property.getString())) {
			return;
		}
		else if(knowsNewDefault && isDefault(existing, newDefault)) {
			if(existing.isList()) existing.setValues(property.isList() ? property.getStringList() : new String[]{property.getString()});
			else existing.setValue(property.getString());
		}
		else if(!isOldDefault) {
			RLMixins.LOGGER.info("Not migrating config '{}' because '{}.{}' was already changed", property.getName(), dstCategory, dstName);
		}
	}

	@Nullable
	private static Object fromJson(@Nullable JsonElement element) {
		if(element == null || element.isJsonNull()) return null;
		if(element.isJsonArray()) {
			JsonArray array = element.getAsJsonArray();
			String[] values = new String[array.size()];
			for(int i = 0; i < values.length; i++) values[i] = array.get(i).getAsString();
			return values;
		}
		JsonPrimitive primitive = element.getAsJsonPrimitive();
		if(primitive.isBoolean()) return primitive.getAsBoolean();
		if(primitive.isNumber()) return primitive.getAsDouble();
		return primitive.getAsString();
	}

	/**
	 * @return false if the default is unknown
	 */
	private static boolean isDefault(Property property, @Nullable Object def) {
		if(def == null) return false;
		if(def instanceof String[]) return Arrays.equals(withoutBlanks(property.getStringList()), withoutBlanks((String[])def));
		if(property.isList()) return false;
		String value = property.getString().trim();
		if(def instanceof Boolean) return Boolean.parseBoolean(value) == (Boolean)def;
		if(def instanceof Enum) return ((Enum<?>)def).name().equals(value);
		if(def instanceof Number) {
			try {
				double expected = ((Number)def).doubleValue();
				return Math.abs(Double.parseDouble(value) - expected) <= 1.0E-6 * Math.max(1.0, Math.abs(expected));
			}
			catch(NumberFormatException ex) {
				return false;
			}
		}
		return def.toString().equals(value);
	}

	private static String[] withoutBlanks(String[] values) {
		return Arrays.stream(values).filter(value -> !value.trim().isEmpty()).toArray(String[]::new);
	}

}
