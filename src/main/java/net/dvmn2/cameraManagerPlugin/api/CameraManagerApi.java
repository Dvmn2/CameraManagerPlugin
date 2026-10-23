package net.dvmn2.cameramanagerplugin.api;

import org.bukkit.entity.Player;

/**
 * API for other plugins. Obtain with:
 * <pre>
 * CameraManagerApi api = Bukkit.getServicesManager().load(CameraManagerApi.class);
 * </pre>
 * All methods MUST be called from the server main thread. Shake parameters are reduced to the limits from the
 * server config.yml before they are sent.
 */
public interface CameraManagerApi {

    /** Returns true if the player has the CameraManager client mod installed. */
    boolean hasMod(Player player);

    /**
     * Starts a camera shake for the player.
     *
     * @param player target player
     * @param params shake parameters
     * @return {@link ShakeResult#SUCCESS} if the packet was sent, {@link ShakeResult#NO_MOD} if the player has no mod
     */
    ShakeResult shake(Player player, ShakeParams params);

    /**
     * Stops all active camera shakes of the player.
     *
     * @param player target player
     * @return {@link ShakeResult#SUCCESS} if the packet was sent, {@link ShakeResult#NO_MOD} if the player has no mod
     */
    ShakeResult stop(Player player);
}
