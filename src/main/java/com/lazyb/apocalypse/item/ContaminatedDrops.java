package com.lazyb.apocalypse.item;

import com.lazyb.apocalypse.infection.InfectionManager;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Swaps meat in the drops of infected animals only. Vanilla loot tables are not edited. */
public final class ContaminatedDrops {
	private ContaminatedDrops() {
	}

	public static void register() {
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
			if (entity == null || !InfectionManager.isInfected(entity)) return;
			drops.replaceAll(ContaminatedDrops::contaminate);
		});
	}

	private static ItemStack contaminate(ItemStack stack) {
		Item replacement = replacement(stack);
		return replacement == null ? stack : new ItemStack(replacement, stack.getCount());
	}

	private static Item replacement(ItemStack stack) {
		if (stack.is(Items.BEEF)) return ModItems.CONTAMINATED_BEEF;
		if (stack.is(Items.PORKCHOP)) return ModItems.CONTAMINATED_PORKCHOP;
		if (stack.is(Items.CHICKEN)) return ModItems.CONTAMINATED_CHICKEN;
		if (stack.is(Items.MUTTON)) return ModItems.CONTAMINATED_MUTTON;
		// An infected animal that burns to death has already been heated, so it drops the safe version.
		if (stack.is(Items.COOKED_BEEF)) return ModItems.COOKED_CONTAMINATED_BEEF;
		if (stack.is(Items.COOKED_PORKCHOP)) return ModItems.COOKED_CONTAMINATED_PORKCHOP;
		if (stack.is(Items.COOKED_CHICKEN)) return ModItems.COOKED_CONTAMINATED_CHICKEN;
		if (stack.is(Items.COOKED_MUTTON)) return ModItems.COOKED_CONTAMINATED_MUTTON;
		return null;
	}
}
