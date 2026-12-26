package com.cuerpos;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = CuerposMod.MODID)
public final class BodyEvents {
    private BodyEvents() {
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
            if (BodyState.sex(player) == BodyState.UNSET) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new BodyNet.Open());
            }
        }
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    static void clone(PlayerEvent.Clone event) {
        BodyState.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer other) {
            BodyNet.send(viewer, other);
        }
    }

    static void sync(ServerPlayer player) {
        BodyNet.send(player, player);
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other != player) {
                BodyNet.send(other, player);
            }
        }
    }
}
