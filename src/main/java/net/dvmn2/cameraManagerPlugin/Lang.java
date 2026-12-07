package net.dvmn2.cameramanagerplugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Localisation of all player-visible texts (RU and EN, Adventure MiniMessage).
 *
 * <p>The only static mutable state in the plugin: the configured language. Safe to use from any thread;
 * completeness of both tables is verified when the class is loaded.
 */
public final class Lang {

    /** Keys of all localised messages. */
    public enum Key {
        PLAYER_NOT_FOUND,
        SPECIFY_TARGETS,
        EFFECT_SENT,
        EFFECT_STOPPED,
        NO_MOD,
        CANCELLED,
        INVALID_ID,
        RELOADED
    }

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Map<Key, String> RU = new EnumMap<>(Key.class);
    private static final Map<Key, String> EN = new EnumMap<>(Key.class);

    private static volatile String language = "auto";

    static {
        put(Key.PLAYER_NOT_FOUND,
                "<red>Игрок не найден.",
                "<red>Player not found.");
        put(Key.SPECIFY_TARGETS,
                "<red>Укажите цель: этому отправителю нужно явно задать игроков.",
                "<red>Specify targets: this sender must explicitly provide players.");
        put(Key.EFFECT_SENT,
                "<green>Эффект камеры отправлен: <gray><players></gray>",
                "<green>Camera effect sent to: <gray><players></gray>");
        put(Key.EFFECT_STOPPED,
                "<green>Эффекты камеры остановлены: <gray><players></gray>",
                "<green>Camera effects stopped for: <gray><players></gray>");
        put(Key.NO_MOD,
                "<yellow>Пропущены (не установлен мод CameraManager): <gray><players></gray>",
                "<yellow>Skipped (CameraManager mod not installed): <gray><players></gray>");
        put(Key.CANCELLED,
                "<yellow>Пропущены (отменено другим плагином): <gray><players></gray>",
                "<yellow>Skipped (cancelled by another plugin): <gray><players></gray>");
        put(Key.INVALID_ID,
                "<red>Недопустимый id эффекта: до 64 символов из a-z, 0-9, _, . и -.",
                "<red>Invalid effect id: up to 64 characters of a-z, 0-9, _, . and -.");
        put(Key.RELOADED,
                "<green>Конфигурация перезагружена.",
                "<green>Configuration reloaded.");
        verify();
    }

    private Lang() {
    }

    /** Sets the configured language: "ru", "en" or "auto" (blank and null mean "auto"). */
    public static void setLanguage(String value) {
        language = value == null || value.isBlank() ? "auto" : value.toLowerCase(Locale.ROOT);
    }

    /**
     * Renders a message for the given sender.
     *
     * @param key       message key
     * @param sender    recipient; selects the language when the configured language is "auto"
     * @param resolvers placeholder resolvers; player-supplied data MUST be passed only through them
     * @return the rendered component
     */
    public static Component get(Key key, CommandSender sender, TagResolver... resolvers) {
        return MM.deserialize(table(sender).get(key), resolvers);
    }

    private static void put(Key key, String ru, String en) {
        RU.put(key, ru);
        EN.put(key, en);
    }

    private static void verify() {
        for (Key key : Key.values()) {
            if (!RU.containsKey(key) || !EN.containsKey(key)) {
                throw new IllegalStateException("Missing translation for " + key);
            }
        }
    }

    private static Map<Key, String> table(CommandSender sender) {
        return switch (language) {
            case "ru" -> RU;
            case "en" -> EN;
            default -> sender instanceof Player player
                    && "ru".equalsIgnoreCase(player.locale().getLanguage()) ? RU : EN;
        };
    }
}
