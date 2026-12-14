package com.lazyb.apocalypse.config;

import com.lazyb.apocalypse.LazybApocalypse;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Path;

public final class ConfigManager {
	private static LazybConfig config = new LazybConfig();

	private ConfigManager() {
	}

	public static LazybConfig get() {
		return config;
	}

	/** Returns false (and keeps the previous settings) if the file could not be read. */
	public static boolean load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("lazyb_apocalypse.json");
		try {
			config = ConfigIO.read(file);
			return true;
		} catch (IOException e) {
			LazybApocalypse.LOGGER.error("Could not load {}: {}. Keeping previous settings.", file, e.getMessage());
			return false;
		}
	}
}
