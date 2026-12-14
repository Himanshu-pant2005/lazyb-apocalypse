package com.lazyb.apocalypse.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-world apocalypse state, saved inside the world. All times are in "calendar ticks" (24000 = one day).
 * -1 means "has not happened".
 */
public record WorldState(long calendar, long lastClock, long lastGameTime, long meteorAt, long infectionStartedAt,
		boolean stopped, boolean eternalNight, boolean clockWasPaused) {

	public static final WorldState INITIAL = new WorldState(0, -1, -1, -1, -1, false, false, false);

	public static final Codec<WorldState> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.optionalFieldOf("calendar", 0L).forGetter(WorldState::calendar),
			Codec.LONG.optionalFieldOf("last_clock", -1L).forGetter(WorldState::lastClock),
			Codec.LONG.optionalFieldOf("last_game_time", -1L).forGetter(WorldState::lastGameTime),
			Codec.LONG.optionalFieldOf("meteor_at", -1L).forGetter(WorldState::meteorAt),
			Codec.LONG.optionalFieldOf("infection_started_at", -1L).forGetter(WorldState::infectionStartedAt),
			Codec.BOOL.optionalFieldOf("stopped", false).forGetter(WorldState::stopped),
			Codec.BOOL.optionalFieldOf("eternal_night", false).forGetter(WorldState::eternalNight),
			Codec.BOOL.optionalFieldOf("clock_was_paused", false).forGetter(WorldState::clockWasPaused)
	).apply(i, WorldState::new));

	public boolean meteorHappened() {
		return meteorAt >= 0;
	}

	public boolean infectionStarted() {
		return infectionStartedAt >= 0;
	}

	/** True while animals can be infected and infected animals are hostile. */
	public boolean infectionActive() {
		return infectionStarted() && !stopped;
	}

	public WorldState withTime(long newCalendar, long clock, long gameTime) {
		return new WorldState(newCalendar, clock, gameTime, meteorAt, infectionStartedAt, stopped, eternalNight, clockWasPaused);
	}

	public WorldState withMeteor(long at) {
		return new WorldState(calendar, lastClock, lastGameTime, at, infectionStartedAt, stopped, eternalNight, clockWasPaused);
	}

	public WorldState withInfection(long startedAt, boolean isStopped) {
		return new WorldState(calendar, lastClock, lastGameTime, meteorAt, startedAt, isStopped, eternalNight, clockWasPaused);
	}

	public WorldState withNight(boolean night, boolean wasPaused) {
		return new WorldState(calendar, lastClock, lastGameTime, meteorAt, infectionStartedAt, stopped, night, wasPaused);
	}
}
