package com.lazyb.apocalypse.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All gameplay settings. Saved as config/lazyb_apocalypse.json. No Minecraft imports, so it is unit-testable. */
public class LazybConfig {
	// Apocalypse timing
	public double infectionDelayDays = 3.0;
	public boolean announceInfection = true;
	public boolean eternalNightOnActivation = true;

	// Natural spread
	public int spreadCheckSeconds = 30;
	public double initialInfectionChance = 0.01;
	public double dailyChanceIncrease = 0.005;
	public double maxInfectionChance = 0.10;
	public int maxNewInfectionsPerCheck = 2;
	public double maxInfectedPercent = 30.0;
	public int maxInfectedAnimals = 40;
	public int incubationSeconds = 90;
	public List<String> eligibleAnimals = new ArrayList<>(List.of(
			"minecraft:cow", "minecraft:mooshroom", "minecraft:pig", "minecraft:sheep", "minecraft:chicken",
			"minecraft:horse", "minecraft:donkey", "minecraft:mule", "minecraft:goat", "minecraft:llama"));
	public boolean infectBabies = false;
	public boolean protectPetsAndNamedAnimals = true;

	// Contact spread between animals
	public boolean contactSpread = true;
	public int contactCheckSeconds = 10;
	public double contactSpreadRadius = 4.0;
	public double contactSpreadChance = 0.05;

	// Aggression
	public boolean animalAggression = true;
	public List<String> passiveWhenInfected = new ArrayList<>();
	public double detectionRange = 16.0;
	public double giveUpRange = 28.0;
	public double chaseSpeed = 1.35;
	public double attackDamage = 3.0;
	public Map<String, Double> attackDamageByAnimal = new LinkedHashMap<>(Map.of(
			"minecraft:chicken", 1.0, "minecraft:cow", 4.0, "minecraft:horse", 4.0, "minecraft:goat", 4.0));
	public int attackCooldownTicks = 20;

	// Player infection, only through the Contagion mod
	public boolean useContagionForPlayerInfection = true;
	public double attackInfectionChance = 0.15;
	public int contagionInfectionSecondsFallback = 600;

	// Eating contaminated raw meat
	public List<FoodEffect> contaminatedMeatEffects = new ArrayList<>(List.of(
			new FoodEffect("minecraft:hunger", 30, 0, 0.9),
			new FoodEffect("minecraft:nausea", 12, 0, 0.7),
			new FoodEffect("minecraft:poison", 6, 0, 0.5)));
	public double contaminatedMeatContagionChance = 0.25;

	public boolean cookingRecipesEnabled = true;

	// Effects
	public boolean particles = true;
	public double particleViewRange = 48.0;
	public boolean glowingInfected = false;
	public boolean sounds = true;
	public boolean debugLogging = false;

	public static class FoodEffect {
		public String effect;
		public int seconds;
		public int amplifier;
		public double chance;

		public FoodEffect() {
		}

		public FoodEffect(String effect, int seconds, int amplifier, double chance) {
			this.effect = effect;
			this.seconds = seconds;
			this.amplifier = amplifier;
			this.chance = chance;
		}
	}

	/** Forces every value into a safe range, so a typo in the file cannot crash the game. */
	public LazybConfig sanitize() {
		LazybConfig defaults = new LazybConfig();
		infectionDelayDays = clamp(infectionDelayDays, 0, 1000);
		spreadCheckSeconds = (int) clamp(spreadCheckSeconds, 1, 3600);
		initialInfectionChance = clamp(initialInfectionChance, 0, 1);
		dailyChanceIncrease = clamp(dailyChanceIncrease, 0, 1);
		maxInfectionChance = clamp(maxInfectionChance, 0, 1);
		maxNewInfectionsPerCheck = (int) clamp(maxNewInfectionsPerCheck, 0, 100);
		maxInfectedPercent = clamp(maxInfectedPercent, 0, 100);
		maxInfectedAnimals = (int) clamp(maxInfectedAnimals, 0, 1000);
		incubationSeconds = (int) clamp(incubationSeconds, 0, 86400);
		contactCheckSeconds = (int) clamp(contactCheckSeconds, 1, 3600);
		contactSpreadRadius = clamp(contactSpreadRadius, 0, 16);
		contactSpreadChance = clamp(contactSpreadChance, 0, 1);
		detectionRange = clamp(detectionRange, 1, 64);
		giveUpRange = clamp(giveUpRange, detectionRange, 96);
		chaseSpeed = clamp(chaseSpeed, 0.1, 3);
		attackDamage = clamp(attackDamage, 0, 100);
		attackCooldownTicks = (int) clamp(attackCooldownTicks, 5, 200);
		attackInfectionChance = clamp(attackInfectionChance, 0, 1);
		contagionInfectionSecondsFallback = (int) clamp(contagionInfectionSecondsFallback, 1, 86400);
		contaminatedMeatContagionChance = clamp(contaminatedMeatContagionChance, 0, 1);
		particleViewRange = clamp(particleViewRange, 8, 128);
		if (eligibleAnimals == null) eligibleAnimals = defaults.eligibleAnimals;
		if (passiveWhenInfected == null) passiveWhenInfected = new ArrayList<>();
		if (attackDamageByAnimal == null) attackDamageByAnimal = defaults.attackDamageByAnimal;
		if (contaminatedMeatEffects == null) contaminatedMeatEffects = defaults.contaminatedMeatEffects;
		contaminatedMeatEffects.removeIf(e -> e == null || e.effect == null);
		return this;
	}

	public double damageFor(String animalId) {
		Double value = attackDamageByAnimal.get(animalId);
		return value == null ? attackDamage : clamp(value, 0, 100);
	}

	private static double clamp(double value, double min, double max) {
		if (Double.isNaN(value)) return min;
		return Math.max(min, Math.min(max, value));
	}
}
