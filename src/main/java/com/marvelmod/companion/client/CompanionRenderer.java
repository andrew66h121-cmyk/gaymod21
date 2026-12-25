package com.marvelmod.companion.client;

import com.marvelmod.client.Physique;
import com.marvelmod.companion.CompanionEntity;
import com.marvelmod.companion.CompanionKind;
import com.marvelmod.gym.GymData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Draws a companion with the same Physique mesh the players use. */
public class CompanionRenderer extends HumanoidMobRenderer<CompanionEntity, CompanionModel> {
    private static final int SEX_MALE = 1;
    private static final int SEX_FEMALE = 2;
    private static final float SIT_DROP = 0.6F;

    private final CompanionKind kind;
    private final ResourceLocation[] skins = new ResourceLocation[CompanionEntity.OUTFITS];
    private final Physique[] bodies = new Physique[CompanionEntity.OUTFITS];

    public CompanionRenderer(EntityRendererProvider.Context ctx, CompanionKind kind) {
        super(ctx, new CompanionModel(ctx.bakeLayer(kind.female ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), kind.female), 0.5F);
        this.kind = kind;
        for (int i = 0; i < skins.length; i++) {
            skins[i] = ResourceLocation.fromNamespaceAndPath("anto_companions", "textures/entity/" + kind.id() + "_" + i + ".png");
        }
        addLayer(new BodyLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CompanionEntity e) {
        return skins[e.outfit()];
    }

    /** Null when the skin could not be read; the plain player model is drawn then. */
    private Physique body(CompanionEntity e) {
        int i = e.outfit();
        if (bodies[i] == null) {
            bodies[i] = Physique.create("companion_" + kind.id() + "_" + i, kind.female ? SEX_FEMALE : SEX_MALE,
                GymData.MAX_LEVEL * kind.build, false, kind.female, false, skins[i]);
        }
        return bodies[i];
    }

    @Override
    public void render(CompanionEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        boolean plain = e.isInvisible() || body(e) == null;
        show(plain);
        ps.pushPose();
        if (e.isInSittingPose()) {
            ps.translate(0.0F, -SIT_DROP, 0.0F);
        }
        try {
            super.render(e, yaw, pt, ps, buffers, light);
        } finally {
            ps.popPose();
            show(true);
        }
    }

    private void show(boolean on) {
        CompanionModel m = getModel();
        m.body.visible = m.rightArm.visible = m.leftArm.visible = m.rightLeg.visible = m.leftLeg.visible = on;
        m.jacket.visible = m.rightSleeve.visible = m.leftSleeve.visible = m.rightPants.visible = m.leftPants.visible = on;
        m.hat.visible = on;
    }

    private final class BodyLayer extends RenderLayer<CompanionEntity, CompanionModel> {
        BodyLayer(RenderLayerParent<CompanionEntity, CompanionModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource buffers, int light, CompanionEntity e, float limbSwing, float limbSwingAmount,
                           float pt, float age, float headYaw, float headPitch) {
            Physique body = e.isInvisible() ? null : body(e);
            if (body == null) {
                return;
            }
            CompanionModel model = getParentModel();
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(body.texture));
            int overlay = LivingEntityRenderer.getOverlayCoords(e, 0.0F);
            for (int layer = 0; layer < 2; layer++) {
                for (int part = 0; part < Physique.PARTS; part++) {
                    ps.pushPose();
                    part(model, part).translateAndRotate(ps);
                    if (part == Physique.CHEST) {
                        body.toChest(ps);
                    }
                    body.render(ps, vc, part, layer, light, overlay, 0.0F);
                    ps.popPose();
                }
            }
            ps.pushPose();
            model.head.translateAndRotate(ps);
            body.renderHair(ps, vc, light, overlay, 0.0F, 0.0F);
            ps.popPose();
        }

        private static ModelPart part(PlayerModel<?> m, int part) {
            return switch (part) {
                case Physique.RIGHT_ARM -> m.rightArm;
                case Physique.LEFT_ARM -> m.leftArm;
                case Physique.RIGHT_LEG -> m.rightLeg;
                case Physique.LEFT_LEG -> m.leftLeg;
                default -> m.body;
            };
        }
    }
}
