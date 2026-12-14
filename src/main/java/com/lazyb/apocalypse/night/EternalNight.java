package com.lazyb.apocalypse.night;

import com.lazyb.apocalypse.core.InfectionMath;
import com.lazyb.apocalypse.state.ApocalypseManager;
import com.lazyb.apocalypse.state.WorldState;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;

import java.util.Optional;

/**
 * Holds the Overworld clock at midnight. Only the clock is touched: weather, fog, game rules,
 * spawn settings and other mods' configs are left alone.
 */
public final class EternalNight {
	private EternalNight() {
	}

	private static Optional<Holder<WorldClock>> clock(MinecraftServer server) {
		return server.overworld().dimensionType().defaultClock();
	}

	public static long clockTicks(MinecraftServer server) {
		return clock(server).map(c -> server.clockManager().getInstance(c).totalTicks()).orElse(0L);
	}

	public static void enable(MinecraftServer server) {
		Optional<Holder<WorldClock>> clock = clock(server);
		WorldState state = ApocalypseManager.state(server);
		if (clock.isEmpty() || state.eternalNight()) return;
		boolean wasPaused = server.clockManager().getInstance(clock.get()).isPaused();
		ApocalypseManager.save(server, state.withNight(true, wasPaused));
		enforce(server);
		ApocalypseManager.refreshTime(server);
	}

	public static void disable(MinecraftServer server) {
		WorldState state = ApocalypseManager.state(server);
		if (!state.eternalNight()) return;
		ApocalypseManager.save(server, state.withNight(false, false));
		clock(server).ifPresent(c -> server.clockManager().setPaused(c, state.clockWasPaused()));
		ApocalypseManager.refreshTime(server);
	}

	/** Puts the clock back to midnight if sleeping, /time or another mod moved it. */
	public static void enforce(MinecraftServer server) {
		Optional<Holder<WorldClock>> clock = clock(server);
		if (clock.isEmpty() || !ApocalypseManager.state(server).eternalNight()) return;
		ServerClockManager manager = server.clockManager();
		long now = manager.getInstance(clock.get()).totalTicks();
		long midnight = InfectionMath.midnightOf(now);
		if (now != midnight) {
			manager.setTotalTicks(clock.get(), midnight);
		}
		if (!manager.getInstance(clock.get()).isPaused()) {
			manager.setPaused(clock.get(), true);
		}
	}
}
