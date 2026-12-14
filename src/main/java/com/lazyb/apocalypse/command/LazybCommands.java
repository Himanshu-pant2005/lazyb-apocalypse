package com.lazyb.apocalypse.command;

import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.core.InfectionMath;
import com.lazyb.apocalypse.infection.InfectionManager;
import com.lazyb.apocalypse.night.EternalNight;
import com.lazyb.apocalypse.state.ApocalypseManager;
import com.lazyb.apocalypse.state.WorldState;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.function.Predicate;

public final class LazybCommands {
	private static final double NEAREST_RANGE = 16.0;
	private static final String HELP = """
			LAZYB Apocalypse commands (operators only):
			/lazyb meteor start | status | reset
			/lazyb infection start | stop | status
			/lazyb night on | off | status
			/lazyb infect nearest
			/lazyb cure nearest | all
			/lazyb reload""";

	private LazybCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("lazyb")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.executes(c -> say(c, HELP))
						.then(Commands.literal("help").executes(c -> say(c, HELP)))
						.then(Commands.literal("meteor")
								.then(Commands.literal("start").executes(LazybCommands::meteorStart))
								.then(Commands.literal("status").executes(LazybCommands::meteorStatus))
								.then(Commands.literal("reset").executes(c -> {
									ApocalypseManager.resetMeteor(server(c));
									return say(c, "Meteor and infection state cleared. Infected animals and eternal night "
											+ "are unchanged (use /lazyb cure all and /lazyb night off).");
								})))
						.then(Commands.literal("infection")
								.then(Commands.literal("start").executes(c -> {
									ApocalypseManager.startInfection(server(c));
									return say(c, "Infection is now active.");
								}))
								.then(Commands.literal("stop").executes(c -> {
									ApocalypseManager.stopInfection(server(c));
									return say(c, "Infection stopped: no new infections and infected animals calm down. "
											+ "They stay infected. Resume with /lazyb infection start.");
								}))
								.then(Commands.literal("status").executes(LazybCommands::infectionStatus)))
						.then(Commands.literal("night")
								.then(Commands.literal("on").executes(c -> {
									EternalNight.enable(server(c));
									return say(c, "Eternal night is ON.");
								}))
								.then(Commands.literal("off").executes(c -> {
									EternalNight.disable(server(c));
									return say(c, "Eternal night is OFF. The day-night cycle continues from here.");
								}))
								.then(Commands.literal("status").executes(c -> say(c, "Eternal night is "
										+ (ApocalypseManager.state(server(c)).eternalNight() ? "ON." : "OFF.")))))
						.then(Commands.literal("infect")
								.then(Commands.literal("nearest").executes(LazybCommands::infectNearest)))
						.then(Commands.literal("cure")
								.then(Commands.literal("nearest").executes(LazybCommands::cureNearest))
								.then(Commands.literal("all").executes(c -> say(c, "Cured "
										+ InfectionManager.cureAllLoaded() + " loaded animal(s)."))))
						.then(Commands.literal("reload").executes(c -> {
							if (!ConfigManager.load()) {
								return fail(c, "The config file has an error, so the old settings are kept. See the game log.");
							}
							return say(c, "Config reloaded. If you changed cookingRecipesEnabled, also run /reload.");
						}))));
	}

	private static MinecraftServer server(CommandContext<CommandSourceStack> c) {
		return c.getSource().getServer();
	}

	private static int say(CommandContext<CommandSourceStack> c, String text) {
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return Command.SINGLE_SUCCESS;
	}

	private static int fail(CommandContext<CommandSourceStack> c, String text) {
		c.getSource().sendFailure(Component.literal(text));
		return 0;
	}

	private static String days(long ticks) {
		return String.format(Locale.ROOT, "%.2f", Math.max(0, ticks) / (double) InfectionMath.TICKS_PER_DAY);
	}

	private static int meteorStart(CommandContext<CommandSourceStack> c) {
		if (!ApocalypseManager.startMeteor(server(c))) {
			return fail(c, "The meteor was already recorded. See /lazyb meteor status (or reset, for testing).");
		}
		return say(c, "Meteor recorded. Infection starts in " + ConfigManager.get().infectionDelayDays + " day(s).");
	}

	private static int meteorStatus(CommandContext<CommandSourceStack> c) {
		WorldState state = ApocalypseManager.state(server(c));
		if (!state.meteorHappened()) return say(c, "No meteor recorded yet.");
		String text = "Meteor fell " + days(state.calendar() - state.meteorAt()) + " day(s) ago. ";
		if (state.infectionStarted()) return say(c, text + "The countdown is finished.");
		if (state.stopped()) return say(c, text + "Countdown cancelled by 'infection stop'.");
		long left = InfectionMath.delayTicks(ConfigManager.get().infectionDelayDays) - (state.calendar() - state.meteorAt());
		return say(c, text + "Infection starts in " + days(left) + " day(s).");
	}

	private static int infectionStatus(CommandContext<CommandSourceStack> c) {
		WorldState state = ApocalypseManager.state(server(c));
		String status = state.stopped() ? "STOPPED" : state.infectionActive() ? "ACTIVE" : "not started";
		String text = "Infection: " + status + ". Infected animals loaded: " + InfectionManager.infectedCount() + ".";
		if (state.infectionStarted()) text += " Days since outbreak: " + days(state.calendar() - state.infectionStartedAt()) + ".";
		return say(c, text);
	}

	private static PathfinderMob nearest(CommandContext<CommandSourceStack> c, Predicate<PathfinderMob> filter) {
		ServerLevel level = c.getSource().getLevel();
		Vec3 from = c.getSource().getPosition();
		PathfinderMob best = null;
		for (PathfinderMob mob : level.getEntitiesOfClass(PathfinderMob.class,
				new AABB(from, from).inflate(NEAREST_RANGE), filter)) {
			if (best == null || mob.distanceToSqr(from) < best.distanceToSqr(from)) best = mob;
		}
		return best;
	}

	private static int infectNearest(CommandContext<CommandSourceStack> c) {
		PathfinderMob mob = nearest(c, InfectionManager::isEligible);
		if (mob == null) {
			return fail(c, "No eligible healthy animal within 16 blocks (babies, pets and named animals are skipped).");
		}
		InfectionManager.infect(mob);
		InfectionManager.makeAggressive(mob);
		boolean active = ApocalypseManager.state(server(c)).infectionActive();
		return say(c, "Infected " + InfectionManager.typeId(mob) + "."
				+ (active ? "" : " It stays calm until you run /lazyb infection start."));
	}

	private static int cureNearest(CommandContext<CommandSourceStack> c) {
		PathfinderMob mob = nearest(c, InfectionManager::isInfected);
		if (mob == null) return fail(c, "No infected animal within 16 blocks.");
		InfectionManager.cure(mob);
		return say(c, "Cured " + InfectionManager.typeId(mob) + ".");
	}
}
