package com.cuerpos.client;

import com.cuerpos.BodyState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Male and female bodies shaped from the nude side and front sketches. */
public final class BodyMesh {
    private static final float MAX = 4.0F;

    private BodyMesh() {
    }

    public static void draw(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                            PlayerModel<AbstractClientPlayer> model, BodyClient.Look look, float pt) {
        boolean female = look.sex() == BodyState.FEMALE;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        ResourceLocation texture = look.nude() ? NudeSkin.of(player, look.sex()) : player.getSkin().texture();
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(texture));
        float m = Mth.clamp(look.level(), 0.0F, MAX) / MAX;
        if (look.pump()) {
            m = Math.min(1.0F, m + 0.08F);
        }
        // Sketch silhouettes stay readable at Normal. Muscle only adds a little on top.
        float chest = Mth.lerp(m, female ? -0.35F : 0.35F, female ? 0.05F : 0.85F);
        float depth = Mth.lerp(m, female ? 0.05F : 0.2F, female ? 0.2F : 0.55F);
        float waist = female ? Mth.lerp(m, -1.15F, -0.85F) : Mth.lerp(m, -0.15F, -0.45F);
        float hips = female ? Mth.lerp(m, 0.85F, 1.05F) : Mth.lerp(m, 0.05F, 0.2F);
        float upper = Mth.lerp(m, female ? 0.0F : 0.12F, female ? 0.22F : 0.48F);
        float fore = Mth.lerp(m, 0.0F, female ? 0.08F : 0.16F);
        float thigh = female ? Mth.lerp(m, 0.22F, 0.38F) : Mth.lerp(m, 0.04F, 0.28F);
        float hip = thigh * (female ? 0.85F : 0.55F) + (female ? 0.35F : 0.22F);
        float shoulder = chest + upper * 0.6F + (female ? -0.15F : 0.35F);
        float bounceChest = Bounce.chest(player, pt) * (female ? 1.15F : 0.55F);
        float bounceButt = Bounce.butt(player, pt) * (female ? 1.0F : 0.7F);
        int arm = slim ? 3 : 4;

        part(ps, model.body, () -> {
            if (female) {
                // Front sketch: chest, narrower waist, wider hips. Side sketch: bust forward, seat back.
                box(ps, body, light, -3.7F - chest, 0.0F, -2.15F - depth, 7.4F + chest * 2.0F, 4.3F, 4.2F + depth, 16, 16, 8, 5, 4, 0);
                box(ps, body, light, -3.15F - waist * 0.15F, 4.3F, -1.55F, 6.3F + waist * 0.3F, 3.5F, 3.15F, 16, 16, 8, 5, 4, 5);
                box(ps, body, light, -4.0F - hips, 7.8F, -2.35F - hips * 0.25F, 8.0F + hips * 2.0F, 4.2F, 4.7F + hips * 0.45F, 16, 16, 8, 2, 4, 10);
            } else {
                box(ps, body, light, -4.15F - chest, 0.0F, -2.2F - depth, 8.3F + chest * 2.0F, 5.6F, 4.35F + depth, 16, 16, 8, 6, 4, 0);
                box(ps, body, light, -3.85F - waist, 5.6F, -2.0F, 7.7F + waist * 2.0F, 6.4F, 4.05F, 16, 16, 8, 6, 4, 6);
            }
            float chestDrop = bounceChest * 0.7F;
            float chestOut = bounceChest * 0.45F;
            if (female) {
                box(ps, body, light, -3.55F, 0.85F + chestDrop, -5.15F - depth - chestOut, 3.15F, 3.15F, 3.15F, 20, 22, 3, 3, 2, 0);
                box(ps, body, light, 0.4F, 0.85F + chestDrop, -5.15F - depth - chestOut, 3.15F, 3.15F, 3.15F, 23, 22, 3, 3, 2, 0);
            } else {
                box(ps, body, light, -3.85F - chest, 0.45F + chestDrop, -3.15F - depth - chestOut, 3.5F + chest, 2.7F, 1.15F, 20, 21, 4, 3, 2, 0);
                box(ps, body, light, 0.35F, 0.45F + chestDrop, -3.15F - depth - chestOut, 3.5F + chest, 2.7F, 1.15F, 24, 21, 4, 3, 2, 0);
                box(ps, body, light, -2.15F, 4.3F, -2.45F - depth * 0.35F, 4.3F, 1.15F, 0.4F, 22, 26, 4, 1, 1, 0);
                box(ps, body, light, -1.95F, 5.9F, -2.35F, 3.9F, 1.1F, 0.35F, 22, 27, 4, 1, 1, 0);
                box(ps, body, light, -1.75F, 7.4F, -2.28F, 3.5F, 1.1F, 0.32F, 22, 28, 4, 1, 1, 0);
            }
            box(ps, body, light, -1.6F, -0.4F, -1.6F, 3.2F, 1.2F, 3.2F, 20, 16, 3, 1, 3, 0);
            float buttDrop = bounceButt * 0.55F;
            float buttOut = bounceButt * 0.4F;
            float buttW = female ? 4.55F : 3.45F;
            float buttD = female ? 3.15F : 1.85F;
            box(ps, body, light, -buttW, 8.0F + buttDrop, 2.05F + buttOut, buttW - 0.12F, 3.6F, buttD, 28, 26, 4, 3, 2, 0);
            box(ps, body, light, 0.12F, 8.0F + buttDrop, 2.05F + buttOut, buttW - 0.12F, 3.6F, buttD, 32, 26, 4, 3, 2, 0);
            if (look.nude()) {
                // A second texture ends the body buffer. Limbs have to start it again.
                genitals(ps, buffers, light, player, female, bounceButt);
            }
        });

        // Genitals switch buffers, which finishes the body consumer. Ask for it again before the limbs.
        VertexConsumer vc = look.nude() ? buffers.getBuffer(RenderType.entityTranslucent(texture)) : body;
        limb(ps, model.rightArm, vc, light, true, arm, shoulder, upper, fore);
        limb(ps, model.leftArm, vc, light, false, arm, shoulder, upper, fore);
        leg(ps, model.rightLeg, vc, light, true, hip, thigh);
        leg(ps, model.leftLeg, vc, light, false, hip, thigh);

        if (!look.nude()) {
            clothes(ps, buffers, light, player, model, female, slim, chest, depth, waist, hips, shoulder, upper, hip, thigh, arm);
        }
    }

    private static void genitals(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player, boolean female, float bounce) {
        BodyClient.Look look = BodyClient.look(player);
        float sway = bounce * 0.25F;
        VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucent(NudeSkin.detail(player)));
        if (female) {
            box(ps, skin, light, -1.3F, 10.2F + sway, -2.55F, 2.6F, 2.0F, 1.0F, 0, 16, 3, 2, 1, 0);
            box(ps, skin, light, -1.55F, 10.35F + sway, -2.85F, 0.7F, 1.7F, 0.7F, 4, 16, 1, 2, 1, 0);
            box(ps, skin, light, 0.85F, 10.35F + sway, -2.85F, 0.7F, 1.7F, 0.7F, 6, 16, 1, 2, 1, 0);
            box(ps, skin, light, -0.85F, 10.45F + sway, -3.05F, 0.45F, 1.5F, 0.45F, 8, 16, 1, 2, 1, 0);
            box(ps, skin, light, 0.4F, 10.45F + sway, -3.05F, 0.45F, 1.5F, 0.45F, 10, 16, 1, 2, 1, 0);
            box(ps, skin, light, -0.28F, 10.35F + sway, -3.2F, 0.56F, 0.7F, 0.4F, 12, 16, 1, 1, 1, 0);
            box(ps, skin, light, -0.22F, 11.15F + sway, -3.15F, 0.44F, 0.7F, 0.35F, 14, 16, 1, 1, 1, 0);
        } else {
            float scale = look.size() >= BodyState.SIZE_MIN ? (look.size() - 1) / 4.0F : NudeSkin.penisScale(player);
            // Side sketch: the penis points forward. Size 5 stays under half a block (8 pixels).
            float length = 2.6F + scale * 4.0F;
            float thick = 1.15F + scale * 0.8F;
            float drop = 0.12F + scale * 0.18F;
            float x = -thick / 2.0F;
            float y = 10.05F + sway;
            box(ps, skin, light, x - 0.15F, y - 0.1F, -2.15F, thick + 0.3F, thick + 0.25F, 0.7F, 0, 0, 2, 2, 1, 0);
            box(ps, skin, light, x, y + drop * 0.25F, -2.0F - length * 0.55F, thick, thick * 0.92F, length * 0.55F, 4, 0, 2, 3, 2, 0);
            box(ps, skin, light, x + 0.08F, y + drop * 0.7F, -2.0F - length, thick - 0.16F, thick * 0.86F, length * 0.5F, 8, 0, 2, 3, 2, 0);
            box(ps, skin, light, x - 0.22F, y + drop * 0.62F, -2.15F - length, thick + 0.44F, thick + 0.2F, 0.45F, 12, 0, 3, 3, 1, 0);
            box(ps, skin, light, x - 0.08F, y + drop * 0.7F, -2.55F - length, thick + 0.16F, thick + 0.05F, 0.7F, 16, 0, 2, 2, 1, 0);
            box(ps, skin, light, x + 0.12F, y + drop * 0.85F, -2.85F - length, thick - 0.24F, thick - 0.2F, 0.4F, 20, 0, 2, 2, 1, 0);
            box(ps, skin, light, -0.12F, y + thick * 0.7F + drop * 0.4F, -2.1F - length * 0.7F, 0.24F, 0.22F, length * 0.45F, 24, 0, 1, 1, 2, 0);
            box(ps, skin, light, -1.7F, 11.15F + sway, -2.7F, 1.45F, 1.55F, 1.35F, 0, 8, 2, 2, 2, 0);
            box(ps, skin, light, 0.25F, 11.2F + sway, -2.65F, 1.4F, 1.5F, 1.3F, 4, 8, 2, 2, 2, 0);
            box(ps, skin, light, -0.55F, 11.55F + sway, -2.45F, 1.1F, 0.7F, 0.9F, 8, 8, 1, 1, 1, 0);
        }
    }

    private static void clothes(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> model,
                                boolean female, boolean slim, float chest, float depth, float waist, float hips, float shoulder, float upper, float hip, float thigh, int arm) {
        ResourceLocation texture = player.getSkin().texture();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(texture));
        // The player renderer hides these parts before this layer runs, so read the skin options.
        if (player.isModelPartShown(PlayerModelPart.JACKET)) {
            part(ps, model.body, () -> {
                if (female) {
                    box(ps, vc, light, -3.95F - chest, -0.2F, -2.4F - depth, 7.9F + chest * 2.0F, 4.5F, 4.7F + depth, 16, 32, 8, 5, 4, 0);
                    box(ps, vc, light, -3.4F, 4.2F, -1.8F, 6.8F, 3.6F, 3.6F, 16, 37, 8, 4, 4, 0);
                    box(ps, vc, light, -4.3F - hips, 7.7F, -2.6F - hips * 0.25F, 8.6F + hips * 2.0F, 4.6F, 5.2F + hips * 0.45F, 16, 41, 8, 3, 4, 0);
                } else {
                    box(ps, vc, light, -4.4F - chest, -0.25F, -2.45F - depth, 8.8F + chest * 2.0F, 12.4F, 4.7F + depth, 16, 32, 8, 12, 4, 0);
                }
            });
        }
        if (player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)) {
            sleeve(ps, model.rightArm, vc, light, true, arm, shoulder, upper);
        }
        if (player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)) {
            sleeve(ps, model.leftArm, vc, light, false, arm, shoulder, upper);
        }
        if (player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG)) {
            pants(ps, model.rightLeg, vc, light, true, hip, thigh);
        }
        if (player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG)) {
            pants(ps, model.leftLeg, vc, light, false, hip, thigh);
        }
    }

    private static void limb(PoseStack ps, ModelPart arm, VertexConsumer vc, int light, boolean right, int width, float shoulder, float upper, float fore) {
        float x = right ? -width - shoulder : -1.0F + shoulder;
        int u = right ? 40 : 32;
        int v = right ? 16 : 48;
        part(ps, arm, () -> {
            box(ps, vc, light, x - upper, -2.0F - upper, -2.0F - upper, width + upper * 2.0F, 6.0F, 4.0F + upper * 2.0F, u, v, width, 6, 4, 0);
            box(ps, vc, light, x - fore, 4.0F - fore, -2.0F - fore, width + fore * 2.0F, 6.0F, 4.0F + fore * 2.0F, u, v, width, 6, 4, 6);
        });
    }

    private static void sleeve(PoseStack ps, ModelPart arm, VertexConsumer vc, int light, boolean right, int width, float shoulder, float upper) {
        float x = right ? -width - shoulder : -1.0F + shoulder;
        int u = right ? 40 : 48;
        int v = right ? 32 : 48;
        part(ps, arm, () -> box(ps, vc, light, x - upper - 0.25F, -2.25F - upper, -2.25F - upper, width + 0.5F + upper * 2.0F, 12.5F, 4.5F + upper * 2.0F, u, v, width, 12, 4, 0));
    }

    private static void leg(PoseStack ps, ModelPart leg, VertexConsumer vc, int light, boolean right, float hip, float thigh) {
        float x = right ? -2.0F - hip : -2.0F + hip;
        int u = right ? 0 : 16;
        int v = right ? 16 : 48;
        part(ps, leg, () -> {
            box(ps, vc, light, x - thigh, -thigh, -2.0F - thigh, 4.0F + thigh * 2.0F, 6.0F, 4.0F + thigh * 2.0F, u, v, 4, 6, 4, 0);
            box(ps, vc, light, x - thigh * 0.25F, 6.0F, -2.0F - thigh * 0.15F, 4.0F + thigh * 0.5F, 6.0F, 4.0F + thigh * 0.3F, u, v, 4, 6, 4, 6);
        });
    }

    private static void pants(PoseStack ps, ModelPart leg, VertexConsumer vc, int light, boolean right, float hip, float thigh) {
        float x = right ? -2.0F - hip : -2.0F + hip;
        int u = right ? 0 : 0;
        int v = right ? 32 : 48;
        part(ps, leg, () -> box(ps, vc, light, x - thigh - 0.25F, -0.25F - thigh, -2.25F - thigh, 4.5F + thigh * 2.0F, 12.5F, 4.5F + thigh * 2.0F, u, v, 4, 12, 4, 0));
    }

    private static void part(PoseStack ps, ModelPart part, Runnable draw) {
        ps.pushPose();
        part.translateAndRotate(ps);
        draw.run();
        ps.popPose();
    }

    private static void box(PoseStack ps, VertexConsumer vc, int light, float x, float y, float z, float w, float h, float d,
                            int u, int v, int tw, int th, int td, int row) {
        float x1 = x + w;
        float y1 = y + h;
        float z1 = z + d;
        face(ps, vc, light, x, y, z, x, y1, z, x1, y1, z, x1, y, z, u + td, v + td + row, tw, th, 0, 0, -1);
        face(ps, vc, light, x1, y, z1, x1, y1, z1, x, y1, z1, x, y, z1, u + td + tw + td, v + td + row, tw, th, 0, 0, 1);
        face(ps, vc, light, x, y, z1, x, y1, z1, x, y1, z, x, y, z, u, v + td + row, td, th, -1, 0, 0);
        face(ps, vc, light, x1, y, z, x1, y1, z, x1, y1, z1, x1, y, z1, u + td + tw, v + td + row, td, th, 1, 0, 0);
        face(ps, vc, light, x, y, z1, x, y, z, x1, y, z, x1, y, z1, u + td, v, tw, td, 0, -1, 0);
        face(ps, vc, light, x, y1, z, x, y1, z1, x1, y1, z1, x1, y1, z, u + td + tw, v, tw, td, 0, 1, 0);
    }

    private static void face(PoseStack ps, VertexConsumer vc, int light,
                             float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
                             int u, int v, int w, int h, float nx, float ny, float nz) {
        Matrix4f mat = ps.last().pose();
        Vector3f n = ps.last().transformNormal(nx, ny, nz, new Vector3f());
        float u0 = u / 64.0F;
        float v0 = v / 64.0F;
        float u1 = (u + w) / 64.0F;
        float v1 = (v + h) / 64.0F;
        vert(vc, mat, n, x0, y0, z0, u0, v0, light);
        vert(vc, mat, n, x1, y1, z1, u0, v1, light);
        vert(vc, mat, n, x2, y2, z2, u1, v1, light);
        vert(vc, mat, n, x3, y3, z3, u1, v0, light);
    }

    private static void vert(VertexConsumer vc, Matrix4f mat, Vector3f n, float x, float y, float z, float u, float v, int light) {
        Vector3f p = mat.transformPosition(x / 16.0F, y / 16.0F, z / 16.0F, new Vector3f());
        vc.addVertex(p.x, p.y, p.z, 0xFFFFFFFF, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
    }
}
