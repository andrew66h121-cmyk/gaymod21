package com.cuerpos.client;

import com.cuerpos.BodyState;
import com.cuerpos.CuerposMod;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Builds a nude copy of the player's own skin: clothes come off, adult body stays. */
public final class NudeSkin {
    private static final Map<UUID, Cached> CACHE = new ConcurrentHashMap<>();

    private NudeSkin() {
    }

    public static void clear() {
        CACHE.clear();
    }

    public static ResourceLocation of(AbstractClientPlayer player, int sex) {
        ResourceLocation skin = player.getSkin().texture();
        Cached old = CACHE.get(player.getUUID());
        if (old != null && old.sex == sex && old.source.equals(skin)) {
            return old.nude;
        }
        int[] pixels = read(skin);
        if (pixels == null) {
            return skin;
        }
        paint(pixels, sex);
        NativeImage image = new NativeImage(64, 64, true);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                image.setPixelRGBA(x, y, abgr(pixels[y * 64 + x]));
            }
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "nude/" + player.getUUID().toString().replace("-", ""));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        CACHE.put(player.getUUID(), new Cached(skin, id, sex));
        return id;
    }

    private static void paint(int[] px, int sex) {
        int tone = faceTone(px);
        strip(px, tone, 16, 16, 8, 12, 16, 32);
        strip(px, tone, 40, 16, 4, 12, 40, 32);
        strip(px, tone, 32, 48, 4, 12, 48, 48);
        strip(px, tone, 0, 16, 4, 12, 0, 32);
        strip(px, tone, 16, 48, 4, 12, 0, 48);
        if (sex == BodyState.FEMALE) {
            int blush = mix(tone, 0xFF965046, 0.35F);
            dot(px, 22, 24, blush);
            dot(px, 25, 24, blush);
            dot(px, 23, 30, mix(tone, 0xFF78323C, 0.35F));
            dot(px, 24, 30, mix(tone, 0xFF78323C, 0.35F));
        } else {
            dot(px, 22, 24, shade(tone, 0.88F));
            dot(px, 25, 24, shade(tone, 0.88F));
            int hair = shade(tone, 0.45F);
            for (int x = 22; x <= 25; x++) {
                dot(px, x, 29, hair);
            }
            dot(px, 23, 30, shade(tone, 0.9F));
            dot(px, 24, 30, shade(tone, 0.9F));
        }
        // Unused corner of a 64x64 skin. Genitals use the face tone, a bit darker.
        int genital = shade(tone, 0.82F);
        int tip = shade(tone, 0.72F);
        for (int y = 16; y < 32; y++) {
            for (int x = 56; x < 64; x++) {
                px[y * 64 + x] = y < 20 ? tip : genital;
            }
        }
    }

    /** Stable for this player: 0 is smaller, 1 is larger. */
    public static float penisScale(AbstractClientPlayer player) {
        int hash = player.getUUID().hashCode();
        return ((hash >>> 4) & 255) / 255.0F;
    }

    private static void strip(int[] px, int tone, int u, int v, int w, int h, int ou, int ov) {
        int width = 2 * (w + 4);
        int height = h + 4;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int over = (ov + y) * 64 + ou + x;
                int base = (v + y) * 64 + u + x;
                px[over] = 0;
                if ((px[base] >>> 24) < 128 || !alike(px[base], tone)) {
                    px[base] = grain(tone, x, y);
                }
            }
        }
    }

    private static int[] read(ResourceLocation skin) {
        RenderSystem.assertOnRenderThread();
        RenderSystem.bindTexture(Minecraft.getInstance().getTextureManager().getTexture(skin).getId());
        int w = GlStateManager._getTexLevelParameter(3553, 0, 4096);
        int h = GlStateManager._getTexLevelParameter(3553, 0, 4097);
        if (w < 64 || h != w) {
            return null;
        }
        NativeImage image = new NativeImage(w, h, false);
        int[] out = new int[4096];
        try {
            image.downloadTexture(0, false);
            int step = w / 64;
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    out[y * 64 + x] = argb(image.getPixelRGBA(x * step + step / 2, y * step + step / 2));
                }
            }
        } finally {
            image.close();
        }
        return out;
    }

    private static int faceTone(int[] skin) {
        int[] face = new int[24];
        for (int i = 0; i < 24; i++) {
            face[i] = skin[(12 + i / 6) * 64 + 9 + i % 6] | 0xFF000000;
        }
        java.util.Arrays.sort(face);
        return face[12];
    }

    private static void dot(int[] px, int x, int y, int color) {
        px[y * 64 + x] = color;
    }

    private static int grain(int c, int x, int y) {
        float k = 1.0F + ((x * 7 + y * 13 + x * y * 3) % 5 - 2) * 0.012F;
        return shade(c, k);
    }

    private static boolean alike(int a, int b) {
        float la = Math.max(1.0F, luma(a));
        float lb = Math.max(1.0F, luma(b));
        float k = la / lb;
        if (k < 0.62F || k > 1.4F) {
            return false;
        }
        float d = 0.0F;
        for (int s = 0; s <= 16; s += 8) {
            d = Math.max(d, Math.abs((a >> s & 0xFF) / la - (b >> s & 0xFF) / lb));
        }
        return d < 0.16F;
    }

    private static float luma(int c) {
        return (c >> 16 & 0xFF) * 0.3F + (c >> 8 & 0xFF) * 0.59F + (c & 0xFF) * 0.11F;
    }

    private static int shade(int c, float k) {
        int r = Math.min(255, Math.round((c >> 16 & 0xFF) * k));
        int g = Math.min(255, Math.round((c >> 8 & 0xFF) * k));
        int b = Math.min(255, Math.round((c & 0xFF) * k));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 0xFF) * (1 - t) + (b >> 16 & 0xFF) * t);
        int g = Math.round((a >> 8 & 0xFF) * (1 - t) + (b >> 8 & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static int argb(int abgr) {
        return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
    }

    private static int abgr(int argb) {
        return argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
    }

    private record Cached(ResourceLocation source, ResourceLocation nude, int sex) {
    }
}
