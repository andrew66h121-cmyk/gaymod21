package com.cuerpos;

import com.cuerpos.client.BodyClient;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BodyNet {
    private BodyNet() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToClient(Open.TYPE, Open.CODEC, (p, ctx) -> ctx.enqueueWork(BodyClient::open));
        registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> BodyClient.sync(p)));
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                BodyState.setSex(player, p.sex());
                BodyEvents.sync(player);
            }
        }));
        registrar.playToServer(Nude.TYPE, Nude.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && BodyState.sex(player) != BodyState.UNSET) {
                BodyState.setNude(player, p.nude());
                BodyEvents.sync(player);
            }
        }));
    }

    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "open"));
        public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    public record Sync(UUID player, int sex, boolean nude, int size) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Sync::player,
            ByteBufCodecs.VAR_INT, Sync::sex,
            ByteBufCodecs.BOOL, Sync::nude,
            ByteBufCodecs.VAR_INT, Sync::size,
            Sync::new
        );

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public record Choose(int sex) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "choose"));
        public static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choose::sex, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    public record Nude(boolean nude) implements CustomPacketPayload {
        public static final Type<Nude> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "nude"));
        public static final StreamCodec<ByteBuf, Nude> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Nude::nude, Nude::new);

        @Override
        public Type<Nude> type() {
            return TYPE;
        }
    }

    public static void send(ServerPlayer to, ServerPlayer about) {
        PacketDistributor.sendToPlayer(to, new Sync(about.getUUID(), BodyState.sex(about), BodyState.nude(about), BodyState.size(about)));
    }
}
