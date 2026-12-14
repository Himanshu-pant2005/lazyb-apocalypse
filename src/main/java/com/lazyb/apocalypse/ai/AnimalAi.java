package com.lazyb.apocalypse.ai;

import com.lazyb.apocalypse.mixin.MobAccessor;
import net.minecraft.world.entity.PathfinderMob;

/** Adds or removes our single goal. Vanilla goals are never removed or replaced. */
public final class AnimalAi {
	private AnimalAi() {
	}

	public static void attach(PathfinderMob mob) {
		detach(mob);
		((MobAccessor) mob).lazyb$getGoalSelector().addGoal(0, new InfectedChaseGoal(mob));
	}

	public static void detach(PathfinderMob mob) {
		((MobAccessor) mob).lazyb$getGoalSelector().removeAllGoals(goal -> goal instanceof InfectedChaseGoal);
	}
}
