package com.lazyb.apocalypse.recipe;

import com.lazyb.apocalypse.LazybApocalypse;
import com.lazyb.apocalypse.config.ConfigManager;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.RegistryOps;

/** Lets the config switch our cooking recipes off (applied on world load or /reload). */
public record CookingEnabledCondition() implements ResourceCondition {
	private static final ResourceConditionType<CookingEnabledCondition> TYPE = ResourceConditionType.create(
			LazybApocalypse.id("cooking_enabled"), MapCodec.unit(new CookingEnabledCondition()));

	public static void register() {
		ResourceConditions.register(TYPE);
	}

	@Override
	public ResourceConditionType<?> getType() {
		return TYPE;
	}

	@Override
	public boolean test(RegistryOps.RegistryInfoLookup registryInfo) {
		return ConfigManager.get().cookingRecipesEnabled;
	}
}
