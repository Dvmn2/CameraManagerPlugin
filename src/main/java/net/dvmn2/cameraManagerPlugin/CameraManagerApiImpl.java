package net.dvmn2.cameramanagerplugin;

import net.dvmn2.cameramanagerplugin.api.CameraManagerApi;
import net.dvmn2.cameramanagerplugin.api.ShakeParams;
import net.dvmn2.cameramanagerplugin.api.ShakeResult;
import org.bukkit.entity.Player;

/** {@link CameraManagerApi} implementation delegating to {@link ShakeManager}. Main server thread only. */
final class CameraManagerApiImpl implements CameraManagerApi {

    private final ShakeManager shakeManager;

    CameraManagerApiImpl(ShakeManager shakeManager) {
        this.shakeManager = shakeManager;
    }

    @Override
    public boolean hasMod(Player player) {
        return shakeManager.hasMod(player);
    }

    @Override
    public ShakeResult shake(Player player, ShakeParams params) {
        return shakeManager.shake(player, params);
    }

    @Override
    public ShakeResult stop(Player player) {
        return shakeManager.stop(player);
    }
}
