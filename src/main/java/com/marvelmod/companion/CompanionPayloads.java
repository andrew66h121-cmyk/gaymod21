package com.marvelmod.companion;

import com.marvelmod.MarvelMod;
import com.marvelmod.companion.client.CompanionClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = MarvelMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CompanionPayloads {
    public static final int FADE_TICKS = 120;

    private CompanionPayloads() {
    }

    public record OpenMenu(int entityId) implements CustomPacketPayload {
        public static final Type<OpenMenu> TYPE = new Type<>(MarvelMod.id("companion_menu"));
        public static final StreamCodec<ByteBuf, OpenMenu> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, OpenMenu::entityId, OpenMenu::new);

        @Override
        public Type<OpenMenu> type() {
            return TYPE;
        }
    }

    public record Fade(int entityId) implements CustomPacketPayload {
        public static final Type<Fade> TYPE = new Type<>(MarvelMod.id("companion_fade"));
        public static final StreamCodec<ByteBuf, Fade> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Fade::entityId, Fade::new);

        @Override
        public Type<Fade> type() {
            return TYPE;
        }
    }

    public record Act(int entityId, int action) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(MarvelMod.id("companion_act"));
        public static final StreamCodec<ByteBuf, Act> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::entityId, ByteBufCodecs.VAR_INT, Act::action, Act::new);

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("companions-1");
        registrar.playToClient(OpenMenu.TYPE, OpenMenu.CODEC, (p, ctx) -> ctx.enqueueWork(() -> CompanionClient.openMenu(p.entityId())));
        registrar.playToClient(Fade.TYPE, Fade.CODEC, (p, ctx) -> ctx.enqueueWork(CompanionClient::startFade));
        registrar.playToServer(Act.TYPE, Act.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            CompanionAction[] actions = CompanionAction.values();
            if (p.action() >= 0 && p.action() < actions.length && ctx.player() instanceof ServerPlayer player
                && player.level().getEntity(p.entityId()) instanceof CompanionEntity companion) {
                companion.act(player, actions[p.action()]);
            }
        }));
    }
}
