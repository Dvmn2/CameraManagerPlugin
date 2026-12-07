package net.dvmn2.cameramanagerplugin;

import net.dvmn2.cameramanagerplugin.api.CameraEffect;
import net.dvmn2.cameramanagerplugin.api.EffectResult;
import net.dvmn2.cameramanagerplugin.api.PlayerCameraEffectEvent;
import net.dvmn2.cameramanagerplugin.util.EffectPayloads;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Sends camera effects to clients: detects the mod, fires the event, applies the server limits and writes the
 * plugin messages. Holds no state of its own. Main server thread only.
 */
public final class CameraEffectDispatcher {

    private final CameraManagerPlugin plugin;
    private final Supplier<CameraManagerSettings> settings;

    public CameraEffectDispatcher(CameraManagerPlugin plugin, Supplier<CameraManagerSettings> settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    /** Registers the outgoing plugin channels. */
    public void start() {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, EffectPayloads.CHANNEL_EFFECT);
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, EffectPayloads.CHANNEL_STOP);
    }

    /** Unregisters the outgoing plugin channels. */
    public void shutdown() {
        plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin);
    }

    /** Returns true if the player's client announced the effect channel, i.e. has the mod. */
    public boolean hasMod(Player player) {
        return player.getListeningPluginChannels().contains(EffectPayloads.CHANNEL_EFFECT);
    }

    /** Plays the effect for the player; see {@link net.dvmn2.cameramanagerplugin.api.CameraManagerApi#play}. */
    public EffectResult play(Player player, CameraEffect effect) {
        Objects.requireNonNull(effect, "effect");
        if (!hasMod(player)) {
            return EffectResult.NO_MOD;
        }
        PlayerCameraEffectEvent event = new PlayerCameraEffectEvent(player, effect);
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return EffectResult.CANCELLED;
        }
        player.sendPluginMessage(plugin, EffectPayloads.CHANNEL_EFFECT,
                EffectPayloads.encodeEffect(limit(event.getEffect())));
        return EffectResult.SUCCESS;
    }

    /** Stops the effect with the given id, or all effects if the id is empty. */
    public EffectResult stop(Player player, String id) {
        Objects.requireNonNull(id, "id");
        if (!CameraEffect.isValidId(id)) {
            throw new IllegalArgumentException("Invalid effect id: " + id);
        }
        if (!hasMod(player)) {
            return EffectResult.NO_MOD;
        }
        player.sendPluginMessage(plugin, EffectPayloads.CHANNEL_STOP, EffectPayloads.encodeStop(id));
        return EffectResult.SUCCESS;
    }

    /** Reduces every value of the effect to the configured limits. */
    private CameraEffect limit(CameraEffect effect) {
        CameraManagerSettings.Limits limits = settings.get().limits();
        float angle = limits.maxAngleDegrees();
        float position = limits.maxPositionBlocks();
        return new CameraEffect(effect.id(), effect.type(),
                Math.min(effect.durationMillis(), limits.maxDurationMillis()),
                effect.attackMillis(), effect.releaseMillis(), effect.curve(), effect.space(),
                cap(effect.yawDegrees(), angle), cap(effect.pitchDegrees(), angle), cap(effect.rollDegrees(), angle),
                cap(effect.xBlocks(), position), cap(effect.yBlocks(), position), cap(effect.zBlocks(), position),
                Math.min(effect.frequencyHz(), limits.maxFrequencyHz()), effect.noise());
    }

    private static float cap(float value, float max) {
        return Math.clamp(value, -max, max);
    }
}
