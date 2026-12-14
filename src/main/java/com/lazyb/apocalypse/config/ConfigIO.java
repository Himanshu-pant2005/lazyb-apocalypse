package com.lazyb.apocalypse.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads and writes the config file. A broken file is reported and never overwritten. */
public final class ConfigIO {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private ConfigIO() {
	}

	public static LazybConfig read(Path file) throws IOException {
		if (!Files.exists(file)) {
			LazybConfig config = new LazybConfig();
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(config), StandardCharsets.UTF_8);
			return config;
		}
		try {
			LazybConfig config = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), LazybConfig.class);
			if (config == null) throw new IOException("the file is empty");
			return config.sanitize();
		} catch (RuntimeException e) {
			throw new IOException("not valid JSON: " + e.getMessage(), e);
		}
	}
}
