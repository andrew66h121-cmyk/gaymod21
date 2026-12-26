package com.cuerpos;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = CuerposMod.MODID)
public final class BodyCommands {
    private BodyCommands() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pene")
            .executes(ctx -> show(ctx.getSource().getPlayerOrException()))
            .then(Commands.argument("tamano", IntegerArgumentType.integer(BodyState.SIZE_MIN, BodyState.SIZE_MAX))
                .executes(ctx -> set(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "tamano")))));
        event.getDispatcher().register(Commands.literal("gym")
            .executes(ctx -> gym(ctx.getSource().getPlayerOrException())));
    }

    private static int show(ServerPlayer player) {
        int size = BodyState.size(player);
        if (size == 0) {
            player.sendSystemMessage(Component.translatable("command.cuerpos.pene.random"));
        } else {
            player.sendSystemMessage(Component.translatable("command.cuerpos.pene.current", size));
        }
        return size;
    }

    private static int set(ServerPlayer player, int size) {
        BodyState.setSize(player, size);
        BodyEvents.sync(player);
        player.sendSystemMessage(Component.translatable("command.cuerpos.pene.set", size));
        return size;
    }

    private static int gym(ServerPlayer player) {
        int stage = BodyState.stage(player);
        player.sendSystemMessage(Component.translatable(
            "command.cuerpos.gym",
            Component.translatable("gym.cuerpos.stage." + stage),
            String.format("%.1f", BodyState.level(player))
        ));
        return stage;
    }
}
