/*
 * ConfigMigrator 1.0.0
 * https://github.com/nischhelm/ForgeConfigMigrator
 * SPDX-License-Identifier: MIT-0
 */
package rlmixins.util;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BinaryOperator;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;
import net.minecraftforge.fml.common.versioning.DefaultArtifactVersion;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Utility methods to migrate old Forge {@link Configuration} files, both for {@code @Config} annotated configs and for
 * manually created {@link Configuration}s.
 * <p>
 * The config version is stored in the file as {@code ~CONFIG_VERSION: <version>}, which is Forge's own version marker.
 * <p>
 * Category paths are dot separated, like {@code "general.sub_category"}. Category names are case-insensitive, property
 * names are case-sensitive, as in Forge.
 */
public final class ConfigMigrator {

	private static final Logger LOGGER = LogManager.getLogger("ConfigMigrator");

	private ConfigMigrator() {
	}

	@FunctionalInterface
	public interface Migration {
		/**
		 * Called after the config file was read, before its values are loaded into anything, if the version in the file
		 * differs from the current version.
		 *
		 * @param config      the freshly loaded config file
		 * @param fileVersion the version found in the file, null if the file has no version (yet)
		 */
		void migrate(Configuration config, @Nullable ArtifactVersion fileVersion);
	}

	// ------------------------------------------------------------------------------------------------
	// Entry points
	// ------------------------------------------------------------------------------------------------

	/**
	 * Migrates the config file of a {@code @Config} annotated config class and makes Forge's ConfigManager keep the
	 * version marker in the file.
	 * <p>
	 * Has to be called before Forge loads the {@code @Config} classes of the mod, so from the constructor or the
	 * static initializer of the {@code @Mod} class.
	 *
	 * @param configName     the name given to {@code @Config}, or the modid if none was given
	 * @param currentVersion the version of the config in the current code
	 * @param migration      the migration, only called if the file has a different version
	 */
	public static void migrateAnnotationConfig(String configName, String currentVersion, Migration migration) {
		File file = getAnnotationConfigFile(configName);
		Map<String, Configuration> configs = getConfigManagerConfigs();
		if (configs.containsKey(file.getAbsolutePath())) {
			throw new IllegalStateException("Can't migrate config '" + configName + "' because it was already loaded by Forge. Migrate it from the constructor or static initializer of the @Mod class.");
		}
		configs.put(file.getAbsolutePath(), loadAndMigrate(file, currentVersion, migration));
	}

	/**
	 * Makes Forge write the given version into the config file of a {@code @Config} annotated config class, without
	 * migrating anything. Can be called before or after Forge loaded the config. Not needed if
	 * {@link #migrateAnnotationConfig(String, String, Migration)} is used.
	 *
	 * @param configName the name given to {@code @Config}, or the modid if none was given
	 */
	public static void setAnnotationConfigVersion(String configName, String version) {
		File file = getAnnotationConfigFile(configName);
		Map<String, Configuration> configs = getConfigManagerConfigs();
		Configuration config = configs.get(file.getAbsolutePath());
		if (config == null) {
			configs.put(file.getAbsolutePath(), new Configuration(file, version));
		} else {
			setVersion(config, version);
			config.save();
		}
	}

	/**
	 * Sets the version that gets written into the file on the next {@link Configuration#save()}.
	 */
	public static void setVersion(Configuration config, String version) {
		try {
			Field field = Configuration.class.getDeclaredField("definedConfigVersion");
			field.setAccessible(true);
			field.set(config, version);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to access Configuration.definedConfigVersion", e);
		}
	}

	/**
	 * Loads a {@link Configuration} with the given version, migrates it if the file has a different version and
	 * returns it. Use the returned {@link Configuration} instead of creating one yourself.
	 * <p>
	 * Doesn't save the file, because {@link Configuration} doesn't read comments from the file, so they only exist
	 * once your code set them while reading the values. A migrated config counts as changed, so the usual
	 * {@code if (config.hasChanged()) config.save();} after reading the values writes it.
	 */
	public static Configuration loadAndMigrate(File file, String currentVersion, Migration migration) {
		Objects.requireNonNull(currentVersion);
		Configuration config = new Configuration(file, currentVersion);
		String fileVersion = config.getLoadedConfigVersion();
		if (!currentVersion.equals(fileVersion)) {
			LOGGER.info("Migrating config file {} from version {} to {}", file.getName(), fileVersion, currentVersion);
			migration.migrate(config, fileVersion == null ? null : new DefaultArtifactVersion(fileVersion));
			markChanged(config);
		}
		return config;
	}

	private static void markChanged(Configuration config) {
		try {
			Field field = Configuration.class.getDeclaredField("changed");
			field.setAccessible(true);
			field.setBoolean(config, true);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to access Configuration.changed", e);
		}
	}

	/**
	 * @return true if the file version is older than the given version or the file has no version
	 */
	public static boolean isOlderThan(@Nullable ArtifactVersion fileVersion, String version) {
		return fileVersion == null || fileVersion.compareTo(new DefaultArtifactVersion(version)) < 0;
	}

	private static File getAnnotationConfigFile(String configName) {
		return new File(Loader.instance().getConfigDir(), configName + ".cfg");
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Configuration> getConfigManagerConfigs() {
		try {
			Field field = ConfigManager.class.getDeclaredField("CONFIGS");
			field.setAccessible(true);
			return (Map<String, Configuration>) field.get(null);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to access ConfigManager.CONFIGS", e);
		}
	}

	// ------------------------------------------------------------------------------------------------
	// Categories
	// ------------------------------------------------------------------------------------------------

	/**
	 * @return the category or null if it doesn't exist. Unlike {@link Configuration#getCategory(String)}, this doesn't
	 * create missing categories.
	 */
	@Nullable
	public static ConfigCategory getCategory(Configuration config, String path) {
		return config.hasCategory(path) ? config.getCategory(path) : null;
	}

	/**
	 * Renames the last part of the category path, e.g. {@code renameCategory(config, "general.old", "new")} moves
	 * {@code general.old} to {@code general.new}.
	 *
	 * @return the category at the new location, or null if the old category doesn't exist or the new one already
	 * exists (logs a warning)
	 */
	@Nullable
	public static ConfigCategory renameCategory(Configuration config, String path, String newName) {
		int split = path.lastIndexOf(Configuration.CATEGORY_SPLITTER);
		return moveCategory(config, path, split == -1 ? newName : path.substring(0, split + 1) + newName);
	}

	/**
	 * Moves a category with all its properties and sub categories to a new path. Missing parent categories of the new
	 * path are created.
	 *
	 * @return the category at the new location, or null if the source category doesn't exist or the destination
	 * category already exists (logs a warning)
	 */
	@Nullable
	public static ConfigCategory moveCategory(Configuration config, String srcPath, String dstPath) {
		ConfigCategory src = getCategory(config, srcPath);
		if (src == null) {
			return null;
		}
		String srcLower = srcPath.toLowerCase(Locale.ENGLISH);
		String dstLower = dstPath.toLowerCase(Locale.ENGLISH);
		if (srcLower.equals(dstLower)) {
			return src;
		}
		if (dstLower.startsWith(srcLower + Configuration.CATEGORY_SPLITTER)) {
			throw new IllegalArgumentException("Can't move category '" + srcPath + "' into itself");
		}
		if (config.hasCategory(dstPath)) {
			LOGGER.warn("Not moving category '{}' because category '{}' already exists", srcPath, dstPath);
			return null;
		}

		ConfigCategory dst = copyCategory(config, src, dstPath);
		config.removeCategory(src);
		return dst;
	}

	private static ConfigCategory copyCategory(Configuration config, ConfigCategory src, String dstPath) {
		ConfigCategory dst = config.getCategory(dstPath);
		dst.setComment(src.getComment());
		dst.putAll(src.getValues());
		for (ConfigCategory child : src.getChildren()) {
			copyCategory(config, child, dstPath + Configuration.CATEGORY_SPLITTER + child.getName());
		}
		return dst;
	}

	/**
	 * Removes a category with all its properties and sub categories.
	 *
	 * @return true if the category existed
	 */
	public static boolean removeCategory(Configuration config, String path) {
		ConfigCategory category = getCategory(config, path);
		if (category == null) {
			return false;
		}
		config.removeCategory(category);
		return true;
	}

	// ------------------------------------------------------------------------------------------------
	// Properties
	// ------------------------------------------------------------------------------------------------

	/**
	 * @return the property or null if it or its category doesn't exist
	 */
	@Nullable
	public static Property getProperty(Configuration config, String category, String name) {
		return config.hasKey(category, name) ? config.getCategory(category).get(name) : null;
	}

	/**
	 * @return the value of a single value property, or the fallback if it doesn't exist
	 */
	public static String getValue(Configuration config, String category, String name, String fallback) {
		Property property = getProperty(config, category, name);
		return property == null ? fallback : property.getString();
	}

	/**
	 * @return the renamed property, or null if it doesn't exist or a property with the new name already exists (logs a
	 * warning)
	 */
	@Nullable
	public static Property renameProperty(Configuration config, String category, String oldName, String newName) {
		return moveProperty(config, category, oldName, category, newName);
	}

	/**
	 * Moves a property into another category, keeping its name. Missing destination categories are created.
	 *
	 * @return the moved property, or null if it doesn't exist or the destination category already contains a property
	 * with that name (logs a warning)
	 */
	@Nullable
	public static Property moveProperty(Configuration config, String srcCategory, String name, String dstCategory) {
		return moveProperty(config, srcCategory, name, dstCategory, name);
	}

	/**
	 * Moves and renames a property. Missing destination categories are created.
	 *
	 * @return the moved property, or null if it doesn't exist or the destination category already contains a property
	 * with the new name (logs a warning)
	 */
	@Nullable
	public static Property moveProperty(Configuration config, String srcCategory, String srcName, String dstCategory, String dstName) {
		Property property = getProperty(config, srcCategory, srcName);
		if (property == null) {
			return null;
		}
		if (srcCategory.equalsIgnoreCase(dstCategory) && srcName.equals(dstName)) {
			return property;
		}
		if (config.hasKey(dstCategory, dstName)) {
			LOGGER.warn("Not moving property '{}.{}' because property '{}.{}' already exists", srcCategory, srcName, dstCategory, dstName);
			return null;
		}

		config.getCategory(srcCategory).remove(srcName);
		property.setName(dstName);
		config.getCategory(dstCategory).put(dstName, property);
		return property;
	}

	/**
	 * Moves several properties into another category, keeping their names. Missing properties are skipped.
	 */
	public static void moveProperties(Configuration config, String srcCategory, String dstCategory, String... names) {
		for (String name : names) {
			moveProperty(config, srcCategory, name, dstCategory, name);
		}
	}

	/**
	 * Turns a single value property into a list property by splitting its value, e.g. {@code "a;b;c"} into the entries
	 * {@code a}, {@code b} and {@code c}. Entries are trimmed, empty entries are skipped. The type stays the same.
	 *
	 * @return the list property, or null if it doesn't exist. Properties that already are lists are returned unchanged
	 */
	@Nullable
	public static Property splitToList(Configuration config, String category, String name, String separator) {
		Property property = getProperty(config, category, name);
		if (property == null || property.isList()) {
			return property;
		}
		List<String> values = new ArrayList<>();
		for (String value : property.getString().split(Pattern.quote(separator))) {
			if (!value.trim().isEmpty()) {
				values.add(value.trim());
			}
		}
		Property list = new Property(name, values.toArray(new String[0]), property.getType());
		list.setComment(property.getComment());
		config.getCategory(category).put(name, list);
		return list;
	}

	/**
	 * @return the removed property or null if it didn't exist
	 */
	@Nullable
	public static Property removeProperty(Configuration config, String category, String name) {
		return config.hasKey(category, name) ? config.getCategory(category).remove(name) : null;
	}

	/**
	 * Replaces several single value properties of the same type with one new property. Starting with
	 * {@code startValue}, the value of each old property is merged into the result, e.g.
	 * {@code mergeProperties(config, "general", "Enabled", true, Boolean::logicalAnd, "Old A", "Old B")} for a toggle
	 * that is off if any old toggle was off.
	 * <p>
	 * The values are read according to the property type: {@link Boolean} for {@code B:}, {@link Integer} for
	 * {@code I:}, {@link Double} for {@code D:} and {@link String} for everything else. The new property gets the same
	 * type and the old properties are removed. Old properties with a different type than the first one, and values
	 * that aren't valid for their type, are skipped with a warning.
	 *
	 * @return the new property, or null if none of the old ones exist or the new one already exists (logs a warning)
	 * @throws IllegalArgumentException if the start value doesn't fit the type of the old properties
	 */
	@Nullable
	@SuppressWarnings("unchecked")
	public static <V> Property mergeProperties(Configuration config, String category, String newName, V startValue, BinaryOperator<V> merger, String... oldNames) {
		List<Property> oldProperties = new ArrayList<>();
		for (String oldName : oldNames) {
			Property old = getProperty(config, category, oldName);
			if (old != null) {
				oldProperties.add(old);
			}
		}
		if (oldProperties.isEmpty()) {
			return null;
		}
		if (config.hasKey(category, newName)) {
			LOGGER.warn("Not merging properties into '{}.{}' because it already exists", category, newName);
			return null;
		}
		Property.Type type = oldProperties.get(0).getType();
		if (!valueClass(type).isInstance(startValue)) {
			throw new IllegalArgumentException("Start value '" + startValue + "' for merging into '" + category + Configuration.CATEGORY_SPLITTER + newName + "' isn't a " + valueClass(type).getSimpleName() + ", which is needed for properties of type " + type);
		}

		V result = startValue;
		for (Property old : oldProperties) {
			if (old.getType() != type) {
				LOGGER.warn("Not merging property '{}.{}' into '{}' because it has type {} instead of {}", category, old.getName(), newName, old.getType(), type);
				continue;
			}
			Object value = readValue(old);
			if (value == null) {
				LOGGER.warn("Skipping value '{}' of property '{}.{}' while merging it into '{}' because it isn't a valid {}", old.getString(), category, old.getName(), newName, type);
			} else {
				result = merger.apply(result, (V) value);
			}
			config.getCategory(category).remove(old.getName());
		}
		Property merged = new Property(newName, String.valueOf(result), type, true);
		config.getCategory(category).put(newName, merged);
		return merged;
	}

	private static Class<?> valueClass(Property.Type type) {
		switch (type) {
			case BOOLEAN:
				return Boolean.class;
			case INTEGER:
				return Integer.class;
			case DOUBLE:
				return Double.class;
			default:
				return String.class;
		}
	}

	/**
	 * @return the value as the class given by {@link #valueClass(Property.Type)}, or null if it isn't valid for the type
	 */
	@Nullable
	private static Object readValue(Property property) {
		switch (property.getType()) {
			case BOOLEAN:
				return property.isBooleanValue() ? property.getBoolean() : null;
			case INTEGER:
				return property.isIntValue() ? property.getInt() : null;
			case DOUBLE:
				return property.isDoubleValue() ? property.getDouble() : null;
			default:
				return property.getString();
		}
	}

	// ------------------------------------------------------------------------------------------------
	// Lists to maps
	// ------------------------------------------------------------------------------------------------

	/**
	 * Turns a list property with entries like {@code key=value} into a category with one property per entry. That's
	 * how {@code @Config} stores {@code Map<String, ?>} fields, so this migrates a String[] field to a Map field.
	 * The list property is removed. Empty entries are skipped, entries without the separator are skipped with a
	 * warning.
	 *
	 * @param mapName the name of the new category inside the category of the list, for {@code @Config} the name of
	 *                the Map field
	 * @return the new category, or null if the list doesn't exist or the category already exists (logs a warning)
	 */
	@Nullable
	public static ConfigCategory listToMap(Configuration config, String category, String listName, String separator, String mapName) {
		Property list = getProperty(config, category, listName);
		String mapPath = category + Configuration.CATEGORY_SPLITTER + mapName;
		if (list == null || !canCreateMap(config, category, listName, mapPath)) {
			return null;
		}

		ConfigCategory map = config.getCategory(mapPath);
		for (String line : list.getStringList()) {
			String[] split = splitEntry(line, separator, category, listName);
			if (split != null) {
				map.put(split[0], new Property(split[0], split[1], list.getType(), true));
			}
		}

		config.getCategory(category).remove(listName);
		return map;
	}

	/**
	 * Turns a list property with entries like {@code key, value, value} into a category with one list property per
	 * key, which is how {@code @Config} stores {@code Map<String, String[]>} fields. Entries with the same key are
	 * merged. The list property is removed. Empty entries are skipped, entries without the key separator are skipped
	 * with a warning.
	 *
	 * @param keySeparator   separates the key from the values, e.g. {@code "="} or {@code ","}
	 * @param valueSeparator separates the values from each other, e.g. {@code ","}
	 * @param mapName        the name of the new category inside the category of the list, for {@code @Config} the name
	 *                       of the Map field
	 * @return the new category, or null if the list doesn't exist or the category already exists (logs a warning)
	 */
	@Nullable
	public static ConfigCategory listToMapOfArrays(Configuration config, String category, String listName, String keySeparator, String valueSeparator, String mapName) {
		Property list = getProperty(config, category, listName);
		String mapPath = category + Configuration.CATEGORY_SPLITTER + mapName;
		if (list == null || !canCreateMap(config, category, listName, mapPath)) {
			return null;
		}

		Map<String, List<String>> values = new LinkedHashMap<>();
		for (String line : list.getStringList()) {
			String[] split = splitEntry(line, keySeparator, category, listName);
			if (split == null) {
				continue;
			}
			List<String> keyValues = values.computeIfAbsent(split[0], k -> new ArrayList<>());
			for (String value : split[1].split(Pattern.quote(valueSeparator))) {
				if (!value.trim().isEmpty()) {
					keyValues.add(value.trim());
				}
			}
		}

		ConfigCategory map = config.getCategory(mapPath);
		values.forEach((key, keyValues) -> map.put(key, new Property(key, keyValues.toArray(new String[0]), list.getType())));
		config.getCategory(category).remove(listName);
		return map;
	}

	private static boolean canCreateMap(Configuration config, String category, String listName, String mapPath) {
		if (config.hasCategory(mapPath)) {
			LOGGER.warn("Not turning list '{}.{}' into a map because category '{}' already exists", category, listName, mapPath);
			return false;
		}
		return true;
	}

	/**
	 * @return key and value, or null for empty or invalid entries
	 */
	@Nullable
	private static String[] splitEntry(String line, String separator, String category, String listName) {
		if (line.trim().isEmpty()) {
			return null;
		}
		int split = line.indexOf(separator);
		if (split == -1) {
			LOGGER.warn("Skipping entry '{}' of list '{}.{}' while turning it into a map because it doesn't contain '{}'", line, category, listName, separator);
			return null;
		}
		return new String[] { line.substring(0, split).trim(), line.substring(split + separator.length()).trim() };
	}

}
