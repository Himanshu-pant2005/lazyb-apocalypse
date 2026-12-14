package com.lazyb.apocalypse.gametest;

import com.lazyb.apocalypse.config.ConfigManager;
import com.lazyb.apocalypse.config.LazybConfig;
import com.lazyb.apocalypse.infection.InfectionData;
import com.lazyb.apocalypse.infection.InfectionManager;
import com.lazyb.apocalypse.item.ModItems;
import com.lazyb.apocalypse.night.EternalNight;
import com.lazyb.apocalypse.state.ApocalypseManager;
import com.lazyb.apocalypse.state.WorldState;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/** Headless in-game tests: run with "gradlew runGameTestServer". */
public class LazybGameTests {
	private static void check(boolean condition, String message) {
		if (!condition) throw new GameTestAssertException(Component.literal(message), 0);
	}

	/** Turns off random spread so tests are predictable. */
	private static LazybConfig calmConfig() {
		LazybConfig config = ConfigManager.get();
		config.initialInfectionChance = 0;
		config.dailyChanceIncrease = 0;
		config.contactSpread = false;
		return config;
	}

	private static <T extends PathfinderMob> T spawnStill(GameTestHelper helper, EntityType<T> type) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) helper.setBlock(x, 1, z, Blocks.STONE);
		}
		T mob = helper.spawn(type, new Vec3(3.5, 2, 3.5));
		mob.setNoAi(true);
		return mob;
	}

	private static boolean dropped(GameTestHelper helper, PathfinderMob mob, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(3),
				e -> e.getItem().is(item)).size() > 0;
	}

	private static void kill(GameTestHelper helper, PathfinderMob mob) {
		mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000.0F);
	}

	private static <T extends PathfinderMob> void checkDrops(GameTestHelper helper, EntityType<T> type,
			boolean infected, Item expected, Item forbidden) {
		calmConfig();
		T mob = spawnStill(helper, type);
		if (infected) InfectionManager.infect(mob);
		kill(helper, mob);
		helper.runAfterDelay(2, () -> {
			check(dropped(helper, mob, expected), "expected meat was not dropped");
			check(!dropped(helper, mob, forbidden), "wrong meat was dropped");
			helper.succeed();
		});
	}

	@GameTest
	public void healthyCowDropsVanillaBeef(GameTestHelper helper) {
		checkDrops(helper, EntityTypes.COW, false, Items.BEEF, ModItems.CONTAMINATED_BEEF);
	}

	@GameTest
	public void infectedCowDropsContaminatedBeef(GameTestHelper helper) {
		checkDrops(helper, EntityTypes.COW, true, ModItems.CONTAMINATED_BEEF, Items.BEEF);
	}

	@GameTest
	public void infectedPigDropsContaminatedPorkchop(GameTestHelper helper) {
		checkDrops(helper, EntityTypes.PIG, true, ModItems.CONTAMINATED_PORKCHOP, Items.PORKCHOP);
	}

	@GameTest
	public void infectedChickenDropsContaminatedChicken(GameTestHelper helper) {
		checkDrops(helper, EntityTypes.CHICKEN, true, ModItems.CONTAMINATED_CHICKEN, Items.CHICKEN);
	}

	@GameTest
	public void infectedSheepDropsContaminatedMutton(GameTestHelper helper) {
		checkDrops(helper, EntityTypes.SHEEP, true, ModItems.CONTAMINATED_MUTTON, Items.MUTTON);
	}

	@GameTest
	public void allCookingRecipesWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Item[][] pairs = {
				{ModItems.CONTAMINATED_BEEF, ModItems.COOKED_CONTAMINATED_BEEF},
				{ModItems.CONTAMINATED_PORKCHOP, ModItems.COOKED_CONTAMINATED_PORKCHOP},
				{ModItems.CONTAMINATED_CHICKEN, ModItems.COOKED_CONTAMINATED_CHICKEN},
				{ModItems.CONTAMINATED_MUTTON, ModItems.COOKED_CONTAMINATED_MUTTON}};
		List<RecipeManager.CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe>> cookers = List.of(
				RecipeManager.createCheck(RecipeType.SMELTING),
				RecipeManager.createCheck(RecipeType.SMOKING),
				RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING));
		for (var cooker : cookers) {
			for (Item[] pair : pairs) {
				SingleRecipeInput input = new SingleRecipeInput(new ItemStack(pair[0]));
				ItemStack out = cooker.getRecipeFor(input, level)
						.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
				check(out.is(pair[1]), "a cooking recipe is missing");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void rawIsDangerousAndCookedIsSafe(GameTestHelper helper) {
		LazybConfig config = calmConfig();
		config.contaminatedMeatEffects.forEach(e -> e.chance = 1.0);
		var villager = spawnStill(helper, EntityTypes.VILLAGER);
		new ItemStack(ModItems.COOKED_CONTAMINATED_BEEF).finishUsingItem(helper.getLevel(), villager);
		check(villager.getActiveEffects().isEmpty(), "cooked meat caused effects");
		new ItemStack(ModItems.CONTAMINATED_BEEF).finishUsingItem(helper.getLevel(), villager);
		check(!villager.getActiveEffects().isEmpty(), "raw contaminated meat had no effect");
		helper.succeed();
	}

	@GameTest
	public void cannotBeInfectedTwiceAndNamedAnimalsAreSkipped(GameTestHelper helper) {
		calmConfig();
		var cow = spawnStill(helper, EntityTypes.COW);
		check(InfectionManager.infect(cow), "first infection failed");
		check(!InfectionManager.infect(cow), "animal was infected twice");
		check(InfectionManager.cure(cow), "cure failed");
		cow.setCustomName(Component.literal("Bessie"));
		check(!InfectionManager.isEligible(cow), "a named animal was eligible");
		helper.succeed();
	}

	@GameTest
	public void savedDataSurvivesEncoding(GameTestHelper helper) {
		WorldState state = new WorldState(5, 6, 7, 8, 9, true, true, false);
		var tag = WorldState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
		check(WorldState.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().equals(state), "world state changed");
		InfectionData data = new InfectionData(true, 1234);
		var entityTag = InfectionData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
		check(InfectionData.CODEC.parse(NbtOps.INSTANCE, entityTag).getOrThrow().equals(data), "animal data changed");
		helper.succeed();
	}

	/** One sequence, because these steps all change the same world-wide state. */
	@GameTest(maxTicks = 300)
	public void meteorNightAndAggression(GameTestHelper helper) {
		LazybConfig config = calmConfig();
		config.infectionDelayDays = 0;
		config.attackInfectionChance = 0;
		var server = helper.getLevel().getServer();
		server.setDifficulty(Difficulty.NORMAL, true);

		ApocalypseManager.resetMeteor(server);
		check(ApocalypseManager.startMeteor(server), "meteor did not start");
		check(!ApocalypseManager.startMeteor(server), "countdown could be restarted");
		ApocalypseManager.update(server);
		check(ApocalypseManager.state(server).infectionActive(), "infection did not start after the delay");
		check(ApocalypseManager.state(server).eternalNight(), "eternal night did not start");
		check(Math.floorMod(EternalNight.clockTicks(server), 24000L) == 18000L, "clock is not at midnight");
		EternalNight.disable(server);
		check(!ApocalypseManager.state(server).eternalNight(), "night off failed");
		EternalNight.enable(server);

		var cow = spawnStill(helper, EntityTypes.COW);
		cow.setNoAi(false);
		InfectionManager.infect(cow);
		InfectionManager.makeAggressive(cow);
		ServerPlayer player = survivalPlayer(helper);
		helper.succeedWhen(() -> {
			check(player.getLastDamageSource() != null && player.getLastDamageSource().getEntity() == cow,
					"infected cow has not attacked the player");
			EternalNight.disable(server);
			cow.discard();
			player.discard();
		});
	}

	private static ServerPlayer survivalPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(
				new GameProfile(UUID.randomUUID(), "lazyb-test"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		try {
			// A new player ignores damage until its (here non-existent) client has loaded.
			Method loaded = ServerGamePacketListenerImpl.class.getDeclaredMethod("markClientLoaded");
			loaded.setAccessible(true);
			loaded.invoke(player.connection);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		helper.onEachTick(() -> {
			if (!player.isRemoved()) player.doTick();
		});
		Vec3 pos = helper.absoluteVec(new Vec3(5.5, 2, 3.5));
		player.snapTo(pos.x, pos.y, pos.z, 0, 0);
		return player;
	}
}
