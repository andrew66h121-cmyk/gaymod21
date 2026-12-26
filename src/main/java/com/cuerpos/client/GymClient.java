package com.cuerpos.client;

import com.cuerpos.BodyNet;
import com.cuerpos.CuerposMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The bench minigame: a needle spins and the jump key scores the rep. */
public final class GymClient {
    private static final ResourceLocation RING = ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "gym_ring");
    private static final int SIZE = 72;
    private static boolean active;
    private static boolean spinning;
    private static boolean dirty;
    private static int marks;
    private static int flash;
    private static float zone;
    private static float speed;
    private static float angle;
    private static long last;
    private static DynamicTexture ring;
    private static CameraType cameraBefore;

    private GymClient() {
    }

    public static void check(BodyNet.GymCheck packet) {
        if (packet.rep() < 0) {
            active = false;
            spinning = false;
            return;
        }
        active = true;
        spinning = packet.spinning();
        marks = packet.marks();
        speed = packet.speed();
        if (spinning) {
            zone = packet.zone();
            angle = 0.0F;
            last = Util.getMillis();
            dirty = true;
        } else {
            flash = 8;
        }
    }

    public static void clear() {
        active = false;
        spinning = false;
        restoreCamera();
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        if (flash > 0) {
            flash--;
        }
        boolean training = BodyClient.look(mc.player).training();
        if (training && cameraBefore == null) {
            cameraBefore = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (!training) {
            restoreCamera();
        }
    }

    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() == 1 && active && mc.screen == null && mc.options.keyJump.matches(event.getKey(), event.getScanCode())) {
            press();
        }
    }

    public static void onMovement(MovementInputUpdateEvent event) {
        if (!active) {
            return;
        }
        Input input = event.getInput();
        input.jumping = false;
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = input.down = input.left = input.right = false;
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.player == null || mc.options.hideGui) {
            return;
        }
        advance();
        if (dirty || ring == null) {
            drawRing();
        }
        int x = Math.min(graphics.guiWidth() - SIZE - 8, graphics.guiWidth() / 2 + 84);
        int y = graphics.guiHeight() / 2 - 36 - 8;
        graphics.blit(RING, x, y, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
        double rad = Math.toRadians(angle);
        for (int radius = 17; radius < 37; radius++) {
            int nx = x + Math.round(35.5F + (float) Math.sin(rad) * radius);
            int ny = y + Math.round(35.5F - (float) Math.cos(rad) * radius);
            graphics.fill(nx - 1, ny - 1, nx + 1, ny + 1, flash > 0 && flash % 2 == 0 ? 0xFFFFFFFF : 0xFFE5460F);
        }
        for (int i = 0; i < 5; i++) {
            int mark = marks >> (i * 2) & 3;
            int bx = x + 36 - 17 + i * 7;
            int by = y + 36 - 3;
            int color = switch (mark) {
                case 1 -> 0xFFB43A2A;
                case 2 -> 0xFFF2F032;
                case 3 -> 0xFF6CFF05;
                default -> 0xFF2C2C24;
            };
            graphics.fill(bx - 1, by - 1, bx + 6, by + 6, 0xFF141418);
            graphics.fill(bx, by, bx + 5, by + 5, color);
        }
        Component key = mc.options.keyJump.getTranslatedKeyMessage();
        int width = Math.max(20, mc.font.width(key) + 10);
        int kx = x + 36 - width / 2;
        int ky = y + SIZE + 4;
        int down = flash > 0 ? 2 : 0;
        graphics.fill(kx, ky + 3, kx + width, ky + 17, 0xFF3A3A3A);
        graphics.fill(kx, ky + down, kx + width, ky + 14 + down, 0xFFC8C8C8);
        graphics.renderOutline(kx, ky + down, width, 14, 0xFF202020);
        graphics.drawString(mc.font, key, x + 36 - mc.font.width(key) / 2, ky + 3 + down, 0xFF202020, false);
    }

    private static void press() {
        if (!active || !spinning) {
            return;
        }
        advance();
        if (spinning) {
            send(angle);
        }
    }

    private static void advance() {
        long now = Util.getMillis();
        if (spinning && !Minecraft.getInstance().isPaused()) {
            angle += Math.min(100L, now - last) * speed;
        }
        last = now;
        if (spinning && angle > zone + 44.0F + 4.0F) {
            send(-1.0F);
        }
    }

    private static void send(float value) {
        spinning = false;
        PacketDistributor.sendToServer(new BodyNet.GymPress(value));
    }

    private static void restoreCamera() {
        if (cameraBefore == null) {
            return;
        }
        Minecraft.getInstance().options.setCameraType(cameraBefore);
        cameraBefore = null;
    }

    private static void drawRing() {
        if (ring == null) {
            ring = new DynamicTexture(new NativeImage(SIZE, SIZE, true));
            Minecraft.getInstance().getTextureManager().register(RING, ring);
        }
        NativeImage image = ring.getPixels();
        if (image == null) {
            return;
        }
        float center = 35.5F;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float dx = x - center;
                float dy = y - center;
                float radius = Mth.sqrt(dx * dx + dy * dy);
                int argb = 0;
                if (radius <= 35.0F && radius >= 23.0F) {
                    float a = (float) ((Math.toDegrees(Math.atan2(dx, -dy)) + 360.0) % 360.0) - zone;
                    if (radius > 33.5F || radius < 24.5F) {
                        argb = 0xF0141820;
                    } else if (a >= 0.0F && a < 13.0F) {
                        argb = 0xFF6CFF05;
                    } else if (a >= 0.0F && a < 44.0F) {
                        argb = 0xFFF2F032;
                    } else {
                        argb = 0xB0141820;
                    }
                }
                image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
            }
        }
        ring.upload();
        dirty = false;
    }
}
