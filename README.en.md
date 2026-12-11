# LunarZombieApocalyps

[Tiếng Việt](README.md) | **English**

A zombie apocalypse plugin for Paper servers. Zombies can detect players through walls, dig toward them, destroy light sources, and place blocks to build bridges or climb upward.

**[Download on Modrinth](https://modrinth.com/plugin/lunarzombieapocalyps)**

> This plugin can destroy builds and change your world. Back up your world and try it on a test server before using it.

## Versions

- Target version range: **Paper 1.21.11–26.3**.
- Java: **21** for Paper 1.21.11; **25** for Paper 26.1 and later.
- Folia is not supported.

## Features

- Detect and pursue players within **64 blocks horizontally** and **±64 blocks vertically** by default, without a direct line of sight.
- Break and place blocks within **3 blocks** of the zombie.
- Only target players in **Survival** and **Adventure** mode by default.
- Apply to both adult and baby forms of the zombie types listed below.

| Zombie type | Digging | Block placement |
| --- | --- | --- |
| Zombie, Husk, Drowned | Dig blocks at Y ≤ 60, except protected blocks | Place `COBBLESTONE` (default) at Y ≤ 60 to build bridges and pillars |
| Zombified Piglin | Dig `NETHERRACK` only, at any height | Place `NETHERRACK` only at Y ≤ 60 to build bridges and pillars (ignores standard placement material) |
| Zombie Villager | Dig blocks at any height, except protected blocks | Place `COBBLESTONE` (default) at any height to build bridges and pillars |

Zombies, Husks, Drowned, and Zombie Villagers can destroy torches, lanterns, sea lanterns, campfires, jack o'lanterns, and supported light-source variants within 3 blocks at any height (Zombified Piglins break `NETHERRACK` only). All types listed above can destroy boats and minecarts within 3 blocks at any height; vehicles with inventories are protected by default.

## Installation

1. Download the plugin JAR from [Modrinth](https://modrinth.com/plugin/lunarzombieapocalyps) and back up your world.
2. Stop the server and copy the JAR into the `plugins/` folder.
3. Start the server to generate or automatically update `plugins/LunarZombieApocalyps/config.yml`.
4. Adjust the configuration as needed, then run `/lza reload`.

Stop and restart the server whenever you replace the JAR or update the plugin. When upgrading from an older version, the plugin automatically backs up `config.yml` to `config-backup-*.yml` before appending missing keys while keeping your existing settings.

## Commands and permissions

| Command | Description | Permission |
| --- | --- | --- |
| `/lza status` | View plugin status (including horizontal/vertical pursuit ranges, interaction radius, dig height limit, protection settings, and tracked zombies) | `lunarzombieapocalyps.admin` |
| `/lza reload` | Reload the configuration | `lunarzombieapocalyps.admin` |

You can use `/lunarzombie` instead of `/lza`. The admin permission is granted to server operators by default.

Grant `lunarzombieapocalyps.bypass` to exempt a player from the plugin's pursuit system. This permission is not granted by default, even to server operators.

## Configuration

Edit the following settings in `plugins/LunarZombieApocalyps/config.yml`, then run `/lza reload`:

| Setting | Default | Description |
| --- | --- | --- |
| `enabled` | `true` | Enable or disable the plugin |
| `allowed-worlds` | `[]` | Worlds where the plugin is active; leave empty for all worlds |
| `pursuit.horizontal-range` | `64.0` | Horizontal X/Z pursuit radius (4–256 blocks) |
| `pursuit.vertical-range` | `64.0` | Maximum vertical pursuit height difference above or below (0–256 blocks) |
| `interaction.radius` | `3.0` | Range for breaking and placing blocks and destroying vehicles |
| `interaction.standard-dig-max-y` | `60` | Maximum digging height (inclusive) for Zombies, Husks, and Drowned |
| `interaction.standard-place-enabled` | `true` | Enable or disable block placement for non-villager zombie variants |
| `interaction.standard-place-max-y` | `60` | Maximum placed block Y level (inclusive) for non-villager zombie variants |
| `interaction.standard-place-material` | `COBBLESTONE` | Block placed by Zombies, Husks, and Drowned (Zombified Piglins always place `NETHERRACK`) |
| `interaction.standard-allow-bridging` | `true` | Allow non-villager variants to bridge gaps |
| `interaction.standard-allow-pillaring` | `true` | Allow non-villager variants to pillar upward |
| `interaction.villager-place-material` | `COBBLESTONE` | Block used by zombie villagers for building at any height |
| `interaction.villager-allow-bridging` | `true` | Allow zombie villagers to bridge gaps |
| `interaction.villager-allow-pillaring` | `true` | Allow zombie villagers to pillar upward |
| `safety.protect-inventory-containers` | `true` | Protect chests and other blocks with inventories |
| `safety.protect-inventory-vehicles` | `true` | Protect boats and minecarts with inventories |
| `safety.protected-blocks` | Included list | Add blocks that zombies must not break or replace |

The legacy `pursuit.range` key is still supported as a fallback whenever `pursuit.horizontal-range` or `pursuit.vertical-range` is missing, and is automatically migrated to the new keys on server startup.

The configuration file also includes options for pursuit speed, progressive block digging, action cooldowns (`cooldowns.*`), and per-cycle scheduler limits (`scheduler.*`).

## Protection and notes

- Zombies do not break or replace water or lava. Water is preserved by default when a waterlogged block is broken.
- Bedrock, barriers, all command block types, structure blocks, structure voids, jigsaw blocks, Nether and End portal blocks, End portal frames, and End gateways are protected by default.
- Command block minecarts are always protected.
- The plugin respects the `mobGriefing` gamerule by default. If zombies do not break or place blocks, check the gamerule and plugin configuration.
- Region-protection plugins may require mob-griefing protection flags to be enabled. Test protected regions before opening the server to players.

## Bug reports

Open an [issue](https://github.com/KurosawaTomoya/LunarZombieApocalyps/issues) with your Paper version, Java version, steps to reproduce the problem, and any relevant error logs. Do not include passwords, tokens, or private information in logs.
