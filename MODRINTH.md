# CameraManagerPlugin

Paper plugin that shakes, moves and tilts the camera of players with a command or from other plugins. The effects are shown by the companion client mod `CameraManager`.

## Features
- Smooth camera shake with adjustable rotation (yaw, pitch, roll), position, duration, frequency and fade in and out
- Move the camera along its own axes or along the world axes, and tilt it, then return it smoothly
- Effects can be named, so one can be replaced or stopped without touching the others
- Target one player, several players or selectors such as `@a`
- Server-side limits so a command cannot request an extreme effect
- Messages in English and Russian
- Public API and a cancellable event for other plugins

## Requirements
- Paper 1.21.11, Java 21
- No other plugins required
- Players need the `CameraManager` client mod, version 3.0.0 or newer, to see the effects

## Installation
1. Put `CameraManagerPlugin-<version>.jar` into the `plugins` folder.
2. Start the server; `plugins/CameraManagerPlugin/config.yml` is created.

## Commands
The alias `/camera` works for every command.

| Command | Permission | Description |
|---|---|---|
| `/cameramanager shake [targets [angle [position [duration [frequency [id]]]]]]` | `cameramanager.shake` | Start a smooth camera shake |
| `/cameramanager move camera <targets> <x> <y> <z> [duration [id]]` | `cameramanager.move` | Move the camera right (`x`), up (`y`) and forward (`z`) relative to where the player looks, hold, and return |
| `/cameramanager move world <targets> <x> <y> <z> [duration [id]]` | `cameramanager.move` | Move the camera east (`x`), up (`y`) and south (`z`) in the world, hold, and return |
| `/cameramanager tilt <targets> <yaw> <pitch> <roll> [duration [id]]` | `cameramanager.move` | Turn the camera by the given angles, hold, and return |
| `/cameramanager stop [targets [id]]` | `cameramanager.stop` | Stop the effect with the given `id`, or all effects without it |
| `/cameramanager reload` | `cameramanager.reload` | Reload `config.yml` |

- `targets` is a player selector. For `shake` and `stop` it is optional and defaults to you; from the console it is required. `move` and `tilt` always need it, for example `@s`.
- `angle`, `yaw`, `pitch` and `roll` are in degrees, `x`, `y`, `z` and `position` are in blocks, `duration` is in seconds (at least `0.05`), `frequency` is in hertz (`0.1..60`).
- For `shake`, `angle` is the total swing of yaw and pitch and `position` is the total swing right and up, so `angle 20` moves the view up to 10 degrees to each side. Omitted values come from `config.yml`.
- For `move` and `tilt`, positive yaw turns right, positive pitch looks down, positive roll tilts the camera to the right. Negative values go the other way.
- `id` is up to 64 characters of `a-z`, `0-9`, `_`, `.` and `-`. Starting an effect with an `id` that is already running replaces it; effects with different ids run together.
- Values above the configured maximum are reduced to it. Players without the mod are skipped and listed in the reply.

Examples:
```text
/cameramanager shake @a 15 0.1 2.5
/cameramanager shake @a 8 0 4 2 rumble
/cameramanager move camera @s 0 0 -1 1.5
/cameramanager tilt @a 0 0 12 3 sway
/cameramanager stop @a rumble
```

## Permissions
| Permission | Default | Description |
|---|---|---|
| `cameramanager.shake` | op | Use `/cameramanager shake` |
| `cameramanager.move` | op | Use `/cameramanager move` and `/cameramanager tilt` |
| `cameramanager.stop` | op | Use `/cameramanager stop` |
| `cameramanager.reload` | op | Use `/cameramanager reload` |
| `cameramanager.admin` | op | All of the above |

## Configuration
File: `plugins/CameraManagerPlugin/config.yml`. Invalid values are reported in the console and replaced with the defaults.

| Key | Type | Default | Range | Description |
|---|---|---|---|---|
| `settings.language` | string | `auto` | `ru`, `en`, `auto` | Message language; `auto` follows the player's client language, the console always uses English |
| `settings.default-angle-degrees` | number | `20.0` | `0..settings.max-angle-degrees` | Shake swing of yaw and pitch when the command omits it |
| `settings.default-position-blocks` | number | `0.2` | `0..settings.max-position-blocks` | Shake swing right and up when the command omits it |
| `settings.default-duration-seconds` | number | `1.0` | `0.05..settings.max-duration-seconds` | Duration when the command omits it |
| `settings.default-attack-seconds` | number | `0.05` | `0..settings.max-duration-seconds` | Time an effect takes to reach full strength |
| `settings.default-release-seconds` | number | `0.5` | `0..settings.max-duration-seconds` | Time an effect takes to fade out at the end |
| `settings.default-frequency-hz` | number | `8.0` | `0.1..settings.max-frequency-hz` | Shake pace; low is a slow sway, high is a rapid tremble |
| `settings.default-curve` | string | `sine` | `linear`, `sine`, `quad`, `cubic` | Easing of the fade in and fade out |
| `settings.max-angle-degrees` | number | `90.0` | `0..180` | Upper limit of every rotation axis |
| `settings.max-position-blocks` | number | `2.0` | `0..16` | Upper limit of every position axis |
| `settings.max-duration-seconds` | number | `60.0` | `0.05..600` | Upper limit of the duration |
| `settings.max-frequency-hz` | number | `30.0` | `0.1..60` | Upper limit of the shake frequency |

A typical stricter setup:
```yaml
settings:
  language: en
  default-angle-degrees: 10.0
  default-position-blocks: 0.1
  default-duration-seconds: 0.5
  default-frequency-hz: 5.0
  max-angle-degrees: 30.0
  max-position-blocks: 0.5
  max-duration-seconds: 10.0
  max-frequency-hz: 12.0
```

## Data
The plugin creates only `config.yml`. To reset it, stop the server, delete the file and start the server again.

## Companion mod
The `CameraManager` Fabric mod (Minecraft 1.21.11, version 3.0.0 or newer) draws the effects on the player's screen. Without it nothing is sent to the player and the command lists them as skipped. Players keep control on their side: they can turn effects off, reduce their intensity or enable a reduced-motion mode, and these settings override the server.

Version 3.0.0 of the plugin and the mod use a new network format; older versions of the mod ignore its effects, so update both together.

The plugin settings related to the mod are the `max-*` limits: they cap what any command or plugin can request.

## Troubleshooting
- **A player is listed as skipped:** the player does not have the mod installed, has an older version, or has joined only a moment ago. Ask them to install `CameraManager` 3.0.0 or newer for 1.21.11 and rejoin.
- **The effect is weaker or shorter than requested:** the request exceeded a `settings.max-*` limit, or the player lowered the intensity or enabled reduced motion in the mod. Reduced motion removes roll and position movement.
- **"Specify targets" from the console:** the console has no player; add a target such as `@a` or a player name.
- **Warnings about `settings.*` at startup:** a value is out of range; fix it in `config.yml` and run `/cameramanager reload`.
- **Roll tilts the wrong way:** report it with your Minecraft version; the direction is set in the mod.

## License
All rights reserved.
