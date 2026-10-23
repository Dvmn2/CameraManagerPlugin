package net.dvmn2.cameramanagerplugin;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.dvmn2.cameramanagerplugin.api.CameraManagerApi;
import net.dvmn2.cameramanagerplugin.command.CameraManagerCommand;
import net.dvmn2.cameramanagerplugin.util.ShakePayloads;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** Composition root of the CameraManager server plugin: builds objects, registers them, stops them. */
public final class CameraManagerPlugin extends JavaPlugin {

    private static final List<String> COMMAND_ALIASES = List.of("camera");

    private volatile CameraManagerSettings settings;
    private ShakeManager shakeManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();

        shakeManager = new ShakeManager(this, () -> settings);
        shakeManager.start();

        CameraManagerCommand command = new CameraManagerCommand(this, shakeManager, () -> settings);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(command.build(), "Control player camera effects", COMMAND_ALIASES));

        getServer().getServicesManager().register(CameraManagerApi.class,
                new CameraManagerApiImpl(shakeManager), this, ServicePriority.Normal);

        getLogger().info("Enabled; language: " + settings.language() + ", protocol: " + ShakePayloads.PROTOCOL + ".");
    }

    @Override
    public void onDisable() {
        if (shakeManager != null) {
            shakeManager.shutdown();
        }
    }

    /** Re-reads config.yml and rebuilds everything derived from it. */
    public void reloadAll() {
        reloadConfig();
        reloadSettings();
    }

    private void reloadSettings() {
        settings = CameraManagerSettings.parse(getConfig(), getLogger());
        Lang.setLanguage(settings.language());
    }
}
