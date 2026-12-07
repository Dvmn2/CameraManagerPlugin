package net.dvmn2.cameramanagerplugin.api;

import org.bukkit.entity.Player;

/**
 * API for other plugins. Obtain with:
 * <pre>
 * CameraManagerApi api = Bukkit.getServicesManager().load(CameraManagerApi.class);
 * </pre>
 * All methods MUST be called from the server main thread. Effects are reduced to the limits from the server
 * config.yml before they are sent, and the player's own client settings can weaken them further.
 */
public interface CameraManagerApi {

    /** Returns true if the player has the CameraManager client mod installed. */
    boolean hasMod(Player player);

    /**
     * Plays a camera effect for the player. Fires {@link PlayerCameraEffectEvent} first.
     *
     * <p>An effect with a non-empty {@link CameraEffect#id()} replaces the active effect of the same id.
     *
     * @param player target player
     * @param effect effect to play
     * @return {@link EffectResult#SUCCESS} if sent, {@link EffectResult#NO_MOD} if the player has no mod,
     *         {@link EffectResult#CANCELLED} if another plugin cancelled the event
     */
    EffectResult play(Player player, CameraEffect effect);

    /**
     * Stops the active effect with the given id.
     *
     * @param player target player
     * @param id     effect id; must satisfy {@link CameraEffect#isValidId(String)} and not be empty
     * @return {@link EffectResult#SUCCESS} if sent, {@link EffectResult#NO_MOD} if the player has no mod
     * @throws IllegalArgumentException if {@code id} is empty or invalid
     */
    EffectResult stop(Player player, String id);

    /**
     * Stops all active camera effects of the player.
     *
     * @param player target player
     * @return {@link EffectResult#SUCCESS} if sent, {@link EffectResult#NO_MOD} if the player has no mod
     */
    EffectResult stopAll(Player player);
}
