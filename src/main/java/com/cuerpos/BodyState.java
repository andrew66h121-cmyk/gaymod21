package com.cuerpos;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Sex and nude live on the player's persistent data so they survive death. */
public final class BodyState {
    public static final int UNSET = 0;
    public static final int MALE = 1;
    public static final int FEMALE = 2;

    private static final String SEX = "cuerpos_sex";
    private static final String NUDE = "cuerpos_nude";

    private BodyState() {
    }

    public static int sex(Player player) {
        return player.getPersistentData().getInt(SEX);
    }

    public static boolean nude(Player player) {
        return player.getPersistentData().getBoolean(NUDE);
    }

    public static void setSex(Player player, int sex) {
        if (sex == MALE || sex == FEMALE) {
            player.getPersistentData().putInt(SEX, sex);
        }
    }

    public static void setNude(Player player, boolean nude) {
        player.getPersistentData().putBoolean(NUDE, nude);
    }

    public static void copy(Player from, Player to) {
        CompoundTag src = from.getPersistentData();
        CompoundTag dst = to.getPersistentData();
        dst.putInt(SEX, src.getInt(SEX));
        dst.putBoolean(NUDE, src.getBoolean(NUDE));
    }
}
