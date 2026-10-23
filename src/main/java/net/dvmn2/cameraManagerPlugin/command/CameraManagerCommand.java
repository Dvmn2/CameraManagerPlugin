package net.dvmn2.cameramanagerplugin.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.dvmn2.cameramanagerplugin.CameraManagerPlugin;
import net.dvmn2.cameramanagerplugin.CameraManagerSettings;
import net.dvmn2.cameramanagerplugin.Lang;
import net.dvmn2.cameramanagerplugin.Permissions;
import net.dvmn2.cameramanagerplugin.ShakeManager;
import net.dvmn2.cameramanagerplugin.api.ShakeParams;
import net.dvmn2.cameramanagerplugin.api.ShakeResult;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The {@code /cameramanager} command tree (alias {@code /camera}).
 * <pre>
 * /cameramanager reload
 * /cameramanager shake add [targets] [angle] [position] [duration]
 * /cameramanager shake stop [targets]
 * </pre>
 * Angle is in degrees, position in blocks, duration in seconds. Omitted values come from config.yml. Without
 * targets the command affects its executor.
 */
public final class CameraManagerCommand {

    private static final String ARG_TARGETS = "targets";
    private static final String ARG_ANGLE = "angle";
    private static final String ARG_POSITION = "position";
    private static final String ARG_DURATION = "duration";
    private static final String PLACEHOLDER_PLAYERS = "players";
    private static final String NAME_SEPARATOR = ", ";

    private static final float MILLIS_PER_SECOND = 1000f;
    private static final float MIN_DURATION_SECONDS = ShakeParams.MIN_DURATION_MILLIS / MILLIS_PER_SECOND;

    private final CameraManagerPlugin plugin;
    private final ShakeManager shakeManager;
    private final Supplier<CameraManagerSettings> settings;

    public CameraManagerCommand(CameraManagerPlugin plugin, ShakeManager shakeManager,
                                Supplier<CameraManagerSettings> settings) {
        this.plugin = plugin;
        this.shakeManager = shakeManager;
        this.settings = settings;
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("cameramanager")
                .requires(src -> src.getSender().hasPermission(Permissions.SHAKE)
                        || src.getSender().hasPermission(Permissions.RELOAD))
                .then(Commands.literal("reload")
                        .requires(src -> src.getSender().hasPermission(Permissions.RELOAD))
                        .executes(this::reload))
                .then(buildShake())
                .build();
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildShake() {
        return Commands.literal("shake")
                .requires(src -> src.getSender().hasPermission(Permissions.SHAKE))
                .then(buildShakeAdd())
                .then(Commands.literal("stop")
                        .executes(ctx -> stop(ctx, false))
                        .then(Commands.argument(ARG_TARGETS, ArgumentTypes.players())
                                .executes(ctx -> stop(ctx, true))));
    }

    private ArgumentBuilder<CommandSourceStack, ?> buildShakeAdd() {
        return Commands.literal("add")
                .executes(ctx -> add(ctx, false, 0))
                .then(Commands.argument(ARG_TARGETS, ArgumentTypes.players())
                        .executes(ctx -> add(ctx, true, 0))
                        .then(Commands.argument(ARG_ANGLE, FloatArgumentType.floatArg(0f))
                                .executes(ctx -> add(ctx, true, 1))
                                .then(Commands.argument(ARG_POSITION, FloatArgumentType.floatArg(0f))
                                        .executes(ctx -> add(ctx, true, 2))
                                        .then(Commands.argument(ARG_DURATION,
                                                        FloatArgumentType.floatArg(MIN_DURATION_SECONDS))
                                                .executes(ctx -> add(ctx, true, 3))))));
    }

    private int reload(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        plugin.reloadAll();
        sender.sendMessage(Lang.get(Lang.Key.RELOADED, sender));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Handles {@code shake add}.
     *
     * @param explicitTargets whether the targets argument was given
     * @param numericArgs     how many of angle, position, duration were given (they are given in that order)
     */
    private int add(CommandContext<CommandSourceStack> ctx, boolean explicitTargets, int numericArgs) {
        List<Player> targets = resolveTargets(ctx, explicitTargets);
        if (targets.isEmpty()) {
            return 0;
        }
        ShakeParams params = readParams(ctx, numericArgs);
        return deliver(ctx.getSource().getSender(), targets,
                target -> shakeManager.shake(target, params), Lang.Key.SHAKE_SENT);
    }

    private int stop(CommandContext<CommandSourceStack> ctx, boolean explicitTargets) {
        List<Player> targets = resolveTargets(ctx, explicitTargets);
        if (targets.isEmpty()) {
            return 0;
        }
        return deliver(ctx.getSource().getSender(), targets, shakeManager::stop, Lang.Key.SHAKE_STOPPED);
    }

    private ShakeParams readParams(CommandContext<CommandSourceStack> ctx, int numericArgs) {
        ShakeParams params = settings.get().defaults();
        if (numericArgs >= 1) {
            params = params.withAngleDegrees(ctx.getArgument(ARG_ANGLE, Float.class));
        }
        if (numericArgs >= 2) {
            params = params.withPositionBlocks(ctx.getArgument(ARG_POSITION, Float.class));
        }
        if (numericArgs >= 3) {
            params = params.withDurationMillis(
                    Math.round(ctx.getArgument(ARG_DURATION, Float.class) * MILLIS_PER_SECOND));
        }
        return params;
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
                               Function<Player, ShakeResult> action, Lang.Key successKey) {
        List<String> reached = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Player target : targets) {
            switch (action.apply(target)) {
                case SUCCESS -> reached.add(target.getName());
                case NO_MOD -> skipped.add(target.getName());
            }
        }
        if (!reached.isEmpty()) {
            sender.sendMessage(Lang.get(successKey, sender,
                    Placeholder.unparsed(PLACEHOLDER_PLAYERS, String.join(NAME_SEPARATOR, reached))));
        }
        if (!skipped.isEmpty()) {
            sender.sendMessage(Lang.get(Lang.Key.NO_MOD, sender,
                    Placeholder.unparsed(PLACEHOLDER_PLAYERS, String.join(NAME_SEPARATOR, skipped))));
        }
        return reached.size();
    }
}
