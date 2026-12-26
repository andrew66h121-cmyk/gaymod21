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
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Male and female player bodies, using the same muscle proportions as the original physique. */
public final class BodyMesh {
    private static final float LEVEL = 2.0F;
    private static final float MAX = 4.0F;

    private BodyMesh() {
    }

    public static void draw(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                            PlayerModel<AbstractClientPlayer> model, BodyClient.Look look, float pt) {
        boolean female = look.sex() == BodyState.FEMALE;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        ResourceLocation texture = look.nude() ? NudeSkin.of(player, look.sex()) : player.getSkin().texture();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(texture));
        float m = LEVEL / MAX;
        float chest = Mth.lerp(m, female ? -0.1F : 0.0F, female ? 0.2F : 0.7F);
        float depth = Mth.lerp(m, 0.0F, female ? 0.15F : 0.45F);
        float waist = female ? Mth.lerp(m, -0.55F, -0.45F) : Mth.lerp(m, 0.0F, -0.4F);
        float hips = female ? Mth.lerp(m, 0.0F, 0.1F) : 0.0F;
        float upper = Mth.lerp(m, 0.0F, female ? 0.28F : 0.42F);
        float fore = Mth.lerp(m, 0.0F, female ? 0.1F : 0.16F);
        float thigh = female ? Mth.lerp(m, 0.05F, 0.25F) : Mth.lerp(m, 0.0F, 0.28F);
        float hip = thigh * 0.7F;
        float shoulder = chest + upper * 0.6F;
        float bounceChest = Bounce.chest(player, pt) * (female ? 1.15F : 0.55F);
        float bounceButt = Bounce.butt(player, pt) * (female ? 1.0F : 0.7F);
        int arm = slim ? 3 : 4;

        part(ps, model.body, () -> {
            if (female) {
                box(ps, vc, light, -4.0F - chest, 0.0F, -2.0F - depth, 8.0F + chest * 2.0F, 5.0F, 4.0F + depth, 16, 16, 8, 5, 4, 0);
                box(ps, vc, light, -4.0F - chest, 5.0F, -2.0F, 8.0F + chest * 2.0F, 5.0F, 4.0F, 16, 16, 8, 5, 4, 5);
                box(ps, vc, light, -4.0F - hips, 10.0F, -2.0F - hips, 8.0F + hips * 2.0F, 2.0F, 4.0F + hips, 16, 16, 8, 2, 4, 10);
            } else {
                box(ps, vc, light, -4.0F - chest, 0.0F, -2.0F - depth, 8.0F + chest * 2.0F, 6.0F, 4.0F + depth, 16, 16, 8, 6, 4, 0);
                box(ps, vc, light, -4.0F - waist, 6.0F, -2.0F, 8.0F + waist * 2.0F, 6.0F, 4.0F, 16, 16, 8, 6, 4, 6);
            }
            float chestDrop = bounceChest * 0.7F;
            float chestOut = bounceChest * 0.45F;
            if (female) {
                box(ps, vc, light, -3.6F, 1.1F + chestDrop, -4.3F - depth - chestOut, 3.2F, 3.2F, 2.4F, 20, 22, 3, 3, 2, 0);
                box(ps, vc, light, 0.4F, 1.1F + chestDrop, -4.3F - depth - chestOut, 3.2F, 3.2F, 2.4F, 23, 22, 3, 3, 2, 0);
            } else {
                box(ps, vc, light, -3.8F - chest, 0.6F + chestDrop, -3.4F - depth - chestOut, 7.6F + chest * 2.0F, 3.4F, 1.6F, 20, 21, 8, 3, 2, 0);
            }
            float buttDrop = bounceButt * 0.55F;
            float buttOut = bounceButt * 0.4F;
            float buttW = female ? 4.2F : 3.6F;
            box(ps, vc, light, -buttW, 8.2F + buttDrop, 2.0F + buttOut, buttW - 0.15F, 3.4F, 2.2F + (female ? 0.4F : 0.0F), 28, 26, 4, 3, 2, 0);
            box(ps, vc, light, 0.15F, 8.2F + buttDrop, 2.0F + buttOut, buttW - 0.15F, 3.4F, 2.2F + (female ? 0.4F : 0.0F), 32, 26, 4, 3, 2, 0);
            if (look.nude()) {
                genitals(ps, vc, light, player, female, bounceButt);
            }
        });

        limb(ps, model.rightArm, vc, light, true, arm, shoulder, upper, fore);
        limb(ps, model.leftArm, vc, light, false, arm, shoulder, upper, fore);
        leg(ps, model.rightLeg, vc, light, true, hip, thigh);
        leg(ps, model.leftLeg, vc, light, false, hip, thigh);

        if (!look.nude()) {
            clothes(ps, buffers, light, player, model, female, slim, chest, depth, waist, hips, shoulder, upper, hip, thigh, arm);
        }
    }

    private static void genitals(PoseStack ps, VertexConsumer vc, int light, AbstractClientPlayer player, boolean female, float bounce) {
        BodyClient.Look look = BodyClient.look(player);
        float sway = bounce * 0.25F;
        if (female) {
            box(ps, vc, light, -1.1F, 10.4F + sway, -2.7F, 2.2F, 1.6F, 1.1F, 56, 20, 2, 2, 1, 0);
            box(ps, vc, light, -0.35F, 10.6F + sway, -3.0F, 0.7F, 1.2F, 0.4F, 56, 16, 1, 1, 1, 0);
        } else {
            float scale = look.size() >= BodyState.SIZE_MIN ? (look.size() - 1) / 4.0F : NudeSkin.penisScale(player);
            // Player is 32 pixels tall. Even size 5 stays under half a block.
            float length = 1.8F + scale * 2.4F;
            float thick = 1.0F + scale * 0.7F;
            float x = -thick / 2.0F;
            box(ps, vc, light, x, 10.3F + sway, -2.0F - length, thick, thick, length, 56, 20, 2, 3, 2, 0);
            box(ps, vc, light, x - 0.15F, 10.15F + sway, -2.35F - length, thick + 0.3F, thick + 0.3F, 0.7F, 56, 16, 2, 2, 1, 0);
            box(ps, vc, light, -1.5F, 11.3F + sway, -2.6F, 1.3F, 1.3F, 1.2F, 56, 22, 1, 1, 1, 0);
            box(ps, vc, light, 0.2F, 11.3F + sway, -2.6F, 1.3F, 1.3F, 1.2F, 58, 22, 1, 1, 1, 0);
        }
    }

    private static void clothes(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> model,
                                boolean female, boolean slim, float chest, float depth, float waist, float hips, float shoulder, float upper, float hip, float thigh, int arm) {
        ResourceLocation texture = player.getSkin().texture();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(texture));
        if (model.jacket.visible) {
            part(ps, model.body, () -> box(ps, vc, light, -4.25F - chest, -0.25F, -2.25F - depth, 8.5F + chest * 2.0F, female ? 10.5F : 12.5F, 4.5F + depth, 16, 32, 8, 12, 4, 0));
        }
        if (model.rightSleeve.visible) {
            sleeve(ps, model.rightArm, vc, light, true, arm, shoulder, upper);
        }
        if (model.leftSleeve.visible) {
            sleeve(ps, model.leftArm, vc, light, false, arm, shoulder, upper);
        }
        if (model.rightPants.visible) {
            pants(ps, model.rightLeg, vc, light, true, hip, thigh);
        }
        if (model.leftPants.visible) {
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
            box(ps, vc, light, x, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, u, v, 4, 6, 4, 6);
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
