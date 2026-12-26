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

    private static final String SEX = "cuerpos_sex";
    private static final String NUDE = "cuerpos_nude";
    private static final String SIZE = "cuerpos_size";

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

    public static void copy(Player from, Player to) {
        CompoundTag src = from.getPersistentData();
        CompoundTag dst = to.getPersistentData();
        dst.putInt(SEX, src.getInt(SEX));
        dst.putBoolean(NUDE, src.getBoolean(NUDE));
        dst.putInt(SIZE, src.getInt(SIZE));
    }
}
