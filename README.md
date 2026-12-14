# LAZYB Apocalypse 1.0.0 (Minecraft 26.3, Fabric)

## Read this first: what is and is not done

- The source code is complete, but **it has not been compiled yet and there is no JAR**. The workspace it
  was written in could not download Minecraft or Fabric.
- **Nothing has been tested in the game.** Treat it as a first build that may show errors.
- What was checked: 23 small checks of the timing maths and config file passed, the JSON files load,
  and the Minecraft/Fabric calls were compared by reading public 26.3 source code (not all could be confirmed).
- The build steps below compile it and then run 10 automatic in-game tests for you.

## Step 1: Back up
Copy your world folder (`.minecraft/saves/<your world>`) somewhere safe. Keep the downloaded ZIP as the
original copy of this project. Try the mod on a **copy** of your world, or a new world, first.

## Step 2: Build the JAR (option A, on GitHub, free, nothing to install)
1. Make a free account at github.com. Click **+** (top right), **New repository**, name it
   `lazyb-apocalypse`, choose **Private**, click **Create repository**.
2. Unzip the project on your computer.
3. On the new repository page click **uploading an existing file**. Open the unzipped `lazyb-apocalypse`
   folder, select **everything inside it**, drag it onto the page and click **Commit changes**.
4. The build instructions live in a hidden folder that dragging often skips. Check for a `.github` folder in
   the file list. If it is missing: **Add file** > **Create new file**, type `.github/workflows/build.yml` as
   the name, open `build-on-github.yml` from the project in Notepad, copy all of it, paste it, **Commit changes**.
5. Open the **Actions** tab. Click **build** on the left, then **Run workflow** if nothing is running.
   Wait about 5 to 15 minutes.
6. Open the finished run and scroll to **Artifacts**. Download `lazyb-apocalypse-jar` and unzip it. Your mod is
   `lazyb-apocalypse-1.0.0.jar` (ignore the one ending `-sources.jar`).

A **green tick** means it compiled and the tests passed. A **red cross** means something failed: click the run,
click the failed step, copy the red error text and send it to Claude. If only "Run in-game tests" failed, a JAR
is still produced, but do not use it on your real world yet.

## Step 2: Build the JAR (option B, on your own PC)
1. Install **JDK 25** (for example "Microsoft Build of OpenJDK 25").
2. Unzip the project. Open the `lazyb-apocalypse` folder, click the address bar, type `cmd`, press Enter.
3. Type `gradlew.bat build` and press Enter (Mac/Linux: `./gradlew build`). The first run downloads a lot.
4. The JAR is in `build\libs`. To run the tests: `gradlew.bat runGameTestServer`.

## Step 3: Install
1. You need Minecraft **26.3**, **Fabric Loader 0.20.1** or newer, and **Fabric API** for 26.3.
2. Put `lazyb-apocalypse-1.0.0.jar` into your `mods` folder next to your other mods. Do not remove anything.
3. In multiplayer, put it on the server **and** on every player's game.

## Dependencies
| Needed | Version used to build |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.0+26.3 |
| Java | 25 |
| Loom / Gradle (building only) | 1.19 / 9.8.2 |

AIOA, Contagion, Nyctophobia and Oh My, Meteors! are all optional.

## Commands (operators only)
In single player, cheats must be on. In an existing world: Esc > **Open to LAN** > **Allow Commands: ON**.

| Command | What it does |
|---|---|
| `/lazyb help` | List commands |
| `/lazyb meteor start` | Record that the meteor fell. Works once |
| `/lazyb meteor status` | Time left until infection |
| `/lazyb meteor reset` | Testing: forget meteor and infection |
| `/lazyb infection start` | Start now, or resume after stop |
| `/lazyb infection stop` | No new infections, infected animals calm down but stay infected; cancels a running countdown |
| `/lazyb infection status` | Active or not, and how many infected animals are loaded |
| `/lazyb night on` / `off` / `status` | Eternal night |
| `/lazyb infect nearest` | Infect the nearest eligible animal (16 blocks) |
| `/lazyb cure nearest` / `all` | Cure one, or all loaded |
| `/lazyb reload` | Re-read the config file |

For your series: after the meteor scene, type `/lazyb meteor start` once. Three days later the infection
starts by itself and eternal night begins. Sleeping counts toward the three days.

## How it plays
- Animals: cow, mooshroom, pig, sheep, chicken, horse, donkey, mule, goat, llama. Babies, tamed animals and
  name-tagged animals are skipped.
- Infected animals give off dark smoke. After 90 seconds they turn aggressive (red "angry" particles, low growl)
  and hunt survival players. They do nothing hostile on Peaceful, and ignore Creative and Spectator players.
- **When an infected animal hits you:** you take damage. If Contagion is installed there is also a 15% chance
  it infects you, using Contagion's own infection. Your armor does not change that 15%. Without Contagion,
  you only take damage.
- Infected animals drop contaminated raw meat. Eating it can give hunger, nausea and poison, and (with
  Contagion) a 25% infection chance. Cook it in a furnace, smoker or campfire to make it safe.
- An infected animal that burns to death drops the cooked, safe version.
- Eternal night holds the Overworld clock at midnight. You can still sleep (and set your spawn), but you wake
  to darkness after a moment.

## Configuration
The file `config/lazyb_apocalypse.json` appears after the first launch. Edit it in Notepad, save, then
`/lazyb reload`. Chances are written 0 to 1 (0.15 = 15%). Percent values are 0 to 100.

| Setting | Default | Meaning |
|---|---|---|
| infectionDelayDays | 3.0 | Days from meteor to infection |
| eternalNightOnActivation | true | Start eternal night with the infection |
| announceInfection | true | Chat warning at outbreak |
| initialInfectionChance | 0.01 | Chance per animal per check |
| dailyChanceIncrease | 0.005 | Added each day |
| maxInfectionChance | 0.10 | Upper limit |
| spreadCheckSeconds | 30 | Time between checks |
| maxNewInfectionsPerCheck | 2 | Stops sudden outbreaks |
| maxInfectedPercent / maxInfectedAnimals | 30 / 40 | Limits among loaded animals |
| incubationSeconds | 90 | Infected to aggressive |
| eligibleAnimals | list above | Which animals can be infected |
| passiveWhenInfected | empty | Animals that never attack |
| animalAggression | true | Master switch for attacks |
| detectionRange / giveUpRange | 16 / 28 | Blocks |
| chaseSpeed | 1.35 | Speed multiplier |
| attackDamage / attackDamageByAnimal | 3 / per animal | 2 = one heart |
| attackCooldownTicks | 20 | 20 = one second |
| contactSpread, contactCheckSeconds, contactSpreadRadius, contactSpreadChance | true, 10, 4, 0.05 | Animal to animal |
| useContagionForPlayerInfection | true | Turn player infection on or off |
| attackInfectionChance | 0.15 | Per hit |
| contaminatedMeatEffects | 3 effects | Effect, seconds, level (0 = I), chance |
| contaminatedMeatContagionChance | 0.25 | Per raw meat eaten |
| cookingRecipesEnabled | true | Also run `/reload` after changing |
| particles, particleViewRange, glowingInfected, sounds | true, 48, false, true | Effects. `glowingInfected` applies to newly infected animals |
| protectPetsAndNamedAnimals, infectBabies | true, false | Safety |
| debugLogging | false | Extra log lines |

If the file has a typo, the mod reports it in the log, keeps working, and does not overwrite your file.

## Compatibility notes (none of these were tested together in game)
- **AIOA:** its settings are not touched and its zombies are not changed. **Important:** AIOA's daytime spawner
  has a "require daytime" option that is on by default, so it pauses during eternal night. Normal night spawning
  continues, and `/lazyb night off` brings the daytime spawner back. If you want its spawner during eternal
  night, you can turn that option off in AIOA yourself. If AIOA zombies are set to target animals, they may
  attack infected ones. The source read was AIOA's 0.2.1 beta for 26.2, not the 26.3 release.
- **Contagion:** we call its own infection method (read from its 26.3 source), with a backup that applies its
  `contagion:infection` effect. Its zombie infection is unchanged. Contagion also needs Cloth Config.
- **Nyctophobia:** its code was not checked. We do not change fog or darkness, but permanent night will likely
  make its effects constant, which may feel very harsh.
- **Oh My, Meteors!:** its code was not checked. The two are independent: its meteors do not start our
  countdown.
- **Day counters:** during eternal night the Minecraft day number only advances when someone sleeps. Mods that
  scale with the day count, and moon phases, will pause.

## Before removing this mod
Run `/lazyb night off` first. Otherwise the clock can stay frozen. Contaminated meat items will disappear.

## Test checklist (copy of your world, or a new one)
1. Launch with all your mods; the game reaches the main menu.
2. Kill a normal cow: normal beef.
3. `/lazyb infection start`, then `/lazyb infect nearest`, switch to Survival: it chases and hits you.
4. Kill it: contaminated beef. Cook it in a furnace, smoker and campfire, and eat the result safely.
5. `/lazyb night status`, save, quit, reopen: still night and still infected.
6. `/lazyb night off`: the sun comes back.
7. With AIOA on, check zombies still spawn and climb as before. With Contagion on, let a zombie hit you.

## Troubleshooting
| Problem | Try |
|---|---|
| "Unknown or incomplete command" | Turn cheats on, or get operator rights |
| Game will not start | Check Minecraft 26.3, Fabric API present, Java 25; send `logs/latest.log` |
| No animals get infected | `/lazyb infection status`; wait; check there are untamed adult animals nearby |
| Animals are infected but calm | Difficulty must not be Peaceful; you must be in Survival; wait 90 seconds |
| No infection from hits | Contagion installed? It is a 15% chance per hit |
| Recipes missing | `cookingRecipesEnabled` must be true, then `/reload` |
| Build fails | Send the red error text to Claude |

## Features and limits
Done in code (not yet run): meteor countdown, saved state, random and contact spread, two infection stages,
chase and attack AI, contaminated meat and cooking, Contagion link, eternal night, commands, config.

Not included: rabbits and other meats (no contaminated version, so rabbits are left out of the default list),
custom animal models, any player infection system of its own.

## Where things are (for future versions)
`src/main/java/com/lazyb/apocalypse/`: `state` (countdown), `infection` (spread), `ai` (attacks), `item`
(meat), `night`, `compat`, `command`, `config`. `src/main/resources/` has recipes, textures and names.
`src/gametest/` has the automatic tests.
