package de.xandarhd.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import de.xandarhd.Blockrestrictor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class BlockRestrictorConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("blockrestrictor.json");

	private static ConfigData data = ConfigData.createDefault();
	private static final Set<String> RESOLVED_ALLOWED_BLOCKS = new LinkedHashSet<>();

	private BlockRestrictorConfig() {
	}

	public static synchronized void load() {
		if (Files.notExists(CONFIG_PATH)) {
			data = ConfigData.createDefault();
			rebuildCache();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
			ConfigData loaded = GSON.fromJson(reader, ConfigData.class);
			if (loaded == null) {
				loaded = ConfigData.createDefault();
			}
			data = loaded;
			ensureDefaults();
			data.syncHudToLegacyFields();
			rebuildCache();
		} catch (IOException | JsonSyntaxException exception) {
			Blockrestrictor.LOGGER.error("Could not load config, using defaults", exception);
			data = ConfigData.createDefault();
			rebuildCache();
			save();
		}
	}

	public static synchronized void save() {
		ensureDefaults();
		data.syncLegacyToHud();
		data.syncHudToLegacyFields();
		rebuildCache();

		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(data, writer);
			}
		} catch (IOException exception) {
			Blockrestrictor.LOGGER.error("Could not save config", exception);
		}
	}

	private static void ensureDefaults() {
		if (data == null) {
			data = ConfigData.createDefault();
		}

		if (data.profiles == null) {
			data.profiles = new ArrayList<>();
		}

		for (BlockListProfile profile : data.profiles) {
			if (profile.name == null || profile.name.isBlank()) {
				profile.name = nextProfileName();
			}
			if (profile.entries == null) {
				profile.entries = new ArrayList<>();
			}
		}

		if (data.hud == null) {
			data.hud = HudSettings.createDefault();
		}

		data.hud.normalizeLegacy();

		if (data.overlayTextScale <= 0.0f) {
			data.overlayTextScale = 1.0f;
		}
		if (data.overlayW <= 0.0) {
			data.overlayW = 0.28;
		}
		if (data.overlayH <= 0.0) {
			data.overlayH = 0.22;
		}
	}

	private static void rebuildCache() {
		RESOLVED_ALLOWED_BLOCKS.clear();
		if (data == null || data.profiles == null) {
			return;
		}

		for (BlockListProfile profile : data.profiles) {
			if (!profile.active || profile.entries == null) {
				continue;
			}
			for (String rawEntry : profile.entries) {
				resolveEntry(rawEntry, RESOLVED_ALLOWED_BLOCKS);
			}
		}
	}

	private static void resolveEntry(String rawEntry, Set<String> target) {
		if (rawEntry == null) {
			return;
		}

		String entry = rawEntry.trim().toLowerCase(Locale.ROOT);
		if (entry.isEmpty()) {
			return;
		}

		if (entry.startsWith("_")) {
			for (Block block : BuiltInRegistries.BLOCK) {
				Identifier id = BuiltInRegistries.BLOCK.getKey(block);
				if (id != null && id.getPath().toLowerCase(Locale.ROOT).endsWith(entry)) {
					target.add(id.toString());
				}
			}
			return;
		}

		Identifier parsed = entry.contains(":")
				? Identifier.tryParse(entry)
				: Identifier.withDefaultNamespace(entry);

		if (parsed != null) {
			target.add(parsed.toString());
		}
	}

	public static synchronized ConfigData copyData() {
		ensureDefaults();
		data.syncHudToLegacyFields();
		return data.copy();
	}

	public static synchronized void replaceData(ConfigData newData) {
		data = newData == null ? ConfigData.createDefault() : newData;
		ensureDefaults();
		save();
	}

	public static synchronized boolean hasActiveRestrictions() {
		return !RESOLVED_ALLOWED_BLOCKS.isEmpty();
	}

	public static synchronized boolean isBlacklistMode() {
		return data != null && data.blacklistMode;
	}

	public static synchronized String getModeSummary() {
		return isBlacklistMode() ? "Verbotsliste" : "Erlaubnisliste";
	}

	public static synchronized boolean isBlockAllowed(Block block) {
		if (!hasActiveRestrictions()) {
			return true;
		}

		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		if (id == null) {
			return !isBlacklistMode();
		}

		boolean listed = RESOLVED_ALLOWED_BLOCKS.contains(id.toString());
		return isBlacklistMode() ? !listed : listed;
	}

	public static synchronized String getActiveSummary() {
		if (data == null || data.profiles == null || data.profiles.isEmpty()) {
			return "Keine Listen";
		}

		List<String> activeNames = new ArrayList<>();
		for (BlockListProfile profile : data.profiles) {
			if (profile.active) {
				activeNames.add(profile.name);
			}
		}

		return activeNames.isEmpty() ? "Keine aktiv" : String.join(", ", activeNames);
	}

	public static synchronized String nextProfileName() {
		int index = 1;
		while (true) {
			String name = "Liste " + index;
			boolean exists = false;
			for (BlockListProfile profile : data.profiles) {
				if (name.equalsIgnoreCase(profile.name)) {
					exists = true;
					break;
				}
			}
			if (!exists) {
				return name;
			}
			index++;
		}
	}

	public static final class ConfigData {
		public int schemaVersion = 3;
		public boolean blacklistMode = false;
		public List<BlockListProfile> profiles = new ArrayList<>();

		public boolean overlayEnabled = true;
		public boolean overlayShowWhenInactive = false;
		public boolean overlayShowTitle = true;
		public boolean overlayShowStatus = true;
		public boolean overlayShowMode = true;
		public boolean overlayShowActiveLists = true;
		public int overlayTextColor = 0xFFFFFF;
		public float overlayTextScale = 1.0f;
		public int overlayBackgroundColor = 0x000000;
		public int overlayBackgroundAlpha = 128;
		public double overlayX = 0.70;
		public double overlayY = 0.18;
		public double overlayW = 0.28;
		public double overlayH = 0.22;

		public HudSettings hud = HudSettings.createDefault();

		public static ConfigData createDefault() {
			ConfigData config = new ConfigData();

			BlockListProfile profile = new BlockListProfile();
			profile.name = "Standard";
			profile.active = false;
			profile.entries.add("_wool");
			config.profiles.add(profile);

			config.hud = HudSettings.createDefault();
			config.syncHudToLegacyFields();

			return config;
		}

		public void syncLegacyToHud() {
			if (this.hud == null) {
				this.hud = HudSettings.createDefault();
			}

			this.hud.enabled = this.overlayEnabled;
			this.hud.showWhenInactive = this.overlayShowWhenInactive;
			this.hud.showTitle = this.overlayShowTitle;
			this.hud.showStatus = this.overlayShowStatus;
			this.hud.showMode = this.overlayShowMode;
			this.hud.showActiveLists = this.overlayShowActiveLists;
			this.hud.textColor = this.overlayTextColor;
			this.hud.textScale = this.overlayTextScale;
			this.hud.backgroundColor = this.overlayBackgroundColor;
			this.hud.backgroundAlpha = this.overlayBackgroundAlpha;
			this.hud.x = this.overlayX;
			this.hud.y = this.overlayY;
			this.hud.width = this.overlayW;
			this.hud.height = this.overlayH;

			this.hud.normalizeLegacy();
		}

		public void syncHudToLegacyFields() {
			if (this.hud == null) {
				this.hud = HudSettings.createDefault();
			}

			this.hud.normalizeLegacy();

			this.overlayEnabled = this.hud.enabled;
			this.overlayShowWhenInactive = this.hud.showWhenInactive;
			this.overlayShowTitle = this.hud.showTitle;
			this.overlayShowStatus = this.hud.showStatus;
			this.overlayShowMode = this.hud.showMode;
			this.overlayShowActiveLists = this.hud.showActiveLists;
			this.overlayTextColor = this.hud.textColor;
			this.overlayTextScale = this.hud.textScale;
			this.overlayBackgroundColor = this.hud.backgroundColor;
			this.overlayBackgroundAlpha = this.hud.backgroundAlpha;
			this.overlayX = this.hud.x;
			this.overlayY = this.hud.y;
			this.overlayW = this.hud.width;
			this.overlayH = this.hud.height;
		}

		public ConfigData copy() {
			ConfigData copy = new ConfigData();
			copy.schemaVersion = this.schemaVersion;
			copy.blacklistMode = this.blacklistMode;

			copy.overlayEnabled = this.overlayEnabled;
			copy.overlayShowWhenInactive = this.overlayShowWhenInactive;
			copy.overlayShowTitle = this.overlayShowTitle;
			copy.overlayShowStatus = this.overlayShowStatus;
			copy.overlayShowMode = this.overlayShowMode;
			copy.overlayShowActiveLists = this.overlayShowActiveLists;
			copy.overlayTextColor = this.overlayTextColor;
			copy.overlayTextScale = this.overlayTextScale;
			copy.overlayBackgroundColor = this.overlayBackgroundColor;
			copy.overlayBackgroundAlpha = this.overlayBackgroundAlpha;
			copy.overlayX = this.overlayX;
			copy.overlayY = this.overlayY;
			copy.overlayW = this.overlayW;
			copy.overlayH = this.overlayH;

			copy.hud = this.hud == null ? HudSettings.createDefault() : this.hud.copy();

			for (BlockListProfile profile : this.profiles) {
				copy.profiles.add(profile.copy());
			}

			return copy;
		}
	}

	public static final class HudSettings {
		public boolean enabled = true;
		public boolean showWhenInactive = false;
		public boolean showTitle = true;
		public boolean showStatus = true;
		public boolean showMode = true;
		public boolean showActiveLists = true;

		public int textColor = 0xFFFFFF;
		public float textScale = 1.0f;

		public int backgroundColor = 0x000000;
		public int backgroundAlpha = 128;

		public double x = 0.70;
		public double y = 0.18;
		public double width = 0.28;
		public double height = 0.22;

		public static HudSettings createDefault() {
			return new HudSettings();
		}

		public void normalizeLegacy() {
			if (this.textScale <= 0.0f) {
				this.textScale = 1.0f;
			}
			if (this.width <= 0.0) {
				this.width = 0.28;
			}
			if (this.height <= 0.0) {
				this.height = 0.22;
			}
			if (this.x < 0.0) {
				this.x = 0.0;
			}
			if (this.y < 0.0) {
				this.y = 0.0;
			}
		}

		public HudSettings copy() {
			HudSettings copy = new HudSettings();
			copy.enabled = this.enabled;
			copy.showWhenInactive = this.showWhenInactive;
			copy.showTitle = this.showTitle;
			copy.showStatus = this.showStatus;
			copy.showMode = this.showMode;
			copy.showActiveLists = this.showActiveLists;
			copy.textColor = this.textColor;
			copy.textScale = this.textScale;
			copy.backgroundColor = this.backgroundColor;
			copy.backgroundAlpha = this.backgroundAlpha;
			copy.x = this.x;
			copy.y = this.y;
			copy.width = this.width;
			copy.height = this.height;
			return copy;
		}
	}

	public static final class BlockListProfile {
		public String name = "Liste";
		public boolean active = false;
		public List<String> entries = new ArrayList<>();

		public BlockListProfile copy() {
			BlockListProfile copy = new BlockListProfile();
			copy.name = this.name;
			copy.active = this.active;
			copy.entries = new ArrayList<>(this.entries);
			return copy;
		}
	}
}