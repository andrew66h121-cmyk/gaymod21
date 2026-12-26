package com.cuerpos.client;

import com.cuerpos.BodyNet;
import com.cuerpos.BodyState;
import com.cuerpos.CuerposMod;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.lwjgl.glfw.GLFW;

public final class BodyClient {
    public static final KeyMapping OPEN = new KeyMapping("key.cuerpos.body", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.cuerpos");
    private static final Map<UUID, Look> LOOKS = new ConcurrentHashMap<>();
    private static boolean[] hidden;

    private BodyClient() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new BodyScreen());
    }

    public static void sync(BodyNet.Sync packet) {
        LOOKS.put(packet.player(), new Look(packet.sex(), packet.nude(), packet.size(), packet.level(), packet.flags()));
    }

    public static void gym(BodyNet.GymCheck packet) {
        GymClient.check(packet);
    }

    public static Look look(AbstractClientPlayer player) {
        return LOOKS.getOrDefault(player.getUUID(), Look.NONE);
    }

    public static int localSex() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? BodyState.UNSET : look(mc.player).sex();
    }

    public static boolean localNude() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && look(mc.player).nude();
    }

    public record Look(int sex, boolean nude, int size, float level, int flags) {
        static final Look NONE = new Look(BodyState.UNSET, false, 0, 0.0F, 0);

        public boolean training() {
            return (flags & BodyNet.TRAINING) != 0;
        }

        public boolean pump() {
            return (flags & BodyNet.PUMP) != 0;
        }
    }

    @EventBusSubscriber(modid = CuerposMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class ModBus {
        private ModBus() {
        }

        @SubscribeEvent
        static void keys(RegisterKeyMappingsEvent event) {
            event.register(OPEN);
        }

        @SubscribeEvent
        static void layers(EntityRenderersEvent.AddLayers event) {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new BodyLayer(renderer));
                }
            }
        }

        @SubscribeEvent
        static void hud(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.HOTBAR, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "gym"), GymClient::render);
        }
    }

    @EventBusSubscriber(modid = CuerposMod.MODID, value = Dist.CLIENT)
    static final class GameBus {
        private GameBus() {
        }

        @SubscribeEvent
        static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (OPEN.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    open();
                }
            }
            Bounce.tick(mc);
            GymClient.tick(mc);
        }

        @SubscribeEvent
        static void key(InputEvent.Key event) {
            GymClient.onKey(event);
        }

        @SubscribeEvent
        static void move(MovementInputUpdateEvent event) {
            GymClient.onMovement(event);
        }

        @SubscribeEvent
        static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            LOOKS.clear();
            NudeSkin.clear();
            Bounce.clear();
            GymClient.clear();
        }

        @SubscribeEvent
        static void before(RenderPlayerEvent.Pre event) {
            hidden = null;
            if (!(event.getEntity() instanceof AbstractClientPlayer player) || player.isSpectator() || player.isInvisible()) {
                return;
            }
            Look look = look(player);
            if (look.sex() == BodyState.UNSET || !(event.getRenderer() instanceof PlayerRenderer renderer)) {
                return;
            }
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            hidden = new boolean[] {
                model.body.visible, model.rightArm.visible, model.leftArm.visible, model.rightLeg.visible, model.leftLeg.visible,
                model.jacket.visible, model.rightSleeve.visible, model.leftSleeve.visible, model.rightPants.visible, model.leftPants.visible
            };
            model.body.visible = model.rightArm.visible = model.leftArm.visible = model.rightLeg.visible = model.leftLeg.visible = false;
            model.jacket.visible = model.rightSleeve.visible = model.leftSleeve.visible = model.rightPants.visible = model.leftPants.visible = false;
        }

        @SubscribeEvent
        static void after(RenderPlayerEvent.Post event) {
            if (hidden == null || !(event.getEntity() instanceof AbstractClientPlayer player)
                || !(event.getRenderer() instanceof PlayerRenderer renderer)) {
                hidden = null;
                return;
            }
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            model.body.visible = hidden[0];
            model.rightArm.visible = hidden[1];
            model.leftArm.visible = hidden[2];
            model.rightLeg.visible = hidden[3];
            model.leftLeg.visible = hidden[4];
            model.jacket.visible = hidden[5];
            model.rightSleeve.visible = hidden[6];
            model.leftSleeve.visible = hidden[7];
            model.rightPants.visible = hidden[8];
            model.leftPants.visible = hidden[9];
            hidden = null;
        }
    }
}
