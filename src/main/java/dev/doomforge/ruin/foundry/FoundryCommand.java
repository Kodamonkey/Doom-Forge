package dev.doomforge.ruin.foundry;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.doomforge.ruin.foundry.core.FoundryLayout;
import dev.doomforge.ruin.foundry.core.Room;
import dev.doomforge.ruin.foundry.core.Rooms;
import dev.doomforge.ruin.foundry.core.Side;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /doomforge debug foundry ...}: developer commands, permission level 2. */
final class FoundryCommand {
    private static final int RISE = 20;

    private FoundryCommand() {
    }

    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("doomforge").then(Commands.literal("debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("foundry")
                        .then(Commands.literal("build").then(Commands.argument("seed", LongArgumentType.longArg())
                                .executes(FoundryCommand::build)))
                        .then(Commands.literal("release").executes(FoundryCommand::release)))));
    }

    /** A whole one with its gate where the source stands, over whatever there is. */
    private static int build(CommandContext<CommandSourceStack> context) {
        FoundryLayout layout = FoundryLayout.of(LongArgumentType.getLong(context, "seed"));
        Room entrance = layout.entrance();
        Side gate = Stream.of(Side.values()).filter(side -> Rooms.gateFits(entrance, side, RISE)).findFirst().orElseThrow();
        List<Room> rooms = new ArrayList<>(layout.rooms());
        rooms.set(rooms.indexOf(entrance), entrance.rising(gate, RISE));
        BlockPos at = BlockPos.containing(context.getSource().getPosition());
        RoomBuilder.buildAll(context.getSource().getLevel(), rooms, at.below(RISE), RoomBuilder.Dressing.REAL);
        context.getSource().sendSuccess(() -> Component.literal(rooms.size() + " rooms"), false);
        return rooms.size();
    }

    /** As if the guardian of the hall one stands in had died. */
    private static int release(CommandContext<CommandSourceStack> context) {
        return HallWatch.release(context.getSource().getLevel(), BlockPos.containing(context.getSource().getPosition())) ? 1 : 0;
    }
}
