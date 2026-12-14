package com.lazyb.apocalypse.state;

import com.lazyb.apocalypse.LazybApocalypse;
import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.core.InfectionMath;
import com.lazyb.apocalypse.infection.ModAttachments;
import com.lazyb.apocalypse.night.EternalNight;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Owns the world state: meteor countdown, infection start/stop, and the once-a-second world update. */
public final class ApocalypseManager {
	private ApocalypseManager() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				update(server);
			}
		});
	}

	public static WorldState state(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(ModAttachments.WORLD_STATE, WorldState.INITIAL);
	}

	public static void save(MinecraftServer server, WorldState state) {
		server.overworld().setAttached(ModAttachments.WORLD_STATE, state);
	}

	public static void update(MinecraftServer server) {
		WorldState state = state(server);
		// A world where nothing was ever started is left completely untouched.
		if (!state.meteorHappened() && !state.infectionStarted() && !state.eternalNight()) {
			return;
		}
		long gameTime = server.overworld().getGameTime();
		long clock = EternalNight.clockTicks(server);
		long calendar = state.calendar();
		if (state.lastGameTime() >= 0) {
			calendar += InfectionMath.progress(clock - state.lastClock(), gameTime - state.lastGameTime());
		}
		state = state.withTime(calendar, clock, gameTime);
		save(server, state);

		if (state.meteorHappened() && !state.infectionStarted() && !state.stopped()
				&& calendar - state.meteorAt() >= InfectionMath.delayTicks(ConfigManager.get().infectionDelayDays)) {
			startInfection(server);
		}
		EternalNight.enforce(server);
		refreshTime(server);
	}

	/** Remembers the current clock and game time, so a clock change made by us is not counted as time passing. */
	public static void refreshTime(MinecraftServer server) {
		save(server, state(server).withTime(state(server).calendar(),
				EternalNight.clockTicks(server), server.overworld().getGameTime()));
	}

	/** Returns false if the meteor was already recorded; the countdown is never restarted by accident. */
	public static boolean startMeteor(MinecraftServer server) {
		WorldState state = state(server);
		if (state.meteorHappened()) return false;
		// An earlier "infection stop" must not silently cancel a new countdown.
		boolean stopped = state.infectionStarted() && state.stopped();
		save(server, state.withMeteor(state.calendar()).withInfection(state.infectionStartedAt(), stopped));
		refreshTime(server);
		LazybApocalypse.debug("Meteor event recorded");
		return true;
	}

	/** Starts or resumes the infection. Eternal night is applied only the first time. */
	public static void startInfection(MinecraftServer server) {
		WorldState state = state(server);
		boolean first = !state.infectionStarted();
		save(server, state.withInfection(first ? state.calendar() : state.infectionStartedAt(), false));
		refreshTime(server);
		if (!first) return;
		if (ConfigManager.get().eternalNightOnActivation) {
			EternalNight.enable(server);
		}
		if (ConfigManager.get().announceInfection) {
			Component message = Component.translatable("message.lazyb_apocalypse.outbreak")
					.withStyle(ChatFormatting.DARK_RED);
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				player.sendSystemMessage(message);
			}
		}
		LazybApocalypse.LOGGER.info("The infection has started.");
	}

	/** Pauses the infection. Also cancels a countdown that has not finished yet, until "infection start". */
	public static void stopInfection(MinecraftServer server) {
		WorldState state = state(server);
		save(server, state.withInfection(state.infectionStartedAt(), true));
		refreshTime(server);
	}

	/** Testing only: forget the meteor and the infection. Infected animals and eternal night are not changed. */
	public static void resetMeteor(MinecraftServer server) {
		WorldState state = state(server);
		save(server, state.withMeteor(-1).withInfection(-1, false));
	}
}
