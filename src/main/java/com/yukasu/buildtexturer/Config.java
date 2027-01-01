package com.yukasu.buildtexturer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Config {
	public static final int SLOTS = 9;
	public static final int MAX_WEIGHT = 9;
	private static final Logger LOGGER = LoggerFactory.getLogger("BuildTexturer");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("buildtexturer.json");
	private static Config instance;

	/** Which hotbar slots take part. */
	public boolean[] slots = {true, true, true, true, false, false, false, false, false};
	/** How often each slot is picked compared to the others. */
	public int[] weights = {1, 1, 1, 1, 1, 1, 1, 1, 1};
	/** Never place the same block more than twice in a row. */
	public boolean avoidRepeats = true;
	public boolean showHud = true;

	public static Config get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static Config load() {
		if (Files.exists(FILE)) {
			try {
				Config config = GSON.fromJson(Files.readString(FILE), Config.class);
				if (config != null && config.slots != null && config.slots.length == SLOTS
					&& config.weights != null && config.weights.length == SLOTS) {
					for (int i = 0; i < SLOTS; i++) {
						config.weights[i] = Math.clamp(config.weights[i], 1, MAX_WEIGHT);
					}
					return config;
				}
			} catch (IOException | JsonParseException e) {
				LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		return new Config();
	}

	public void save() {
		try {
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
