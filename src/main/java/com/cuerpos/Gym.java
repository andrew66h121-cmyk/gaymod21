package com.cuerpos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Bench workout from Las Perras de Anto: 5 timed reps, one session a day, muscle grows overnight. */
@EventBusSubscriber(modid = CuerposMod.MODID)
public final class Gym {
    public static final int REPS = 5;
    public static final float GOOD = 44.0F;
    public static final float BEST = 13.0F;
    private static final int REST = 14;
    private static final int PUMP_TICKS = 1200;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> PUMP = new HashMap<>();
    private static final Map<UUID, Float> EXHAUSTION = new HashMap<>();

    private Gym() {
    }

    public static boolean training(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static boolean pumped(ServerPlayer player) {
        Long end = PUMP.get(player.getUUID());
        return end != null && end > player.level().getGameTime();
    }

    public static int flags(ServerPlayer player) {
        int flags = 0;
        if (training(player)) {
            flags |= BodyNet.TRAINING;
        }
        if (pumped(player)) {
            flags |= BodyNet.PUMP;
        }
        return flags;
    }

    public static void start(ServerPlayer player, BlockPos bench) {
        if (SESSIONS.containsKey(player.getUUID())) {
            return;
        }
        if (BodyState.sex(player) == BodyState.UNSET) {
            player.sendSystemMessage(Component.translatable("message.cuerpos.gym.body"));
            return;
        }
        for (Session session : SESSIONS.values()) {
            if (session.bench.equals(bench)) {
                tell(player, "busy");
                return;
            }
        }
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            tell(player, "hands");
            return;
        }
        if (player.isPassenger()) {
            return;
        }
        if (!player.isCreative() && player.getFoodData().getFoodLevel() <= 6) {
            tell(player, "hungry");
            return;
        }
        Session session = new Session();
        session.bench = bench.immutable();
        SESSIONS.put(player.getUUID(), session);
        setBar(player, session, true);
        BodyEvents.sync(player);
        sound(player, SoundEvents.CHAIN_PLACE, 1.0F, 0.7F);
        beginRep(player, session);
    }

    public static void press(ServerPlayer player, float angle) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.rest > 0) {
            return;
        }
        float expected = session.ticks * 50.0F * session.speed;
        boolean honest = angle > expected - 60.0F - 800.0F * session.speed && angle < expected + 120.0F;
        float delta = angle - session.zone;
        int points = honest && delta >= 0.0F && delta < GOOD ? (delta < BEST ? 2 : 1) : 0;
        session.points += points;
        session.marks |= (points + 1) << (session.rep * 2);
        session.rep++;
        session.rest = REST;
        if (points == 2) {
            sound(player, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.9F);
            player.serverLevel().sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 2.1, player.getZ(), 10, 0.5, 0.1, 0.2, 0.2);
        } else if (points == 1) {
            sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 0.9F + session.rep * 0.08F);
        } else {
            sound(player, SoundEvents.ANVIL_LAND, 0.35F, 0.6F);
        }
        PacketDistributor.sendToPlayer(player, new BodyNet.GymCheck(false, session.rep, session.marks, session.zone, session.speed));
    }

    private static void beginRep(ServerPlayer player, Session session) {
        session.zone = 110.0F + player.getRandom().nextFloat() * 190.0F;
        session.speed = 0.2F + session.rep * 0.035F;
        session.ticks = 0;
        session.rest = 0;
        PacketDistributor.sendToPlayer(player, new BodyNet.GymCheck(true, session.rep, session.marks, session.zone, session.speed));
    }

    private static void finish(ServerPlayer player, Session session) {
        stop(player, null);
        if (!player.isCreative()) {
            player.causeFoodExhaustion(6.0F);
        }
        if (session.points < 5) {
            tell(player, "bad");
            return;
        }
        long today = day(player);
        boolean perfect = session.points == 10;
        if (BodyState.lastDay(player) == today) {
            tell(player, "already");
        } else if (BodyState.level(player) >= BodyState.MAX_STAGE) {
            BodyState.markTrained(player, today);
            tell(player, "max");
        } else {
            BodyState.markTrained(player, today);
            tell(player, perfect ? "perfect" : "good");
        }
        if (perfect && BodyState.stage(player) >= BodyState.MAX_STAGE) {
            pump(player);
        }
        BodyEvents.sync(player);
    }

    private static void pump(ServerPlayer player) {
        PUMP.put(player.getUUID(), player.level().getGameTime() + PUMP_TICKS);
        applyBonuses(player);
        BodyEvents.sync(player);
        player.displayClientMessage(Component.translatable("message.cuerpos.gym.pump"), true);
        sound(player, SoundEvents.TOTEM_USE, 0.4F, 1.6F);
    }

    static void stop(ServerPlayer player, String why) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null) {
            return;
        }
        setBar(player, session, false);
        PacketDistributor.sendToPlayer(player, new BodyNet.GymCheck(false, -1, 0, 0.0F, 0.0F));
        BodyEvents.sync(player);
        sound(player, SoundEvents.CHAIN_FALL, 1.0F, 0.6F);
        if (why != null) {
            tell(player, why);
        }
    }

    private static void setBar(ServerPlayer player, Session session, boolean taken) {
        BlockState state = player.level().getBlockState(session.bench);
        if (state.getBlock() instanceof WeightBenchBlock) {
            player.level().setBlockAndUpdate(session.bench, state.setValue(WeightBenchBlock.IN_USE, taken));
        }
    }

    private static long day(ServerPlayer player) {
        return player.server.overworld().getDayTime() / 24000L;
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            tickSession(player, session);
        }
        saveFood(player);
        if (player.tickCount % 20 != 0) {
            return;
        }
        Long end = PUMP.get(player.getUUID());
        if (end != null && end <= player.level().getGameTime()) {
            PUMP.remove(player.getUUID());
            BodyEvents.sync(player);
        }
        if (BodyState.pending(player) && BodyState.lastDay(player) != day(player) && !player.isSleeping()) {
            grow(player);
        }
        applyBonuses(player);
    }

    private static void tickSession(ServerPlayer player, Session session) {
        if (!player.isAlive()
            || player.isShiftKeyDown()
            || player.distanceToSqr(session.bench.getCenter()) > 12.0
            || !(player.level().getBlockState(session.bench).getBlock() instanceof WeightBenchBlock)) {
            stop(player, "stopped");
        } else if (session.rest > 0) {
            if (--session.rest == 0) {
                if (session.rep >= REPS) {
                    finish(player, session);
                } else {
                    beginRep(player, session);
                }
            }
        } else if (++session.ticks > 360.0F / session.speed / 50.0F + 40.0F) {
            press(player, -1.0F);
        }
    }

    private static void grow(ServerPlayer player) {
        int before = BodyState.stage(player);
        BodyState.grow(player, 1.0F);
        int after = BodyState.stage(player);
        if (after > before) {
            player.sendSystemMessage(Component.translatable(
                "message.cuerpos.gym.stage",
                Component.translatable("gym.cuerpos.stage." + after),
                Component.translatable("gym.cuerpos.stage." + after + ".perk")
            ));
            sound(player, SoundEvents.PLAYER_LEVELUP, 1.0F, 0.8F);
        } else {
            tell(player, "grew");
        }
        BodyEvents.sync(player);
    }

    @SubscribeEvent
    static void damage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0.0F) {
            stop(player, "stopped");
        }
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stop(player, null);
            PUMP.remove(player.getUUID());
            EXHAUSTION.remove(player.getUUID());
        }
    }

    private static void applyBonuses(ServerPlayer player) {
        int stage = BodyState.stage(player);
        boolean pump = pumped(player);
        bonus(player, Attributes.ATTACK_DAMAGE, "gym_damage", (stage >= 4 ? 2 : stage >= 2 ? 1 : 0) + (pump ? 2 : 0), AttributeModifier.Operation.ADD_VALUE);
        bonus(player, Attributes.BLOCK_BREAK_SPEED, "gym_mining", stage >= 3 ? 0.2 : stage >= 2 ? 0.1 : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        bonus(player, Attributes.KNOCKBACK_RESISTANCE, "gym_base", stage >= 3 ? 0.2 : 0.0, AttributeModifier.Operation.ADD_VALUE);
        bonus(player, Attributes.JUMP_STRENGTH, "gym_jump", pump ? 0.08 : 0.0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void bonus(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, name);
        AttributeModifier current = instance.getModifier(id);
        if (current == null ? amount != 0.0 : current.amount() != amount || current.operation() != operation) {
            instance.removeModifier(id);
            if (amount != 0.0) {
                instance.addTransientModifier(new AttributeModifier(id, amount, operation));
            }
        }
    }

    private static void saveFood(ServerPlayer player) {
        if (BodyState.stage(player) < 1) {
            return;
        }
        FoodData food = player.getFoodData();
        float now = food.getExhaustionLevel();
        Float before = EXHAUSTION.get(player.getUUID());
        if (before != null && now > before && (player.isSprinting() || !player.onGround())) {
            food.setExhaustion(now - (now - before) * 0.15F);
        }
        EXHAUSTION.put(player.getUUID(), food.getExhaustionLevel());
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.cuerpos.gym." + key), true);
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static final class Session {
        BlockPos bench;
        int rep;
        int points;
        int marks;
        int ticks;
        int rest;
        float zone;
        float speed;
    }
}
