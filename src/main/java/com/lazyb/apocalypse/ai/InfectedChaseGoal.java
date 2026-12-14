package com.lazyb.apocalypse.ai;

import com.lazyb.apocalypse.compat.ContagionCompat;
import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.config.LazybConfig;
import com.lazyb.apocalypse.infection.InfectionManager;
import com.lazyb.apocalypse.infection.Stage;
import com.lazyb.apocalypse.state.ApocalypseManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

import java.util.EnumSet;

/**
 * Chase and bite the nearest survival player. Keeps the same target until it escapes, so it does not flip
 * between players. Passive animals have no attack-damage attribute, so damage is dealt directly.
 */
public class InfectedChaseGoal extends Goal {
	private final PathfinderMob mob;
	private ServerPlayer target;
	private int searchDelay;
	private int repathDelay;
	private int attackDelay;

	public InfectedChaseGoal(PathfinderMob mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	private boolean allowed() {
		if (!(mob.level() instanceof ServerLevel level)) return false;
		LazybConfig config = ConfigManager.get();
		return config.animalAggression
				&& level.getDifficulty() != Difficulty.PEACEFUL
				&& !mob.isVehicle()
				&& InfectionManager.stage(mob) == Stage.AGGRESSIVE
				&& !config.passiveWhenInfected.contains(InfectionManager.typeId(mob))
				&& ApocalypseManager.state(level.getServer()).infectionActive();
	}

	private boolean valid(ServerPlayer player, double range) {
		return player != null && player.isAlive() && !player.isRemoved() && !player.isCreative() && !player.isSpectator()
				&& player.level() == mob.level() && mob.distanceToSqr(player) <= range * range;
	}

	@Override
	public boolean canUse() {
		if (searchDelay-- > 0 || !allowed()) return false;
		searchDelay = 5;
		double range = ConfigManager.get().detectionRange;
		ServerPlayer nearest = null;
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (valid(player, range) && (nearest == null || mob.distanceToSqr(player) < mob.distanceToSqr(nearest))
					&& mob.getSensing().hasLineOfSight(player)) {
				nearest = player;
			}
		}
		target = nearest;
		return target != null;
	}

	@Override
	public boolean canContinueToUse() {
		return allowed() && valid(target, ConfigManager.get().giveUpRange);
	}

	@Override
	public void start() {
		repathDelay = 0;
		attackDelay = 0;
	}

	@Override
	public void stop() {
		target = null;
		mob.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (target == null || !(mob.level() instanceof ServerLevel level)) return;
		LazybConfig config = ConfigManager.get();
		mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
		// Goats and a few others also have "brain" AI; clear its walk target so it does not fight the chase.
		mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		if (--repathDelay <= 0) {
			repathDelay = 10;
			mob.getNavigation().moveTo(target, config.chaseSpeed);
		}
		if (attackDelay > 0) attackDelay--;
		double reach = (mob.getBbWidth() + target.getBbWidth()) / 2.0 + 0.8;
		double dx = target.getX() - mob.getX();
		double dz = target.getZ() - mob.getZ();
		if (attackDelay == 0 && dx * dx + dz * dz <= reach * reach && Math.abs(target.getY() - mob.getY()) < 1.5
				&& mob.getSensing().hasLineOfSight(target)) {
			attackDelay = config.attackCooldownTicks;
			float damage = (float) config.damageFor(InfectionManager.typeId(mob));
			if (damage > 0 && target.hurtServer(level, level.damageSources().mobAttack(mob), damage)
					&& mob.getRandom().nextDouble() < config.attackInfectionChance) {
				ContagionCompat.tryInfect(target);
			}
		}
	}
}
