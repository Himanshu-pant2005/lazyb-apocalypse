package com.lazyb.apocalypse.compat;

import com.lazyb.apocalypse.LazybApocalypse;
import com.lazyb.apocalypse.config.ConfigManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Player infection belongs to the Contagion mod. We only ask it to infect; without Contagion nothing happens.
 * No compile-time dependency and no Contagion code is copied.
 */
public final class ContagionCompat {
	private static boolean warned;

	private ContagionCompat() {
	}

	public static void tryInfect(Player player) {
		if (!ConfigManager.get().useContagionForPlayerInfection || !Compat.loaded("contagion")
				|| player.isCreative() || player.isSpectator()) {
			return;
		}
		try {
			// Preferred: Contagion's own method, which handles immunity, duration and its chat message.
			Method infect = Class.forName("net.petemc.contagion.infection.InfectionHelper")
					.getMethod("infectPlayer", Player.class);
			infect.invoke(null, player);
		} catch (ReflectiveOperationException | LinkageError e) {
			fallback(player);
		}
	}

	/** Older or changed Contagion versions: apply its registered "infection" effect, respecting "immunity". */
	private static void fallback(Player player) {
		Optional<MobEffect> infection = effect("infection");
		if (infection.isEmpty()) {
			if (!warned) {
				warned = true;
				LazybApocalypse.LOGGER.warn("Contagion is installed but its infection effect was not found; "
						+ "players will not be infected by animals.");
			}
			return;
		}
		boolean immune = effect("immunity")
				.map(e -> player.hasEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(e))).orElse(false);
		var holder = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(infection.get());
		if (!immune && !player.hasEffect(holder)) {
			player.addEffect(new MobEffectInstance(holder,
					ConfigManager.get().contagionInfectionSecondsFallback * 20, 0));
		}
	}

	private static Optional<MobEffect> effect(String name) {
		return BuiltInRegistries.MOB_EFFECT.getOptional(Identifier.fromNamespaceAndPath("contagion", name));
	}
}
