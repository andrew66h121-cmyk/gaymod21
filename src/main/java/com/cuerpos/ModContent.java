package com.cuerpos;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CuerposMod.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CuerposMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CuerposMod.MODID);

    public static final DeferredBlock<WeightBenchBlock> WEIGHT_BENCH = BLOCKS.registerBlock(
        "weight_bench",
        WeightBenchBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()
    );
    public static final DeferredItem<BlockItem> WEIGHT_BENCH_ITEM = ITEMS.registerSimpleBlockItem(WEIGHT_BENCH);
    public static final DeferredItem<Item> BARBELL = ITEMS.registerSimpleItem("barbell");

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cuerpos"))
            .icon(() -> WEIGHT_BENCH_ITEM.get().getDefaultInstance())
            .displayItems((params, output) -> output.accept(WEIGHT_BENCH_ITEM.get()))
            .build());
    }

    private ModContent() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
