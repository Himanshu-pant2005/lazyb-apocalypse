package com.lazyb.apocalypse.infection;

import com.lazyb.apocalypse.LazybApocalypse;
import com.lazyb.apocalypse.ai.AnimalAi;
import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.config.LazybConfig;
import com.lazyb.apocalypse.core.InfectionMath;
import com.lazyb.apocalypse.state.ApocalypseManager;
import com.lazyb.apocalypse.state.WorldState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Keeps a list of loaded animals (filled by load/unload events, so the world is never scanned),
 * and runs the scheduled spread, stage, particle and sound checks over that list only.
 */
public final class InfectionManager {
	private static final Set<PathfinderMob> TRACKED = new LinkedHashSet<>();

	private InfectionManager() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> track(entity));
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof PathfinderMob mob) TRACKED.remove(mob);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TRACKED.clear());
		ServerTickEvents.END_SERVER_TICK.register(InfectionManager::tick);
	}

	private static void track(Entity entity) {
		if (!(entity instanceof PathfinderMob mob)) return;
		if (!(mob instanceof Animal) && !isListed(mob) && !isInfected(mob)) return;
		TRACKED.add(mob);
		if (isInfected(mob)) AnimalAi.attach(mob);
	}

	public static String typeId(Entity entity) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
	}

	private static boolean isListed(Entity entity) {
		return ConfigManager.get().eligibleAnimals.contains(typeId(entity));
	}

	public static Stage stage(Entity entity) {
		InfectionData data = entity.getAttached(ModAttachments.INFECTION);
		if (data == null) return Stage.HEALTHY;
		return data.aggressive() ? Stage.AGGRESSIVE : Stage.INFECTED;
	}

	public static boolean isInfected(Entity entity) {
		return entity.hasAttached(ModAttachments.INFECTION);
	}

	/** Can this animal catch the infection right now? */
	public static boolean isEligible(PathfinderMob mob) {
		LazybConfig config = ConfigManager.get();
		if (!mob.isAlive() || isInfected(mob) || !isListed(mob)) return false;
		if (!config.infectBabies && mob.isBaby()) return false;
		return !config.protectPetsAndNamedAnimals || !isPet(mob);
	}

	private static boolean isPet(PathfinderMob mob) {
		if (mob.hasCustomName()) return true;
		if (mob instanceof TamableAnimal tamable && tamable.isTame()) return true;
		return mob instanceof AbstractHorse horse && horse.isTamed();
	}

	/** Infects one animal. Returns false if it is already infected, so it can never be infected twice. */
	public static boolean infect(PathfinderMob mob) {
		if (isInfected(mob) || !mob.isAlive()) return false;
		mob.setAttached(ModAttachments.INFECTION, new InfectionData(false, mob.level().getGameTime()));
		TRACKED.add(mob);
		AnimalAi.attach(mob);
		if (ConfigManager.get().glowingInfected) mob.setGlowingTag(true);
		LazybApocalypse.debug("Infected {} at {}", typeId(mob), mob.blockPosition());
		return true;
	}

	public static void makeAggressive(PathfinderMob mob) {
		InfectionData data = mob.getAttached(ModAttachments.INFECTION);
		if (data != null && !data.aggressive()) {
			mob.setAttached(ModAttachments.INFECTION, new InfectionData(true, data.infectedAtGameTime()));
		}
	}

	public static boolean cure(PathfinderMob mob) {
		if (!isInfected(mob)) return false;
		mob.removeAttached(ModAttachments.INFECTION);
		AnimalAi.detach(mob);
		if (ConfigManager.get().glowingInfected) mob.setGlowingTag(false);
		return true;
	}

	public static int cureAllLoaded() {
		int count = 0;
		for (PathfinderMob mob : List.copyOf(TRACKED)) {
			if (cure(mob)) count++;
		}
		return count;
	}

	public static int infectedCount() {
		int count = 0;
		for (PathfinderMob mob : TRACKED) {
			if (mob.isAlive() && isInfected(mob)) count++;
		}
		return count;
	}

	private static void tick(MinecraftServer server) {
		int tick = server.getTickCount();
		if (tick % 20 != 7) return; // once a second, offset from the world update
		WorldState state = ApocalypseManager.state(server);
		LazybConfig config = ConfigManager.get();
		long second = tick / 20;

		advanceStages(config);
		showEffects(config);
		if (!state.infectionActive()) return;
		if (second % config.spreadCheckSeconds == 0) {
			naturalSpread(server, InfectionMath.chance(config.initialInfectionChance, config.dailyChanceIncrease,
					config.maxInfectionChance, state.calendar() - state.infectionStartedAt()));
		}
		if (config.contactSpread && second % config.contactCheckSeconds == 0) {
			contactSpread(server);
		}
	}

	private static int remainingCapacity() {
		LazybConfig config = ConfigManager.get();
		int infected = 0;
		int eligibleOrInfected = 0;
		for (PathfinderMob mob : TRACKED) {
			if (!mob.isAlive()) continue;
			if (isInfected(mob)) {
				infected++;
				eligibleOrInfected++;
			} else if (isEligible(mob)) {
				eligibleOrInfected++;
			}
		}
		return InfectionMath.cap(eligibleOrInfected, config.maxInfectedPercent, config.maxInfectedAnimals) - infected;
	}

	public static void naturalSpread(MinecraftServer server, double chance) {
		int room = Math.min(remainingCapacity(), ConfigManager.get().maxNewInfectionsPerCheck);
		if (room <= 0 || chance <= 0) return;
		List<PathfinderMob> healthy = new ArrayList<>();
		for (PathfinderMob mob : TRACKED) {
			if (isEligible(mob)) healthy.add(mob);
		}
		Collections.shuffle(healthy);
		for (PathfinderMob mob : healthy) {
			if (room <= 0) break;
			if (mob.getRandom().nextDouble() < chance && infect(mob)) room--;
		}
	}

	private static void contactSpread(MinecraftServer server) {
		LazybConfig config = ConfigManager.get();
		int room = Math.min(remainingCapacity(), config.maxNewInfectionsPerCheck);
		for (PathfinderMob carrier : List.copyOf(TRACKED)) {
			if (room <= 0) break;
			if (!carrier.isAlive() || !isInfected(carrier) || !(carrier.level() instanceof ServerLevel level)) continue;
			for (PathfinderMob other : level.getEntitiesOfClass(PathfinderMob.class,
					carrier.getBoundingBox().inflate(config.contactSpreadRadius), InfectionManager::isEligible)) {
				if (room > 0 && other.getRandom().nextDouble() < config.contactSpreadChance && infect(other)) room--;
			}
		}
	}

	private static void advanceStages(LazybConfig config) {
		for (PathfinderMob mob : TRACKED) {
			InfectionData data = mob.getAttached(ModAttachments.INFECTION);
			if (data != null && !data.aggressive()
					&& mob.level().getGameTime() - data.infectedAtGameTime() >= config.incubationSeconds * 20L) {
				makeAggressive(mob);
			}
		}
	}

	private static void showEffects(LazybConfig config) {
		if (!config.particles && !config.sounds) return;
		double rangeSquared = config.particleViewRange * config.particleViewRange;
		for (PathfinderMob mob : TRACKED) {
			if (!mob.isAlive() || !isInfected(mob) || !(mob.level() instanceof ServerLevel level)) continue;
			if (!nearPlayer(level, mob, rangeSquared)) continue;
			boolean aggressive = stage(mob) == Stage.AGGRESSIVE;
			double y = mob.getY() + mob.getBbHeight() * 0.8;
			if (config.particles) {
				level.sendParticles(ParticleTypes.SMOKE, mob.getX(), y, mob.getZ(), 4, 0.3, 0.3, 0.3, 0.01);
				if (aggressive) {
					level.sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(), y + 0.3, mob.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
				}
			}
			if (config.sounds && aggressive && mob.getRandom().nextInt(12) == 0) {
				level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ZOMBIE_AMBIENT,
						SoundSource.HOSTILE, 0.5F, 0.6F);
			}
		}
	}

	private static boolean nearPlayer(ServerLevel level, Mob mob, double rangeSquared) {
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(mob) <= rangeSquared) return true;
		}
		return false;
	}
}
