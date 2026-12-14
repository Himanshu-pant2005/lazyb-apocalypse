package com.lazyb.apocalypse.item;

import com.lazyb.apocalypse.compat.ContagionCompat;
import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.config.LazybConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Raw meat from an infected animal. Effects are read from the config on every bite. */
public class ContaminatedMeatItem extends Item {
	public ContaminatedMeatItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
		ItemStack result = super.finishUsingItem(stack, level, eater);
		if (!level.isClientSide()) {
			LazybConfig config = ConfigManager.get();
			for (LazybConfig.FoodEffect food : config.contaminatedMeatEffects) {
				Identifier id = Identifier.tryParse(food.effect);
				if (id == null || eater.getRandom().nextDouble() >= food.chance) continue;
				BuiltInRegistries.MOB_EFFECT.getOptional(id).ifPresent(effect -> eater.addEffect(new MobEffectInstance(
						BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect),
						Math.max(1, food.seconds) * 20, Math.max(0, food.amplifier))));
			}
			if (eater instanceof Player player && eater.getRandom().nextDouble() < config.contaminatedMeatContagionChance) {
				ContagionCompat.tryInfect(player);
			}
		}
		return result;
	}
}
