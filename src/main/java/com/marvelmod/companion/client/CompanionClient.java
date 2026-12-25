package com.marvelmod.companion.client;

import com.marvelmod.MarvelMod;
import com.marvelmod.companion.CompanionEntity;
import com.marvelmod.companion.CompanionKind;
import com.marvelmod.companion.CompanionPayloads;
import com.marvelmod.companion.CompanionRegistry;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

public final class CompanionClient {
    private static final long FADE_MS = CompanionPayloads.FADE_TICKS * 50L;
    private static long fadeStart = -1L;

    private CompanionClient() {
    }

    public static void openMenu(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(entityId) instanceof CompanionEntity companion) {
            mc.setScreen(new CompanionScreen(companion));
        }
    }

    public static void startFade() {
        Minecraft.getInstance().setScreen(null);
        fadeStart = Util.getMillis();
    }

    /** Opacity over the scene: in for a quarter, black for half, out for a quarter. */
    static float fade(float t) {
        return t <= 0.0F || t >= 1.0F ? 0.0F : Math.min(1.0F, Math.min(t, 1.0F - t) * 4.0F);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (fadeStart < 0L) {
            return;
        }
        float t = (Util.getMillis() - fadeStart) / (float) FADE_MS;
        if (t >= 1.0F || Minecraft.getInstance().level == null) {
            fadeStart = -1L;
            return;
        }
        float a = fade(t);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), Mth.floor(a * 255.0F) << 24);
        if (a >= 1.0F) {
            g.drawCenteredString(Minecraft.getInstance().font, Component.translatable("gui.anto_companions.night"),
                g.guiWidth() / 2, g.guiHeight() / 2 - 4, 0xFFFFB3C1);
        }
    }

    @EventBusSubscriber(modid = MarvelMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Events {
        private Events() {
        }

        @SubscribeEvent
        static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            for (CompanionKind kind : CompanionKind.values()) {
                event.registerEntityRenderer(CompanionRegistry.type(kind), ctx -> new CompanionRenderer(ctx, kind));
            }
        }

        @SubscribeEvent
        static void layers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(MarvelMod.id("companion_fade"), CompanionClient::render);
        }
    }
}
