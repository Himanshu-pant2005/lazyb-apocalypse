import com.lazyb.apocalypse.config.ConfigIO;
import com.lazyb.apocalypse.config.LazybConfig;
import com.lazyb.apocalypse.core.InfectionMath;

import java.nio.file.Files;
import java.nio.file.Path;

/** Quick checks of the parts that do not need Minecraft (maths and config file handling). */
public class LogicCheck {
	static int passed;

	static void check(boolean ok, String name) {
		if (!ok) throw new AssertionError(name);
		passed++;
	}

	public static void main(String[] args) throws Exception {
		check(InfectionMath.chance(0.01, 0.005, 0.1, 0) == 0.01, "day 0 chance");
		check(Math.abs(InfectionMath.chance(0.01, 0.005, 0.1, 48000) - 0.02) < 1e-9, "day 2 chance");
		check(InfectionMath.chance(0.01, 0.005, 0.1, 24000L * 500) == 0.1, "chance is capped");
		check(InfectionMath.cap(0, 30, 40) == 0, "no animals");
		check(InfectionMath.cap(2, 30, 40) == 1, "small herd");
		check(InfectionMath.cap(100, 30, 40) == 30, "percent cap");
		check(InfectionMath.cap(1000, 30, 40) == 40, "count cap");
		check(InfectionMath.cap(100, 0, 40) == 0, "disabled");
		check(InfectionMath.progress(20, 20) == 20, "normal time");
		check(InfectionMath.progress(11000, 100) == 11000, "sleeping counts");
		check(InfectionMath.progress(0, 20) == 20, "frozen clock");
		check(InfectionMath.progress(-5000, 20) == 20, "time set backwards");
		check(InfectionMath.progress(1_000_000, 20) == 20, "huge time jump ignored");
		check(InfectionMath.delayTicks(3) == 72000, "3 days");
		check(InfectionMath.midnightOf(0) == 18000, "midnight day 0");
		check(InfectionMath.midnightOf(47999) == 42000, "midnight day 1");
		check(InfectionMath.midnightOf(42000) == 42000, "midnight is stable");

		Path dir = Files.createTempDirectory("lazyb");
		Path file = dir.resolve("c.json");
		check(ConfigIO.read(file).infectionDelayDays == 3.0 && Files.exists(file), "default file created");
		check(ConfigIO.read(file).contaminatedMeatEffects.size() == 3, "round trip");
		Files.writeString(file, "{\"infectionDelayDays\": 5, \"maxInfectedPercent\": 900}");
		LazybConfig partial = ConfigIO.read(file);
		check(partial.infectionDelayDays == 5 && partial.maxInfectedPercent == 100, "clamped");
		check(partial.eligibleAnimals.contains("minecraft:cow"), "missing keys keep defaults");
		check(partial.damageFor("minecraft:chicken") == 1.0 && partial.damageFor("minecraft:pig") == 3.0, "damage");
		Files.writeString(file, "{ broken");
		boolean failed = false;
		try {
			ConfigIO.read(file);
		} catch (java.io.IOException e) {
			failed = true;
		}
		check(failed && Files.readString(file).equals("{ broken"), "broken file reported, not overwritten");
		System.out.println("All " + passed + " logic checks passed.");
	}
}
