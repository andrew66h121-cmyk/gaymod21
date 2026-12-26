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
    private static final Map<UUID, Cached> DETAIL = new ConcurrentHashMap<>();

    private NudeSkin() {
    }

    public static void clear() {
        CACHE.clear();
        DETAIL.clear();
    }

    /** Separate atlas for genitals, tinted from the face, so the body skin stays readable. */
    public static ResourceLocation detail(AbstractClientPlayer player) {
        ResourceLocation skin = player.getSkin().texture();
        Cached old = DETAIL.get(player.getUUID());
        if (old != null && old.source.equals(skin)) {
            return old.nude;
        }
        int[] pixels = read(skin);
        int tone = pixels == null ? 0xFFC68662 : faceTone(pixels);
        NativeImage image = new NativeImage(64, 64, true);
        int shaft = shade(tone, 0.84F);
        int glans = shade(tone, 0.70F);
        int ridge = shade(tone, 0.62F);
        int sack = shade(tone, 0.78F);
        int vein = shade(tone, 0.68F);
        fill(image, 0, 0, 28, 16, shaft);
        fill(image, 12, 0, 24, 8, ridge);
        fill(image, 16, 0, 24, 8, glans);
        fill(image, 0, 8, 12, 16, sack);
        for (int y = 1; y < 14; y++) {
            image.setPixelRGBA(2, y, abgr(vein));
            image.setPixelRGBA(6, y, abgr(shade(shaft, 1.06F)));
        }
        fill(image, 0, 16, 16, 24, shade(tone, 0.80F));
        fill(image, 8, 16, 12, 20, shade(tone, 0.66F));
        fill(image, 12, 16, 16, 20, shade(tone, 0.74F));
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CuerposMod.MODID, "detail/" + player.getUUID().toString().replace("-", ""));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        DETAIL.put(player.getUUID(), new Cached(skin, id, 0));
        return id;
    }

    private static void fill(NativeImage image, int x0, int y0, int x1, int y1, int argb) {
        int abgr = abgr(argb);
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int grain = ((x * 5 + y * 11) % 4) - 1;
                image.setPixelRGBA(x, y, abgr(shade(argb, 1.0F + grain * 0.02F)));
            }
        }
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
        shadeBody(px, tone, sex);
        if (sex == BodyState.FEMALE) {
            int blush = mix(tone, 0xFF965046, 0.42F);
            int under = shade(tone, 0.78F);
            dot(px, 21, 23, shade(tone, 1.06F));
            dot(px, 26, 23, shade(tone, 1.06F));
            dot(px, 22, 24, blush);
            dot(px, 25, 24, blush);
            dot(px, 21, 25, under);
            dot(px, 22, 25, under);
            dot(px, 25, 25, under);
            dot(px, 26, 25, under);
            dot(px, 23, 28, shade(tone, 0.86F));
            dot(px, 24, 28, shade(tone, 0.86F));
            dot(px, 23, 30, mix(tone, 0xFF78323C, 0.4F));
            dot(px, 24, 30, mix(tone, 0xFF78323C, 0.4F));
        } else {
            dot(px, 22, 23, shade(tone, 0.9F));
            dot(px, 25, 23, shade(tone, 0.9F));
            int line = shade(tone, 0.68F);
            for (int y = 22; y <= 27; y++) {
                dot(px, 23, y, line);
                dot(px, 24, y, shade(tone, 0.92F));
            }
            dot(px, 21, 25, line);
            dot(px, 22, 25, line);
            dot(px, 25, 25, line);
            dot(px, 26, 25, line);
            dot(px, 21, 27, line);
            dot(px, 22, 27, line);
            dot(px, 25, 27, line);
            dot(px, 26, 27, line);
            dot(px, 23, 28, shade(tone, 0.68F));
            dot(px, 24, 28, shade(tone, 0.68F));
            int hair = shade(tone, 0.42F);
            for (int x = 21; x <= 26; x++) {
                dot(px, x, 29, hair);
            }
            dot(px, 22, 30, hair);
            dot(px, 25, 30, hair);
            dot(px, 23, 30, shade(tone, 0.88F));
            dot(px, 24, 30, shade(tone, 0.88F));
        }
        // Back shading so the spine and shoulder blades read on the nude body.
        int back = shade(tone, 0.88F);
        for (int y = 21; y <= 30; y++) {
            dot(px, 35, y, back);
            dot(px, 34, y, shade(tone, 0.94F));
            dot(px, 36, y, shade(tone, 0.94F));
        }
        dot(px, 33, 22, shade(tone, 1.04F));
        dot(px, 37, 22, shade(tone, 1.04F));
        dot(px, 33, 23, back);
        dot(px, 37, 23, back);
        // Unused corner of a 64x64 skin. Genitals use the face tone, a bit darker.
        int genital = shade(tone, 0.82F);
        int tip = shade(tone, 0.72F);
        for (int y = 16; y < 32; y++) {
            for (int x = 56; x < 64; x++) {
                px[y * 64 + x] = y < 20 ? tip : genital;
            }
        }
    }

    private static void shadeBody(int[] px, int tone, int sex) {
        int light = shade(tone, 1.1F);
        int mid = shade(tone, 0.94F);
        int dark = shade(tone, 0.8F);
        for (int y = 20; y <= 31; y++) {
            dot(px, 20, y, dark);
            dot(px, 27, y, dark);
            if (y <= 22) {
                dot(px, 21, y, light);
                dot(px, 26, y, light);
            }
        }
        for (int x = 21; x <= 26; x++) {
            dot(px, x, 20, light);
            dot(px, x, 31, mid);
        }
        if (sex == BodyState.FEMALE) {
            for (int x = 22; x <= 25; x++) {
                dot(px, x, 26, mid);
                dot(px, x, 27, shade(tone, 0.9F));
            }
        } else {
            dot(px, 21, 22, light);
            dot(px, 26, 22, light);
            dot(px, 22, 22, shade(tone, 1.03F));
            dot(px, 25, 22, shade(tone, 1.03F));
        }
        // Arms and legs get a light ridge so the muscle reads at a distance.
        for (int y = 21; y <= 30; y++) {
            dot(px, 45, y, y < 26 ? light : mid);
            dot(px, 37, y, y < 26 ? light : mid);
            dot(px, 5, y, y < 26 ? light : mid);
            dot(px, 21, y + 32, y < 26 ? light : mid);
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
