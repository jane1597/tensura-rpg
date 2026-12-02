# Tensura Leveling

A standalone NeoForge addon for **Minecraft 1.21.1** and **Tensura: Reincarnated 2.0.1.5**.
It adds player XP, levels, seven allocatable attributes, and an in-game status screen.

## Requirements

- Minecraft Java Edition 1.21.1
- NeoForge 21.1.x (the project is configured for 21.1.248)
- Java 21
- Tensura: Reincarnated 2.0.1.5 (`tensura-neoforge-2.0.1.5.jar`)

The Tensura JAR is a required external dependency and is **not** bundled in this source project or in the built addon JAR. The build downloads the matching CurseForge artifact through CurseMaven for compilation. You still need the Tensura mod installed in the Minecraft instance/server.

## Gameplay

- Earn progression XP by personally killing non-player living entities.
- Gain 5 stat points each time you level up.
- Each player’s level, XP, unspent points, and attributes are saved with a NeoForge player attachment.
- Spend points with the in-game screen or the `/tlevel allocate <stat> <amount>` command.

### Attributes

| Attribute | Effect per point |
|---|---|
| Strength | +0.5 attack damage |
| Vitality | +2 maximum health |
| Agility | +1% base movement speed |
| Magicule | +50 Tensura maximum Magicule |
| Defense | +0.5 armor |
| Intelligence | +5% Tensura ability mastery gain and +5% ability learning gain |
| Magic | +5% player-owned magic and elemental damage (fire, cold/ice, earth, water, wind, lightning, and related elements) |

Intelligence uses Tensura's `ABILITY_MASTERY_GAIN` and `ABILITY_LEARNING_GAIN` attributes. Because this is the generic Tensura skill gain path, it is intended to benefit skill mastery/learning broadly, including resistance skills that use the same system.

## Status screen and controls

- Press **K** to open the Tensura Leveling status screen.
- The key is registered in **Options → Controls → Key Binds → Tensura Leveling**.
- Change the key to any available key from Minecraft's Controls screen.
- The `+` button beside an attribute spends one available point. The server checks the balance and sends the updated values back to the screen.
- Press Escape or the Done button to close the screen.

## Commands

```text
/tlevel
/tlevel level
/tlevel stats
/tlevel allocate <stat> <amount>
```

Valid stat names are `strength`, `vitality`, `agility`, `magicule`, `defense`, `intelligence`, and `magic`.

## Build locally

Use a Java 21 installation and Gradle 9.2.1 (the version used by the NeoForge 1.21.1 MDK):

```bash
gradle --no-daemon build
```

The output JAR will be in:

```text
build/libs/tensuraleveling-1.0.0.jar
```

Copy that JAR into the `mods` folder alongside NeoForge and Tensura: Reincarnated.

## Important: preserve the folder structure

Do **not** upload the `.java` files, `neoforge.mods.toml`, or `en_us.json` directly to the repository root. Their folders are required by Gradle and NeoForge.

The repository must contain this layout:

```text
.github/workflows/build.yml
src/main/java/com/example/tensuraleveling/TensuraLeveling.java
src/main/java/com/example/tensuraleveling/client/...
src/main/java/com/example/tensuraleveling/command/...
src/main/java/com/example/tensuraleveling/event/...
src/main/java/com/example/tensuraleveling/network/...
src/main/java/com/example/tensuraleveling/progression/...
src/main/resources/META-INF/neoforge.mods.toml
src/main/resources/assets/tensuraleveling/lang/en_us.json
build.gradle
gradle.properties
settings.gradle
```

## Build on GitHub

1. Extract this ZIP while keeping its folders intact.
2. Copy **all files and folders inside the extracted project** into the root of your GitHub repository. Do not flatten the `src` folder or the `.github/workflows` folder.
3. Confirm `src/main/java/` and `src/main/resources/` are visible in the GitHub **Code** tab.
4. Open the repository's **Actions** tab and select **Build Tensura Leveling** (or push a commit to trigger it).
5. When the workflow succeeds, open its run and download the `tensura-leveling-1.21.1` artifact. The compiled `.jar` is inside that artifact ZIP.

The workflow builds with Java 21 and Gradle 9.2.1.

## Important testing note

This source project includes the screen, key mapping, packets, and server-side stat allocation, but it has **not been compiled or tested inside Minecraft in this environment**. Gradle and external Maven downloads are not available in the current build environment. Run the GitHub Actions build first; if it fails, share the complete Actions log so the exact compile error can be corrected. Test in a backup world before using it in an established save.
