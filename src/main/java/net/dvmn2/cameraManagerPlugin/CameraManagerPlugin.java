package net.dvmn2.cameramanagerplugin;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.dvmn2.cameramanagerplugin.api.CameraManagerApi;
import net.dvmn2.cameramanagerplugin.command.CameraManagerCommand;
import net.dvmn2.cameramanagerplugin.util.EffectPayloads;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** Composition root of the CameraManager server plugin: builds objects, registers them, stops them. */
public final class CameraManagerPlugin extends JavaPlugin {

    private static final List<String> COMMAND_ALIASES = List.of("camera");

    private volatile CameraManagerSettings settings;
    private CameraEffectDispatcher dispatcher;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();

        dispatcher = new CameraEffectDispatcher(this, () -> settings);
        dispatcher.start();

        CameraManagerCommand command = new CameraManagerCommand(this, dispatcher, () -> settings);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(command.build(), "Control player camera effects", COMMAND_ALIASES));

        getServer().getServicesManager().register(CameraManagerApi.class,
                new CameraManagerApiImpl(dispatcher), this, ServicePriority.Normal);

        getLogger().info("Enabled; language: " + settings.language() + ", protocol: " + EffectPayloads.PROTOCOL + ".");
    }

    @Override
    public void onDisable() {
        if (dispatcher != null) {
            dispatcher.shutdown();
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
