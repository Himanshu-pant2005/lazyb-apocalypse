package com.lazyb.apocalypse.item;

import com.lazyb.apocalypse.LazybApocalypse;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModItems {
	private static final List<Item> ALL = new ArrayList<>();

	public static final Item CONTAMINATED_BEEF = raw("contaminated_beef", 3);
	public static final Item CONTAMINATED_PORKCHOP = raw("contaminated_porkchop", 3);
	public static final Item CONTAMINATED_CHICKEN = raw("contaminated_chicken", 2);
	public static final Item CONTAMINATED_MUTTON = raw("contaminated_mutton", 2);
	public static final Item COOKED_CONTAMINATED_BEEF = cooked("cooked_contaminated_beef", 8, 0.8F);
	public static final Item COOKED_CONTAMINATED_PORKCHOP = cooked("cooked_contaminated_porkchop", 8, 0.8F);
	public static final Item COOKED_CONTAMINATED_CHICKEN = cooked("cooked_contaminated_chicken", 6, 0.6F);
	public static final Item COOKED_CONTAMINATED_MUTTON = cooked("cooked_contaminated_mutton", 6, 0.8F);

	private ModItems() {
	}

	private static Item raw(String name, int nutrition) {
		return add(name, ContaminatedMeatItem::new, food(nutrition, 0.3F));
	}

	private static Item cooked(String name, int nutrition, float saturation) {
		return add(name, Item::new, food(nutrition, saturation));
	}

	private static FoodProperties food(int nutrition, float saturation) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
	}

	private static Item add(String name, Function<Item.Properties, Item> factory, FoodProperties food) {
		Identifier id = LazybApocalypse.id(name);
		Item.Properties properties = new Item.Properties().food(food).useItemDescriptionPrefix()
				.setId(ResourceKey.create(Registries.ITEM, id));
		Item item = Registry.register(BuiltInRegistries.ITEM, id, factory.apply(properties));
		ALL.add(item);
		return item;
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS)
				.register(output -> ALL.forEach(output::accept));
	}
}
