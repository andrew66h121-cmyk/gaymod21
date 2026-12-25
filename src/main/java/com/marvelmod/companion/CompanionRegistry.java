package com.marvelmod.companion;

import com.marvelmod.MarvelMod;
import com.marvelmod.item.ModItems;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers itself through the mod bus, so the original mod classes need no changes. */
@EventBusSubscriber(modid = MarvelMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CompanionRegistry {
    private static final Map<CompanionKind, EntityType<CompanionEntity>> TYPES = new EnumMap<>(CompanionKind.class);
    private static final Map<CompanionKind, Item> EGGS = new EnumMap<>(CompanionKind.class);

    private CompanionRegistry() {
    }

    public static EntityType<CompanionEntity> type(CompanionKind kind) {
        return TYPES.get(kind);
    }

    private static EntityType<CompanionEntity> build(CompanionKind kind) {
        return EntityType.Builder.<CompanionEntity>of((type, level) -> new CompanionEntity(type, level, kind), MobCategory.CREATURE)
            .sized(0.6F, 1.8F)
            .eyeHeight(1.62F)
            .clientTrackingRange(10)
            .build(kind.id());
    }

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, helper -> {
            for (CompanionKind kind : CompanionKind.values()) {
                TYPES.put(kind, build(kind));
                helper.register(MarvelMod.id(kind.id()), type(kind));
            }
        });
        event.register(Registries.ITEM, helper -> {
            for (CompanionKind kind : CompanionKind.values()) {
                EGGS.put(kind, new DeferredSpawnEggItem(() -> type(kind), kind.eggBase, kind.eggSpots, new Item.Properties()));
                helper.register(MarvelMod.id(kind.id() + "_spawn_egg"), EGGS.get(kind));
            }
        });
    }

    @SubscribeEvent
    static void attributes(EntityAttributeCreationEvent event) {
        TYPES.values().forEach(type -> event.put(type, CompanionEntity.createAttributes().build()));
    }

    @SubscribeEvent
    static void placements(RegisterSpawnPlacementsEvent event) {
        TYPES.values().forEach(type -> event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    @SubscribeEvent
    static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModItems.TAB.getKey())) {
            EGGS.values().forEach(event::accept);
        }
    }
}
