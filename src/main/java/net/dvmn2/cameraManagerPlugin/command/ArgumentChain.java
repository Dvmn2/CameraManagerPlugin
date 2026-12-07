package net.dvmn2.cameramanagerplugin.command;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import java.util.List;

/** Builds a chain of Brigadier argument nodes in which every node after the required ones is optional. */
final class ArgumentChain {

    /** Command body; {@code given} is how many nodes of the chain were present, counted from the first. */
    @FunctionalInterface
    interface Handler {
        int run(CommandContext<CommandSourceStack> ctx, int given);
    }

    private ArgumentChain() {
    }

    /**
     * Links the nodes one inside another and attaches the handler to every node that may end the command.
     *
     * @param nodes    argument nodes in the order they are typed, not empty
     * @param required how many leading nodes are mandatory, 0..nodes.size()
     * @param handler  command body
     * @return the first node of the chain
     */
    static ArgumentBuilder<CommandSourceStack, ?> build(List<ArgumentBuilder<CommandSourceStack, ?>> nodes,
                                                        int required, Handler handler) {
        ArgumentBuilder<CommandSourceStack, ?> next = null;
        for (int index = nodes.size() - 1; index >= 0; index--) {
            ArgumentBuilder<CommandSourceStack, ?> node = nodes.get(index);
            int given = index + 1;
            if (given >= required) {
                node.executes(ctx -> handler.run(ctx, given));
            }
            if (next != null) {
                node.then(next);
            }
            next = node;
        }
        return next;
    }
}
