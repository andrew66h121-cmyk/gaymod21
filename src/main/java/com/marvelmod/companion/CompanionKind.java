package com.marvelmod.companion;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The five characters, all adults. Each has its own entity type, looks, favourite gifts and perk. */
public enum CompanionKind {
    VALERIA(true, 0.25F, MobEffects.REGENERATION, 0xB3344F, 0x5A2A1C),
    RENATA(true, 0.7F, MobEffects.DIG_SPEED, 0xD98324, 0x1B1A20),
    XIMENA(true, 0.1F, MobEffects.NIGHT_VISION, 0x4B3A78, 0xD8DCE6),
    DIEGO(false, 0.4F, MobEffects.DAMAGE_BOOST, 0x35506E, 0x2A1D16),
    MARCOS(false, 0.8F, MobEffects.DAMAGE_RESISTANCE, 0x4D6B3C, 0xB5652B);

    public final boolean female;
    /** How trained the Physique mesh looks, 0 to 1. */
    public final float build;
    public final Holder<MobEffect> perk;
    public final int eggBase;
    public final int eggSpots;

    CompanionKind(boolean female, float build, Holder<MobEffect> perk, int eggBase, int eggSpots) {
        this.female = female;
        this.build = build;
        this.perk = perk;
        this.eggBase = eggBase;
        this.eggSpots = eggSpots;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String sex() {
        return female ? "female" : "male";
    }

    /** 3 for a favourite, 1 for something anyone likes, 0 when it is not a gift. */
    public int giftValue(ItemStack stack) {
        boolean favourite = switch (this) {
            case VALERIA -> stack.is(ItemTags.FLOWERS) || stack.is(Items.CAKE);
            case RENATA -> stack.is(Items.GOLD_INGOT) || stack.is(Items.PUMPKIN_PIE);
            case XIMENA -> stack.is(Items.BOOK) || stack.is(Items.AMETHYST_SHARD);
            case DIEGO -> stack.is(Items.COOKED_BEEF) || stack.is(Items.GOLDEN_CARROT);
            case MARCOS -> stack.is(Items.HONEY_BOTTLE) || stack.is(Items.BREAD);
        };
        if (favourite) {
            return 3;
        }
        return stack.is(Items.COOKIE) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.DIAMOND) ? 1 : 0;
    }
}
