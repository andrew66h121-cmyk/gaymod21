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

/** Broad male V-taper and hourglass female body, built from the Minecraft player pivots. */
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
        // Muscle thickens the same figure. Normal already has the finished shape.
        float chest = Mth.lerp(m, female ? 0.06F : 0.28F, female ? 0.28F : 0.78F);
        float depth = Mth.lerp(m, female ? 0.08F : 0.16F, female ? 0.26F : 0.42F);
        float waist = female ? Mth.lerp(m, 0.0F, 0.1F) : Mth.lerp(m, 0.0F, 0.18F);
        float hips = female ? Mth.lerp(m, 0.18F, 0.42F) : Mth.lerp(m, 0.04F, 0.2F);
        float upper = Mth.lerp(m, female ? 0.02F : 0.22F, female ? 0.16F : 0.55F);
        float fore = Mth.lerp(m, 0.0F, female ? 0.06F : 0.16F);
        float thigh = female ? Mth.lerp(m, 0.28F, 0.46F) : Mth.lerp(m, 0.12F, 0.32F);
        float hip = thigh * (female ? 0.55F : 0.32F) + (female ? 0.38F : 0.1F);
        // Wide male shoulders need the arms a little farther out. Female arms stay on the narrower chest.
        float shoulder = female ? -0.42F + upper * 0.08F : 0.62F + upper * 0.12F;
        float bounceChest = Bounce.chest(player, pt) * (female ? 1.15F : 0.4F);
        float bounceButt = Bounce.butt(player, pt) * (female ? 1.0F : 0.55F);
        int arm = slim ? 3 : 4;

        part(ps, model.body, () -> {
            float chestDrop = bounceChest * 0.45F;
            float chestOut = bounceChest * 0.3F;
            float buttDrop = bounceButt * 0.35F;
            float buttOut = bounceButt * 0.28F;
            box(ps, body, light, -1.35F, -0.7F, -1.35F, 2.7F, 1.15F, 2.7F, 20, 16, 3, 1, 3, 0);
            if (female) {
                femaleTorso(ps, body, light, chest, depth, waist, hips, chestDrop, chestOut, buttDrop, buttOut);
            } else {
                maleTorso(ps, body, light, chest, depth, waist, hips, chestDrop, chestOut, buttDrop, buttOut);
            }
            if (look.nude()) {
                // A second texture ends the body buffer. Limbs have to start it again.
                genitals(ps, buffers, light, player, female, bounceButt);
            }
        });

        // Genitals switch buffers, which finishes the body consumer. Ask for it again before the limbs.
        VertexConsumer vc = look.nude() ? buffers.getBuffer(RenderType.entityTranslucent(texture)) : body;
        limb(ps, model.rightArm, vc, light, true, arm, shoulder, upper, fore, female);
        limb(ps, model.leftArm, vc, light, false, arm, shoulder, upper, fore, female);
        leg(ps, model.rightLeg, vc, light, true, hip, thigh, female);
        leg(ps, model.leftLeg, vc, light, false, hip, thigh, female);

        if (!look.nude()) {
            clothes(ps, buffers, light, player, model, female, slim, chest, depth, waist, hips, shoulder, upper, hip, thigh, arm);
        }
    }

    private static void maleTorso(PoseStack ps, VertexConsumer body, int light, float chest, float depth, float waist, float hips,
                                  float chestDrop, float chestOut, float buttDrop, float buttOut) {
        // Chest is wide and deep. The waist cuts in, then the hips stay athletic.
        box(ps, body, light, -5.7F - chest, 0.0F, -2.55F - depth * 0.35F, 11.4F + chest * 2.0F, 5.15F, 5.05F + depth * 0.5F, 16, 16, 8, 5, 4, 0);
        box(ps, body, light, -3.15F - waist, 4.9F, -1.9F - depth * 0.12F, 6.3F + waist * 2.0F, 3.25F, 3.75F + depth * 0.18F, 16, 16, 8, 3, 4, 5);
        box(ps, body, light, -4.25F - hips, 7.9F, -2.25F, 8.5F + hips * 2.0F, 4.1F, 4.5F, 16, 16, 8, 4, 4, 8);
        box(ps, body, light, -6.55F - chest, 0.05F, -2.35F, 1.55F, 2.7F, 4.6F, 16, 16, 2, 3, 4, 0);
        box(ps, body, light, 5.0F + chest, 0.05F, -2.35F, 1.55F, 2.7F, 4.6F, 28, 16, 2, 3, 4, 0);
        box(ps, body, light, -4.85F - chest * 0.4F, 1.85F + chestDrop, -3.85F - depth - chestOut, 4.45F, 2.85F, 1.45F, 20, 22, 4, 3, 1, 0);
        box(ps, body, light, 0.4F, 1.85F + chestDrop, -3.85F - depth - chestOut, 4.45F, 2.85F, 1.45F, 24, 22, 4, 3, 1, 0);
        box(ps, body, light, -4.35F - chest * 0.3F, 3.55F + chestDrop, -3.45F - depth - chestOut, 3.7F, 1.15F, 1.05F, 20, 25, 4, 1, 1, 0);
        box(ps, body, light, 0.65F, 3.55F + chestDrop, -3.45F - depth - chestOut, 3.7F, 1.15F, 1.05F, 24, 25, 4, 1, 1, 0);
        box(ps, body, light, -4.55F - chest, 4.55F, 1.85F, 3.3F, 2.4F, 1.15F, 32, 20, 3, 2, 1, 0);
        box(ps, body, light, 1.25F + chest * 0.2F, 4.55F, 1.85F, 3.3F, 2.4F, 1.15F, 36, 20, 3, 2, 1, 0);
        for (int row = 0; row < 3; row++) {
            float y = 5.2F + row * 0.95F;
            box(ps, body, light, -2.55F - waist * 0.3F, y, -2.35F - depth * 0.1F, 2.15F, 0.78F, 0.55F, 21, 25, 2, 1, 1, 0);
            box(ps, body, light, 0.4F + waist * 0.3F, y, -2.35F - depth * 0.1F, 2.15F, 0.78F, 0.55F, 25, 25, 2, 1, 1, 0);
        }
        box(ps, body, light, -3.85F - hips, 8.25F + buttDrop, 2.05F + buttOut, 3.5F + hips, 3.05F, 1.7F, 32, 26, 3, 3, 2, 0);
        box(ps, body, light, 0.35F, 8.25F + buttDrop, 2.05F + buttOut, 3.5F + hips, 3.05F, 1.7F, 36, 26, 3, 3, 2, 0);
    }

    private static void femaleTorso(PoseStack ps, VertexConsumer body, int light, float chest, float depth, float waist, float hips,
                                    float chestDrop, float chestOut, float buttDrop, float buttOut) {
        // Narrow ribs, a cut waist, and hips wider than the chest.
        box(ps, body, light, -4.05F - chest, 0.0F, -2.15F - depth * 0.2F, 8.1F + chest * 2.0F, 3.7F, 4.25F + depth * 0.35F, 16, 16, 8, 4, 4, 0);
        box(ps, body, light, -2.15F - waist, 3.5F, -1.45F, 4.3F + waist * 2.0F, 3.7F, 2.85F, 16, 16, 8, 4, 4, 4);
        box(ps, body, light, -5.55F - hips, 7.0F, -2.35F, 11.1F + hips * 2.0F, 5.0F, 4.85F, 16, 16, 8, 5, 4, 7);
        box(ps, body, light, -4.55F - chest, 0.1F, -2.05F, 0.85F, 1.8F, 3.9F, 16, 16, 1, 2, 4, 0);
        box(ps, body, light, 3.7F + chest, 0.1F, -2.05F, 0.85F, 1.8F, 3.9F, 28, 16, 1, 2, 4, 0);
        box(ps, body, light, -3.7F, 0.95F + chestDrop, -4.7F - depth - chestOut, 3.35F, 2.85F, 2.65F, 20, 22, 3, 3, 2, 0);
        box(ps, body, light, 0.35F, 0.95F + chestDrop, -4.7F - depth - chestOut, 3.35F, 2.85F, 2.65F, 24, 22, 3, 3, 2, 0);
        box(ps, body, light, -3.3F, 1.4F + chestDrop, -6.05F - depth - chestOut, 2.65F, 2.15F, 1.55F, 20, 25, 3, 2, 1, 0);
        box(ps, body, light, 0.65F, 1.4F + chestDrop, -6.05F - depth - chestOut, 2.65F, 2.15F, 1.55F, 24, 25, 3, 2, 1, 0);
        box(ps, body, light, -2.75F, 1.85F + chestDrop, -6.85F - depth - chestOut, 1.7F, 1.35F, 0.95F, 21, 27, 2, 1, 1, 0);
        box(ps, body, light, 1.05F, 1.85F + chestDrop, -6.85F - depth - chestOut, 1.7F, 1.35F, 0.95F, 25, 27, 2, 1, 1, 0);
        box(ps, body, light, -5.35F - hips, 7.35F + buttDrop, 2.15F + buttOut, 4.85F + hips, 3.7F, 2.7F, 32, 26, 4, 4, 2, 0);
        box(ps, body, light, 0.5F, 7.35F + buttDrop, 2.15F + buttOut, 4.85F + hips, 3.7F, 2.7F, 36, 26, 4, 4, 2, 0);
        box(ps, body, light, -4.7F - hips, 8.05F + buttDrop, 4.55F + buttOut, 4.05F + hips, 2.45F, 1.35F, 32, 29, 4, 2, 1, 0);
        box(ps, body, light, 0.65F, 8.05F + buttDrop, 4.55F + buttOut, 4.05F + hips, 2.45F, 1.35F, 36, 29, 4, 2, 1, 0);
    }

    private static void genitals(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player, boolean female, float bounce) {
        BodyClient.Look look = BodyClient.look(player);
        float sway = bounce * 0.25F;
        VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucent(NudeSkin.detail(player)));
        if (female) {
            box(ps, skin, light, -1.25F, 10.15F + sway, -2.6F, 2.5F, 1.95F, 0.95F, 0, 16, 3, 2, 1, 0);
            box(ps, skin, light, -1.5F, 10.3F + sway, -2.9F, 0.65F, 1.65F, 0.65F, 4, 16, 1, 2, 1, 0);
            box(ps, skin, light, 0.85F, 10.3F + sway, -2.9F, 0.65F, 1.65F, 0.65F, 6, 16, 1, 2, 1, 0);
            box(ps, skin, light, -0.8F, 10.4F + sway, -3.1F, 0.42F, 1.45F, 0.42F, 8, 16, 1, 2, 1, 0);
            box(ps, skin, light, 0.38F, 10.4F + sway, -3.1F, 0.42F, 1.45F, 0.42F, 10, 16, 1, 2, 1, 0);
            box(ps, skin, light, -0.26F, 10.3F + sway, -3.22F, 0.52F, 0.65F, 0.38F, 12, 16, 1, 1, 1, 0);
            box(ps, skin, light, -0.2F, 11.1F + sway, -3.18F, 0.4F, 0.65F, 0.32F, 14, 16, 1, 1, 1, 0);
        } else {
            float scale = look.size() >= BodyState.SIZE_MIN ? (look.size() - 1) / 4.0F : NudeSkin.penisScale(player);
            // The penis points forward. Size 5 stays under half a block (8 pixels).
            float length = 2.6F + scale * 4.0F;
            float thick = 1.15F + scale * 0.8F;
            float drop = 0.12F + scale * 0.18F;
            float x = -thick / 2.0F;
            float y = 10.0F + sway;
            box(ps, skin, light, x - 0.15F, y - 0.1F, -2.2F, thick + 0.3F, thick + 0.25F, 0.7F, 0, 0, 2, 2, 1, 0);
            box(ps, skin, light, x, y + drop * 0.25F, -2.05F - length * 0.55F, thick, thick * 0.92F, length * 0.55F, 4, 0, 2, 3, 2, 0);
            box(ps, skin, light, x + 0.08F, y + drop * 0.7F, -2.05F - length, thick - 0.16F, thick * 0.86F, length * 0.5F, 8, 0, 2, 3, 2, 0);
            box(ps, skin, light, x - 0.22F, y + drop * 0.62F, -2.2F - length, thick + 0.44F, thick + 0.2F, 0.45F, 12, 0, 3, 3, 1, 0);
            box(ps, skin, light, x - 0.08F, y + drop * 0.7F, -2.6F - length, thick + 0.16F, thick + 0.05F, 0.7F, 16, 0, 2, 2, 1, 0);
            box(ps, skin, light, x + 0.12F, y + drop * 0.85F, -2.9F - length, thick - 0.24F, thick - 0.2F, 0.4F, 20, 0, 2, 2, 1, 0);
            box(ps, skin, light, -0.12F, y + thick * 0.7F + drop * 0.4F, -2.15F - length * 0.7F, 0.24F, 0.22F, length * 0.45F, 24, 0, 1, 1, 2, 0);
            box(ps, skin, light, -1.65F, 11.1F + sway, -2.75F, 1.4F, 1.5F, 1.3F, 0, 8, 2, 2, 2, 0);
            box(ps, skin, light, 0.25F, 11.15F + sway, -2.7F, 1.35F, 1.45F, 1.25F, 4, 8, 2, 2, 2, 0);
            box(ps, skin, light, -0.5F, 11.5F + sway, -2.5F, 1.0F, 0.65F, 0.85F, 8, 8, 1, 1, 1, 0);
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
                    box(ps, vc, light, -4.3F - chest, -0.2F, -2.4F - depth * 0.2F, 8.6F + chest * 2.0F, 3.95F, 4.75F + depth * 0.35F, 16, 32, 8, 4, 4, 0);
                    box(ps, vc, light, -3.95F, 0.75F, -7.15F - depth, 7.9F, 3.35F, 4.7F + depth, 16, 36, 8, 3, 4, 0);
                    box(ps, vc, light, -2.4F - waist, 3.35F, -1.7F, 4.8F + waist * 2.0F, 3.95F, 3.35F, 16, 32, 8, 4, 4, 4);
                    box(ps, vc, light, -5.8F - hips, 6.85F, -2.6F, 11.6F + hips * 2.0F, 5.35F, 5.4F, 16, 32, 8, 5, 4, 7);
                    box(ps, vc, light, -5.6F - hips, 7.2F, 2.0F, 11.2F + hips * 2.0F, 4.05F, 4.15F, 16, 44, 8, 4, 4, 0);
                } else {
                    box(ps, vc, light, -5.95F - chest, -0.25F, -2.8F - depth * 0.35F, 11.9F + chest * 2.0F, 5.45F, 5.55F + depth * 0.5F, 16, 32, 8, 5, 4, 0);
                    box(ps, vc, light, -3.4F - waist, 4.75F, -2.15F - depth * 0.12F, 6.8F + waist * 2.0F, 3.5F, 4.25F + depth * 0.18F, 16, 32, 8, 3, 4, 5);
                    box(ps, vc, light, -4.5F - hips, 7.75F, -2.5F, 9.0F + hips * 2.0F, 4.45F, 5.0F, 16, 32, 8, 4, 4, 8);
                    box(ps, vc, light, -4.1F - hips, 8.1F, 1.9F, 8.2F + hips * 2.0F, 3.4F, 2.25F, 16, 44, 8, 3, 2, 0);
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

    private static void limb(PoseStack ps, ModelPart arm, VertexConsumer vc, int light, boolean right, int width, float shoulder, float upper, float fore, boolean female) {
        float x = right ? -(width - 1) - shoulder : -1.0F + shoulder;
        int u = right ? 40 : 32;
        int v = right ? 16 : 48;
        float slim = female ? 0.2F : 0.0F;
        part(ps, arm, () -> {
            box(ps, vc, light, x - 0.55F - upper, -2.35F - upper, -2.4F - upper, width + 1.1F + upper * 2.0F - slim, 3.35F, 4.8F + upper * 2.0F, u, v, width, 3, 4, 0);
            box(ps, vc, light, x - 0.15F - upper, 0.75F, -2.15F - upper, width + 0.3F + upper * 2.0F - slim, 5.05F, 4.3F + upper * 2.0F, u, v, width, 5, 4, 3);
            box(ps, vc, light, x + 0.18F - fore, 5.55F, -1.9F - fore, width - 0.36F + fore * 2.0F - slim * 0.5F, 4.3F, 3.8F + fore * 2.0F, u, v, width, 4, 4, 8);
            box(ps, vc, light, x + 0.32F, 9.65F, -1.7F, width - 0.64F - slim * 0.4F, 2.45F, 3.4F, u, v, width, 2, 4, 10);
        });
    }

    private static void sleeve(PoseStack ps, ModelPart arm, VertexConsumer vc, int light, boolean right, int width, float shoulder, float upper) {
        float x = right ? -(width - 1) - shoulder : -1.0F + shoulder;
        int u = right ? 40 : 48;
        int v = right ? 32 : 48;
        part(ps, arm, () -> box(ps, vc, light, x - upper - 0.7F, -2.5F - upper, -2.55F - upper, width + 1.4F + upper * 2.0F, 12.7F, 5.1F + upper * 2.0F, u, v, width, 12, 4, 0));
    }

    private static void leg(PoseStack ps, ModelPart leg, VertexConsumer vc, int light, boolean right, float hip, float thigh, boolean female) {
        float x = right ? -2.0F - hip : -2.0F + hip;
        int u = right ? 0 : 16;
        int v = right ? 16 : 48;
        float seat = female ? 0.2F : 0.0F;
        part(ps, leg, () -> {
            box(ps, vc, light, x - thigh, -0.2F, -2.25F - thigh, 4.0F + thigh * 2.0F, 6.2F, 4.5F + thigh * 2.0F + seat, u, v, 4, 6, 4, 0);
            box(ps, vc, light, x + 0.18F - thigh * 0.15F, 5.7F, -2.0F - thigh * 0.1F, 3.64F + thigh * 0.3F, 3.15F, 3.85F + thigh * 0.2F, u, v, 4, 3, 4, 6);
            box(ps, vc, light, x - 0.05F - thigh * 0.08F, 8.55F, -2.15F - thigh * 0.2F, 4.1F + thigh * 0.16F, 2.0F, 4.35F + thigh * 0.35F, u, v, 4, 2, 4, 9);
            box(ps, vc, light, x - 0.08F, 10.2F, -2.9F, 4.16F, 1.8F, 5.2F, u, v, 4, 2, 4, 10);
        });
    }

    private static void pants(PoseStack ps, ModelPart leg, VertexConsumer vc, int light, boolean right, float hip, float thigh) {
        float x = right ? -2.0F - hip : -2.0F + hip;
        int u = right ? 0 : 0;
        int v = right ? 32 : 48;
        part(ps, leg, () -> box(ps, vc, light, x - thigh - 0.3F, -0.35F - thigh, -2.45F - thigh, 4.6F + thigh * 2.0F, 12.6F, 4.9F + thigh * 2.0F, u, v, 4, 12, 4, 0));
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
