package com.cuerpos;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Sex and nude live on the player's persistent data so they survive death. */
public final class BodyState {
    public static final int UNSET = 0;
    public static final int MALE = 1;
    public static final int FEMALE = 2;

    public static final int SIZE_MIN = 1;
    public static final int SIZE_MAX = 5;

    /** Same day thresholds as the original gym: Normal, Activo, Atlético, Fuerte, Mamado. */
    private static final int[] STAGE_DAYS = {0, 3, 8, 15, 25};
    public static final int MAX_STAGE = STAGE_DAYS.length - 1;

    private static final String SEX = "cuerpos_sex";
    private static final String NUDE = "cuerpos_nude";
    private static final String SIZE = "cuerpos_size";
    private static final String DAYS = "cuerpos_days";
    private static final String LAST_DAY = "cuerpos_last_day";
    private static final String PENDING = "cuerpos_pending";

    private BodyState() {
    }

    public static int sex(Player player) {
        return player.getPersistentData().getInt(SEX);
    }

    public static boolean nude(Player player) {
        return player.getPersistentData().getBoolean(NUDE);
    }

    /** 0 means the player has not chosen, so the size stays random. */
    public static int size(Player player) {
        int size = player.getPersistentData().getInt(SIZE);
        return size >= SIZE_MIN && size <= SIZE_MAX ? size : 0;
    }

    public static void setSex(Player player, int sex) {
        if (sex == MALE || sex == FEMALE) {
            player.getPersistentData().putInt(SEX, sex);
        }
    }

    public static void setNude(Player player, boolean nude) {
        player.getPersistentData().putBoolean(NUDE, nude);
    }

    public static void setSize(Player player, int size) {
        if (size >= SIZE_MIN && size <= SIZE_MAX) {
            player.getPersistentData().putInt(SIZE, size);
        }
    }

    public static float days(Player player) {
        return player.getPersistentData().getFloat(DAYS);
    }

    public static long lastDay(Player player) {
        return player.getPersistentData().contains(LAST_DAY) ? player.getPersistentData().getLong(LAST_DAY) : -1L;
    }

    public static boolean pending(Player player) {
        return player.getPersistentData().getBoolean(PENDING);
    }

    public static float level(Player player) {
        float days = days(player);
        for (int i = 1; i < STAGE_DAYS.length; i++) {
            if (days < STAGE_DAYS[i]) {
                return (i - 1) + (days - STAGE_DAYS[i - 1]) / (STAGE_DAYS[i] - STAGE_DAYS[i - 1]);
            }
        }
        return MAX_STAGE;
    }

    public static int stage(Player player) {
        return (int) (level(player) + 1.0E-4F);
    }

    public static void markTrained(Player player, long day) {
        CompoundTag data = player.getPersistentData();
        data.putLong(LAST_DAY, day);
        data.putBoolean(PENDING, true);
    }

    public static void grow(Player player, float amount) {
        CompoundTag data = player.getPersistentData();
        float next = Math.max(0.0F, Math.min(STAGE_DAYS[MAX_STAGE], days(player) + amount));
        data.putFloat(DAYS, next);
        data.putBoolean(PENDING, false);
    }

    public static void copy(Player from, Player to) {
        CompoundTag src = from.getPersistentData();
        CompoundTag dst = to.getPersistentData();
        dst.putInt(SEX, src.getInt(SEX));
        dst.putBoolean(NUDE, src.getBoolean(NUDE));
        dst.putInt(SIZE, src.getInt(SIZE));
        dst.putFloat(DAYS, src.getFloat(DAYS));
        if (src.contains(LAST_DAY)) {
            dst.putLong(LAST_DAY, src.getLong(LAST_DAY));
        }
        dst.putBoolean(PENDING, src.getBoolean(PENDING));
    }
}
