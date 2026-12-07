package net.dvmn2.cameramanagerplugin.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

import java.util.Objects;

/**
 * Called on the main thread before a camera effect is sent to a player with the mod.
 *
 * <p>Handlers may cancel the event or replace the effect. The server limits from config.yml are applied to the
 * final effect after the event, so a handler cannot exceed them.
 */
public final class PlayerCameraEffectEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private CameraEffect effect;
    private boolean cancelled;

    public PlayerCameraEffectEvent(Player player, CameraEffect effect) {
        super(player);
        this.effect = Objects.requireNonNull(effect, "effect");
    }

    /** Returns the effect that is about to be sent. */
    public CameraEffect getEffect() {
        return effect;
    }

    /**
     * Replaces the effect that is about to be sent.
     *
     * @param effect the new effect, not null
     */
    public void setEffect(CameraEffect effect) {
        this.effect = Objects.requireNonNull(effect, "effect");
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
