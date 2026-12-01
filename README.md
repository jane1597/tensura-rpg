# Tensura Leveling

A standalone NeoForge addon for **Minecraft 1.21.1** and **Tensura: Reincarnated 2.0.1.5**.
It adds player XP, levels, six allocatable attributes, and an in-game status screen.

## Requirements

- Minecraft Java Edition 1.21.1
- NeoForge 21.1.x (the project is configured for 21.1.248)
- Java 21
- Tensura: Reincarnated 2.0.1.5 (`tensura-neoforge-2.0.1.5.jar`)

The Tensura JAR is a required external dependency and is **not** bundled in this source project or in the built addon JAR. The build downloads the matching CurseForge artifact through CurseMaven for compilation. You still need the Tensura mod installed in the Minecraft instance/server.

## Gameplay

- Earn progression XP by personally killing non-player living entities.
- Gain 2 stat points each time you level up.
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

Valid stat names are `strength`, `vitality`, `agility`, `magicule`, `defense`, and `intelligence`.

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

## Build on GitHub

1. Create a new, empty GitHub repository.
2. Extract this ZIP file.
3. Upload the **contents inside** the `TensuraLeveling-1.21.1` folder to the root of your new repository. The `.github/workflows/build.yml` file must remain in the `.github/workflows/` path.
4. Open the repository's **Actions** tab and select **Build Tensura Leveling**.
5. When the workflow succeeds, open its run and download the `tensura-leveling-1.21.1` artifact. The compiled `.jar` is inside that artifact ZIP.

The workflow builds with Java 21 and Gradle 9.2.1.

## Important testing note

This source project includes the screen, key mapping, packets, and server-side stat allocation, but it has **not been compiled or tested inside Minecraft in this environment**. Gradle and external Maven downloads are not available in the current build environment. Run the GitHub Actions build first; if it fails, share the complete Actions log so the exact compile error can be corrected. Test in a backup world before using it in an established save.
