package net.dvmn2.cameramanagerplugin;

import net.dvmn2.cameramanagerplugin.api.ShakeParams;
import net.dvmn2.cameramanagerplugin.api.ShakeResult;
import net.dvmn2.cameramanagerplugin.util.ShakePayloads;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Sends camera shake packets to players that have the client mod.
 *
 * <p>Owns the outgoing plugin channels. Holds no per-player state: the mod is detected through the channels the
 * client registered. Main server thread only.
 */
public final class ShakeManager {

    private static final float MILLIS_PER_SECOND = 1000f;

    private final Plugin plugin;
    private final Supplier<CameraManagerSettings> settings;

    public ShakeManager(Plugin plugin, Supplier<CameraManagerSettings> settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    /** Registers the outgoing channels. */
    public void start() {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, ShakePayloads.CHANNEL_SHAKE);
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, ShakePayloads.CHANNEL_SHAKE_STOP);
    }

    /** Unregisters the outgoing channels. */
    public void shutdown() {
        plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin);
    }

    /** Returns true if the player's client registered the shake channel, i.e. has the mod. */
    public boolean hasMod(Player player) {
        return player.getListeningPluginChannels().contains(ShakePayloads.CHANNEL_SHAKE);
    }

    /**
     * Starts a shake after reducing the parameters to the limits from config.yml.
     *
     * @return {@link ShakeResult#SUCCESS} if sent, {@link ShakeResult#NO_MOD} if the player has no mod
     */
    public ShakeResult shake(Player player, ShakeParams params) {
        Objects.requireNonNull(params, "params");
        if (!hasMod(player)) {
            return ShakeResult.NO_MOD;
        }
        player.sendPluginMessage(plugin, ShakePayloads.CHANNEL_SHAKE, ShakePayloads.encodeShake(limit(params)));
        return ShakeResult.SUCCESS;
    }

    /**
     * Stops all active shakes of the player.
     *
     * @return {@link ShakeResult#SUCCESS} if sent, {@link ShakeResult#NO_MOD} if the player has no mod
     */
    public ShakeResult stop(Player player) {
        if (!hasMod(player)) {
            return ShakeResult.NO_MOD;
        }
        player.sendPluginMessage(plugin, ShakePayloads.CHANNEL_SHAKE_STOP, ShakePayloads.encodeStop());
        return ShakeResult.SUCCESS;
    }

    private ShakeParams limit(ShakeParams params) {
        ShakeParams max = settings.get().maximum();
        return new ShakeParams(
                Math.min(params.angleDegrees(), max.angleDegrees()),
                Math.min(params.positionBlocks(), max.positionBlocks()),
                Math.min(params.durationMillis(), max.durationMillis()));
    }
}
