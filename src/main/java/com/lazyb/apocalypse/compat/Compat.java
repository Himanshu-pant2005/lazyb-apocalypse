package com.lazyb.apocalypse.compat;

import com.lazyb.apocalypse.LazybApocalypse;
import net.fabricmc.loader.api.FabricLoader;

import java.util.List;

public final class Compat {
	private Compat() {
	}

	public static boolean loaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	public static void logDetectedMods() {
		for (String id : List.of("aioa", "contagion", "nyctophobia", "ohmymeteors")) {
			LazybApocalypse.LOGGER.info("Optional mod '{}': {}", id, loaded(id) ? "detected" : "not detected");
		}
	}
}
