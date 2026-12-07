package net.dvmn2.cameramanagerplugin;

import net.dvmn2.cameramanagerplugin.api.CameraEffect;
import net.dvmn2.cameramanagerplugin.api.CameraManagerApi;
import net.dvmn2.cameramanagerplugin.api.EffectResult;
import org.bukkit.entity.Player;

/** {@link CameraManagerApi} implementation delegating to {@link CameraEffectDispatcher}. Main thread only. */
final class CameraManagerApiImpl implements CameraManagerApi {

    private static final String NO_ID = "";

    private final CameraEffectDispatcher dispatcher;

    CameraManagerApiImpl(CameraEffectDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Override
    public boolean hasMod(Player player) {
        return dispatcher.hasMod(player);
    }

    @Override
    public EffectResult play(Player player, CameraEffect effect) {
        return dispatcher.play(player, effect);
    }

    @Override
    public EffectResult stop(Player player, String id) {
        if (id.isEmpty()) {
            throw new IllegalArgumentException("id must not be empty; use stopAll");
        }
        return dispatcher.stop(player, id);
    }

    @Override
    public EffectResult stopAll(Player player) {
        return dispatcher.stop(player, NO_ID);
    }
}
