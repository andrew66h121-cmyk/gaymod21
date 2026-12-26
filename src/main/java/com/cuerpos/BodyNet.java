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

    public static final int TRAINING = 1;
    public static final int PUMP = 2;

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToClient(Open.TYPE, Open.CODEC, (p, ctx) -> ctx.enqueueWork(BodyNet::openScreen));
        registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> syncClient(p)));
        registrar.playToClient(GymCheck.TYPE, GymCheck.CODEC, (p, ctx) -> ctx.enqueueWork(() -> gymClient(p)));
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
        registrar.playToServer(GymPress.TYPE, GymPress.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                Gym.press(player, p.angle());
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

    public record Sync(UUID player, int sex, boolean nude, int size, float level, int flags) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Sync::player,
            ByteBufCodecs.VAR_INT, Sync::sex,
            ByteBufCodecs.BOOL, Sync::nude,
            ByteBufCodecs.VAR_INT, Sync::size,
            ByteBufCodecs.FLOAT, Sync::level,
            ByteBufCodecs.VAR_INT, Sync::flags,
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

    public record GymCheck(boolean spinning, int rep, int marks, float zone, float speed) implements CustomPacketPayload {
        public static final Type<GymCheck> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "gym_check"));
        public static final StreamCodec<ByteBuf, GymCheck> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, GymCheck::spinning,
            ByteBufCodecs.VAR_INT, GymCheck::rep,
            ByteBufCodecs.VAR_INT, GymCheck::marks,
            ByteBufCodecs.FLOAT, GymCheck::zone,
            ByteBufCodecs.FLOAT, GymCheck::speed,
            GymCheck::new
        );

        @Override
        public Type<GymCheck> type() {
            return TYPE;
        }
    }

    public record GymPress(float angle) implements CustomPacketPayload {
        public static final Type<GymPress> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "gym_press"));
        public static final StreamCodec<ByteBuf, GymPress> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, GymPress::angle, GymPress::new);

        @Override
        public Type<GymPress> type() {
            return TYPE;
        }
    }

    // Keep client classes out of register(): a dedicated server loads this class and never draws the body.
    private static void openScreen() {
        BodyClient.open();
    }

    private static void syncClient(Sync packet) {
        BodyClient.sync(packet);
    }

    private static void gymClient(GymCheck packet) {
        BodyClient.gym(packet);
    }

    public static void send(ServerPlayer to, ServerPlayer about) {
        PacketDistributor.sendToPlayer(to, new Sync(
            about.getUUID(),
            BodyState.sex(about),
            BodyState.nude(about),
            BodyState.size(about),
            BodyState.level(about),
            Gym.flags(about)
        ));
    }
}
