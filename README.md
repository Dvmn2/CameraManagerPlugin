# CameraManagerPlugin

Paper plugin that plays camera effects (shake, move, tilt) on players who have the companion client mod. Companion client mod: `CameraManager`.

## Requirements
- Minecraft 1.21.11, Paper, Java 21
- Companion mod `CameraManager` >= 3.0.0 (players without it are skipped)

## Build and run
```bash
./gradlew build      # build/libs/CameraManagerPlugin-3.0.0.jar
./gradlew runServer  # Paper 1.21.11 test server
```

## Architecture
```text
net.dvmn2.cameramanagerplugin
├── CameraManagerPlugin        composition root
├── CameraManagerSettings      immutable snapshot of config.yml (Defaults, Limits)
├── CameraManagerApiImpl       public API implementation (package-private)
├── CameraEffectDispatcher     detects the mod, fires the event, applies limits, sends packets
├── Lang                       RU/EN message tables (MiniMessage)
├── Permissions                permission node constants
├── api
│   ├── CameraManagerApi       public service interface
│   ├── CameraEffect           immutable, clamped effect description
│   ├── EffectType             SHAKE / OFFSET
│   ├── Curve                  LINEAR / SINE / QUAD / CUBIC
│   ├── Space                  CAMERA / WORLD
│   ├── NoiseMode              SMOOTH / RANDOM
│   ├── EffectResult           SUCCESS / NO_MOD / CANCELLED
│   └── PlayerCameraEffectEvent  cancellable event before an effect is sent
├── command
│   ├── CameraManagerCommand   Brigadier tree of /cameramanager
│   └── ArgumentChain          builds chains of optional trailing arguments
└── util
    ├── EffectPayloads         channel names, PROTOCOL, packet encoders
    └── Wire                   VarInt and string writers
```

| Class | Responsibility |
|---|---|
| `CameraManagerPlugin` | wiring, enable/disable order, `reloadAll()` |
| `CameraManagerSettings` | parses and validates `config.yml`; invalid values are logged and replaced with defaults |
| `CameraEffectDispatcher` | owns the outgoing channels; fires the event; applies the server limits; stateless per player |
| `CameraManagerCommand` | `reload`, `shake`, `move`, `tilt`, `stop`; builds `CameraEffect` from arguments and defaults |
| `EffectPayloads` | single source of truth for the plugin side of the protocol |

Threading: everything runs on the main server thread. The only static mutable state is the language in `Lang` (volatile).

Lifecycle:
1. `onEnable`: `saveDefaultConfig`, parse settings, `CameraEffectDispatcher.start()` (registers outgoing channels), register the command through the `COMMANDS` lifecycle event, register the API service.
2. `onDisable`: `CameraEffectDispatcher.shutdown()` (unregisters channels). Bukkit removes the service registration.

## Public API
Obtain the service on the main thread:
```java
CameraManagerApi api = Bukkit.getServicesManager().load(CameraManagerApi.class);
if (api != null && api.hasMod(player)) {
    // Smooth shake at 6 Hz that can be stopped by id.
    api.play(player, CameraEffect.shake(30f, 0.1f, 2000)
            .withId("explosion")
            .withFrequencyHz(6f)
            .withRotation(30f, 30f, 8f));

    // Tilt the camera 15 degrees and move it half a block to the right, then return.
    api.play(player, CameraEffect.offset()
            .withRotation(0f, 0f, 15f)
            .withPosition(0.5f, 0f, 0f)
            .withDurationMillis(1500));

    api.stop(player, "explosion");
    api.stopAll(player);
}
```

| Method | Description |
|---|---|
| `boolean hasMod(Player)` | true if the client registered the effect channel |
| `EffectResult play(Player, CameraEffect)` | fires `PlayerCameraEffectEvent`, reduces the effect to the `max-*` limits of `config.yml`, sends it |
| `EffectResult stop(Player, String id)` | stops the effect with the given id; the id must be valid and not empty |
| `EffectResult stopAll(Player)` | stops all active effects of the player |

`CameraEffect` timeline: the effect lasts `durationMillis`; its strength rises from 0 to 1 during `attackMillis`, holds, and falls to 0 during the last `releaseMillis`, both shaped by `curve`. If attack and release exceed the duration the client scales them down.

Axes: positive yaw turns right, positive pitch looks down, positive roll tilts the camera to the right. Position axes are in `space`: `CAMERA` is right / up / forward relative to the view, `WORLD` is +X east / +Y up / +Z south. For `SHAKE` every axis value is a peak-to-peak swing and its sign is ignored; for `OFFSET` it is the offset reached at the peak and the sign is the direction.

The compact constructor clamps values to the absolute ranges: angles `±180`, positions `±16` blocks, duration `50..600000` ms, attack and release `0..600000` ms, frequency `0.1..60` Hz. NaN axis values or frequency and an id that is not `[a-z0-9_.-]{0,64}` throw `IllegalArgumentException`. An effect with a non-empty `id` replaces the active effect with the same id on the client; an empty id is anonymous.

`EffectResult`: `SUCCESS` (packet sent), `NO_MOD` (nothing sent), `CANCELLED` (another plugin cancelled the event).

Events: `PlayerCameraEffectEvent` (cancellable, main thread) is called before an effect is sent to a player who has the mod. A handler may cancel it or replace the effect with `setEffect`. Server limits are applied after the event, so a handler cannot exceed them. Stop requests do not fire an event.

## Protocol
| Channel | Direction | Protocol | Format |
|---|---|---|---|
| `dvmn2:cm_effect` | S2C | 2 | `EffectPayloads` Javadoc |
| `dvmn2:cm_stop` | S2C | 2 | `EffectPayloads` Javadoc |

Compatibility: the first field of every packet is the protocol `VarInt`. The client ignores packets with another protocol version. Any format change increases `EffectPayloads.PROTOCOL` and the MAJOR version of both projects. The plugin never receives data from the mod. The wire value of every enum is its ordinal, so constants MUST NOT be reordered. Protocol 2 replaced `dvmn2:cm_shake` and `dvmn2:cm_shake_stop` of protocol 1, which are no longer sent.

## Data and files
`config.yml` only (no versioning, no migration). The plugin stores no other data.

## Conventions and constraints
- The mod is detected through `Player#getListeningPluginChannels()`: the mod registers its receivers, so the client announces the channel. Nothing is ever sent to a player without it. A player who has just joined may be reported as `NO_MOD` for a moment.
- Server limits are applied in `CameraEffectDispatcher.limit`, so commands and the API are limited the same way. Larger requests are reduced silently. Attack and release are not limited by the plugin; the client fits them into the duration.
- The command root is `/cameramanager` with the alias `/camera`. The client mod uses a different root (`/cameraclient`) because Fabric would otherwise swallow the server subcommands.
- Optional trailing arguments are built by `ArgumentChain`: the handler receives how many arguments of the chain were given, counted from the first.
- `Wire` contains only writers: the plugin never reads mod packets.
- Command times are seconds; internally and on the wire they are milliseconds.
- `move` and `tilt` use the configured default duration, attack, release and curve unless the command gives a duration.
- Roll direction depends on Minecraft's camera convention and is set by one constant in the mod's camera hook; if roll tilts the wrong way in game, flip that constant in the mod, not in the plugin.

## License
All rights reserved.
