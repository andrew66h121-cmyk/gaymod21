package com.cuerpos.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Spring bounce for chest and butt. Women move more in the chest; both bounce at the hips. */
public final class Bounce {
    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private Bounce() {
    }

    public static void clear() {
        STATES.clear();
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        for (Player player : mc.level.players()) {
            State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
            float motion = (float) player.getDeltaMovement().y;
            float step = player.walkAnimation.speed();
            float land = state.air && player.onGround() ? 1.0F : 0.0F;
            state.air = !player.onGround();
            float drive = Mth.clamp(-motion * 1.8F + land * 0.9F + Mth.sin(player.walkAnimation.position() * 0.9F) * step * 0.35F, -1.2F, 1.2F);
            state.chest = spring(state.chest, state.chestVel, drive);
            state.chestVel = state.chest[1];
            state.chestPos = state.chest[0];
            state.butt = spring(state.butt, state.buttVel, drive * 0.85F + step * 0.15F);
            state.buttVel = state.butt[1];
            state.buttPos = state.butt[0];
        }
    }

    public static float chest(AbstractClientPlayer player, float pt) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0.0F : state.chestPos;
    }

    public static float butt(AbstractClientPlayer player, float pt) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0.0F : state.buttPos;
    }

    private static float[] spring(float[] ignored, float vel, float drive) {
        float pos = ignored == null ? 0.0F : ignored[0];
        vel += drive * 0.55F;
        vel += -pos * 0.42F;
        vel *= 0.72F;
        pos += vel;
        return new float[] {Mth.clamp(pos, -1.4F, 1.4F), vel};
    }

    private static final class State {
        boolean air;
        float chestPos;
        float chestVel;
        float buttPos;
        float buttVel;
        float[] chest = new float[] {0.0F, 0.0F};
        float[] butt = new float[] {0.0F, 0.0F};
    }
}
