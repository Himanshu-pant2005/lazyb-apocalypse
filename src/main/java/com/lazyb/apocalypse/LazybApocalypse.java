package com.lazyb.apocalypse;

import com.lazyb.apocalypse.command.LazybCommands;
import com.lazyb.apocalypse.compat.Compat;
import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.infection.InfectionManager;
import com.lazyb.apocalypse.infection.ModAttachments;
import com.lazyb.apocalypse.item.ContaminatedDrops;
import com.lazyb.apocalypse.item.ModItems;
import com.lazyb.apocalypse.recipe.CookingEnabledCondition;
import com.lazyb.apocalypse.state.ApocalypseManager;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LazybApocalypse implements ModInitializer {
	public static final String MOD_ID = "lazyb_apocalypse";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ConfigManager.load();
		ModAttachments.init();
		CookingEnabledCondition.register();
		ModItems.register();
		ContaminatedDrops.register();
		InfectionManager.register();
		ApocalypseManager.register();
		LazybCommands.register();
		Compat.logDetectedMods();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static void debug(String message, Object... args) {
		if (ConfigManager.get().debugLogging) {
			LOGGER.info("[debug] " + message, args);
		}
	}
}
