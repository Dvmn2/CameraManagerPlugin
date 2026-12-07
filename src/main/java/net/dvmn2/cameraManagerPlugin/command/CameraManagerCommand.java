package net.dvmn2.cameramanagerplugin.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.dvmn2.cameramanagerplugin.CameraEffectDispatcher;
import net.dvmn2.cameramanagerplugin.CameraManagerPlugin;
import net.dvmn2.cameramanagerplugin.CameraManagerSettings;
import net.dvmn2.cameramanagerplugin.Lang;
import net.dvmn2.cameramanagerplugin.Permissions;
import net.dvmn2.cameramanagerplugin.api.CameraEffect;
import net.dvmn2.cameramanagerplugin.api.EffectResult;
import net.dvmn2.cameramanagerplugin.api.Space;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The {@code /cameramanager} command tree (alias {@code /camera}).
 * <pre>
 * /cameramanager reload
 * /cameramanager shake [targets [angle [position [duration [frequency [id]]]]]]
 * /cameramanager move camera|world &lt;targets&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt; [duration [id]]
 * /cameramanager tilt &lt;targets&gt; &lt;yaw&gt; &lt;pitch&gt; &lt;roll&gt; [duration [id]]
 * /cameramanager stop [targets [id]]
 * </pre>
 * Angles are in degrees, positions in blocks, duration in seconds, frequency in hertz. Omitted values of
 * {@code shake} come from config.yml. Without targets {@code shake} and {@code stop} affect their executor.
 */
public final class CameraManagerCommand {

    private static final String ARG_TARGETS = "targets";
    private static final String ARG_ANGLE = "angle";
    private static final String ARG_POSITION = "position";
    private static final String ARG_DURATION = "duration";
    private static final String ARG_FREQUENCY = "frequency";
    private static final String ARG_ID = "id";
    private static final String ARG_X = "x";
    private static final String ARG_Y = "y";
    private static final String ARG_Z = "z";
    private static final String ARG_YAW = "yaw";
    private static final String ARG_PITCH = "pitch";
    private static final String ARG_ROLL = "roll";
    private static final String PLACEHOLDER_PLAYERS = "players";
    private static final String NAME_SEPARATOR = ", ";
    private static final String NO_ID = "";

    private static final float MILLIS_PER_SECOND = 1000f;
    private static final float MIN_DURATION_SECONDS = CameraEffect.MIN_DURATION_MILLIS / MILLIS_PER_SECOND;

    /** Chain positions (count of given nodes) of the optional tail of {@code move} and {@code tilt}. */
    private static final int OFFSET_DURATION_GIVEN = 5;
    private static final int OFFSET_ID_GIVEN = 6;

    private final CameraManagerPlugin plugin;
    private final CameraEffectDispatcher dispatcher;
    private final Supplier<CameraManagerSettings> settings;

    public CameraManagerCommand(CameraManagerPlugin plugin, CameraEffectDispatcher dispatcher,
                                Supplier<CameraManagerSettings> settings) {
        this.plugin = plugin;
        this.dispatcher = dispatcher;
        this.settings = settings;
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("cameramanager")
                .requires(src -> has(src, Permissions.SHAKE) || has(src, Permissions.MOVE)
                        || has(src, Permissions.STOP) || has(src, Permissions.RELOAD))
                .then(Commands.literal("reload")
                        .requires(src -> has(src, Permissions.RELOAD))
                        .executes(this::reload))
                .then(buildShake())
                .then(buildMove())
                .then(buildTilt())
                .then(buildStop())
                .build();
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildShake() {
        return Commands.literal("shake")
                .requires(src -> has(src, Permissions.SHAKE))
                .executes(ctx -> shake(ctx, 0))
                .then(ArgumentChain.build(List.of(
                        Commands.argument(ARG_TARGETS, ArgumentTypes.players()),
                        Commands.argument(ARG_ANGLE, FloatArgumentType.floatArg(0f)),
                        Commands.argument(ARG_POSITION, FloatArgumentType.floatArg(0f)),
                        Commands.argument(ARG_DURATION, FloatArgumentType.floatArg(MIN_DURATION_SECONDS)),
                        Commands.argument(ARG_FREQUENCY, FloatArgumentType.floatArg(
                                CameraEffect.MIN_FREQUENCY_HZ, CameraEffect.MAX_FREQUENCY_HZ)),
                        Commands.argument(ARG_ID, StringArgumentType.word())), 0, this::shake));
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildMove() {
        return Commands.literal("move")
                .requires(src -> has(src, Permissions.MOVE))
                .then(buildMoveIn("camera", Space.CAMERA))
                .then(buildMoveIn("world", Space.WORLD));
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildMoveIn(String literal, Space space) {
        float max = CameraEffect.MAX_POSITION_BLOCKS;
        return Commands.literal(literal)
                .then(ArgumentChain.build(List.of(
                        Commands.argument(ARG_TARGETS, ArgumentTypes.players()),
                        Commands.argument(ARG_X, FloatArgumentType.floatArg(-max, max)),
                        Commands.argument(ARG_Y, FloatArgumentType.floatArg(-max, max)),
                        Commands.argument(ARG_Z, FloatArgumentType.floatArg(-max, max)),
                        Commands.argument(ARG_DURATION, FloatArgumentType.floatArg(MIN_DURATION_SECONDS)),
                        Commands.argument(ARG_ID, StringArgumentType.word())),
                        4, (ctx, given) -> move(ctx, given, space)));
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildTilt() {
        float max = CameraEffect.MAX_ANGLE_DEGREES;
        return Commands.literal("tilt")
                .requires(src -> has(src, Permissions.MOVE))
                .then(ArgumentChain.build(List.of(
                        Commands.argument(ARG_TARGETS, ArgumentTypes.players()),
                        Commands.argument(ARG_YAW, FloatArgumentType.floatArg(-max, max)),
                        Commands.argument(ARG_PITCH, FloatArgumentType.floatArg(-max, max)),
                        Commands.argument(ARG_ROLL, FloatArgumentType.floatArg(-max, max)),
                        Commands.argument(ARG_DURATION, FloatArgumentType.floatArg(MIN_DURATION_SECONDS)),
                        Commands.argument(ARG_ID, StringArgumentType.word())), 4, this::tilt));
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildStop() {
        return Commands.literal("stop")
                .requires(src -> has(src, Permissions.STOP))
                .executes(ctx -> stop(ctx, 0))
                .then(ArgumentChain.build(List.of(
                        Commands.argument(ARG_TARGETS, ArgumentTypes.players()),
                        Commands.argument(ARG_ID, StringArgumentType.word())), 0, this::stop));
    }

    private int reload(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        plugin.reloadAll();
        sender.sendMessage(Lang.get(Lang.Key.RELOADED, sender));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Handles {@code shake}.
     *
     * @param given how many of targets, angle, position, duration, frequency, id were given, in that order
     */
    private int shake(CommandContext<CommandSourceStack> ctx, int given) {
        CameraManagerSettings.Defaults defaults = settings.get().defaults();
        CameraEffect effect = timed(CameraEffect.shake(
                        defaults.angleDegrees(), defaults.positionBlocks(), defaults.durationMillis()))
                .withFrequencyHz(defaults.frequencyHz());
        if (given >= 2) {
            float angle = ctx.getArgument(ARG_ANGLE, Float.class);
            effect = effect.withRotation(angle, angle, 0f);
        }
        if (given >= 3) {
            float position = ctx.getArgument(ARG_POSITION, Float.class);
            effect = effect.withPosition(position, position, 0f);
        }
        if (given >= 4) {
            effect = effect.withDurationMillis(readDurationMillis(ctx));
        }
        if (given >= 5) {
            effect = effect.withFrequencyHz(ctx.getArgument(ARG_FREQUENCY, Float.class));
        }
        if (given >= 6) {
            effect = withId(ctx, effect);
            if (effect == null) {
                return 0;
            }
        }
        return play(ctx, given >= 1, effect);
    }

    /** Handles {@code move}; the chain is targets, x, y, z, duration, id. */
    private int move(CommandContext<CommandSourceStack> ctx, int given, Space space) {
        CameraEffect effect = timed(CameraEffect.offset().withSpace(space).withPosition(
                ctx.getArgument(ARG_X, Float.class),
                ctx.getArgument(ARG_Y, Float.class),
                ctx.getArgument(ARG_Z, Float.class)));
        return playOffset(ctx, given, effect);
    }

    /** Handles {@code tilt}; the chain is targets, yaw, pitch, roll, duration, id. */
    private int tilt(CommandContext<CommandSourceStack> ctx, int given) {
        CameraEffect effect = timed(CameraEffect.offset().withRotation(
                ctx.getArgument(ARG_YAW, Float.class),
                ctx.getArgument(ARG_PITCH, Float.class),
                ctx.getArgument(ARG_ROLL, Float.class)));
        return playOffset(ctx, given, effect);
    }

    private int playOffset(CommandContext<CommandSourceStack> ctx, int given, CameraEffect effect) {
        CameraEffect result = effect;
        if (given >= OFFSET_DURATION_GIVEN) {
            result = result.withDurationMillis(readDurationMillis(ctx));
        }
        if (given >= OFFSET_ID_GIVEN) {
            result = withId(ctx, result);
            if (result == null) {
                return 0;
            }
        }
        return play(ctx, true, result);
    }

    /**
     * Handles {@code stop}.
     *
     * @param given how many of targets, id were given, in that order
     */
    private int stop(CommandContext<CommandSourceStack> ctx, int given) {
        String id = NO_ID;
        if (given >= 2) {
            id = ctx.getArgument(ARG_ID, String.class);
            if (!CameraEffect.isValidId(id)) {
                CommandSender sender = ctx.getSource().getSender();
                sender.sendMessage(Lang.get(Lang.Key.INVALID_ID, sender));
                return 0;
            }
        }
        List<Player> targets = resolveTargets(ctx, given >= 1);
        if (targets.isEmpty()) {
            return 0;
        }
        String effectId = id;
        return deliver(ctx.getSource().getSender(), targets,
                target -> dispatcher.stop(target, effectId), Lang.Key.EFFECT_STOPPED);
    }

    private int play(CommandContext<CommandSourceStack> ctx, boolean explicitTargets, CameraEffect effect) {
        List<Player> targets = resolveTargets(ctx, explicitTargets);
        if (targets.isEmpty()) {
            return 0;
        }
        return deliver(ctx.getSource().getSender(), targets,
                target -> dispatcher.play(target, effect), Lang.Key.EFFECT_SENT);
    }

    /** Applies the configured attack, release, duration-independent timing and curve to the effect. */
    private CameraEffect timed(CameraEffect effect) {
        CameraManagerSettings.Defaults defaults = settings.get().defaults();
        return effect
                .withDurationMillis(defaults.durationMillis())
                .withAttackMillis(defaults.attackMillis())
                .withReleaseMillis(defaults.releaseMillis())
                .withCurve(defaults.curve());
    }

    private static int readDurationMillis(CommandContext<CommandSourceStack> ctx) {
        return Math.round(ctx.getArgument(ARG_DURATION, Float.class) * MILLIS_PER_SECOND);
    }

    /** Returns the effect with the id from the command, or null (after telling the sender) if it is invalid. */
    private static @Nullable CameraEffect withId(CommandContext<CommandSourceStack> ctx, CameraEffect effect) {
        String id = ctx.getArgument(ARG_ID, String.class);
        if (!CameraEffect.isValidId(id)) {
            CommandSender sender = ctx.getSource().getSender();
            sender.sendMessage(Lang.get(Lang.Key.INVALID_ID, sender));
            return null;
        }
        return effect.withId(id);
    }

    private static boolean has(CommandSourceStack source, String permission) {
        return source.getSender().hasPermission(permission);
    }

    private List<Player> resolveTargets(CommandContext<CommandSourceStack> ctx, boolean explicitTargets) {
        CommandSender sender = ctx.getSource().getSender();
        if (!explicitTargets) {
            if (ctx.getSource().getExecutor() instanceof Player player) {
                return List.of(player);
            }
            sender.sendMessage(Lang.get(Lang.Key.SPECIFY_TARGETS, sender));
            return List.of();
        }
        try {
            List<Player> targets = ctx.getArgument(ARG_TARGETS, PlayerSelectorArgumentResolver.class)
                    .resolve(ctx.getSource());
            if (targets.isEmpty()) {
                sender.sendMessage(Lang.get(Lang.Key.PLAYER_NOT_FOUND, sender));
            }
            return targets;
        } catch (CommandSyntaxException ex) {
            sender.sendMessage(Lang.get(Lang.Key.PLAYER_NOT_FOUND, sender));
            return List.of();
        }
    }

    /** Applies the action to every target, reports the outcome and returns the number of reached players. */
    private static int deliver(CommandSender sender, List<Player> targets,
                               Function<Player, EffectResult> action, Lang.Key successKey) {
        List<String> reached = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        List<String> cancelled = new ArrayList<>();
        for (Player target : targets) {
            switch (action.apply(target)) {
                case SUCCESS -> reached.add(target.getName());
                case NO_MOD -> skipped.add(target.getName());
                case CANCELLED -> cancelled.add(target.getName());
            }
        }
        report(sender, successKey, reached);
        report(sender, Lang.Key.NO_MOD, skipped);
        report(sender, Lang.Key.CANCELLED, cancelled);
        return reached.size();
    }

    private static void report(CommandSender sender, Lang.Key key, List<String> names) {
        if (!names.isEmpty()) {
            sender.sendMessage(Lang.get(key, sender,
                    Placeholder.unparsed(PLACEHOLDER_PLAYERS, String.join(NAME_SEPARATOR, names))));
        }
    }
}
