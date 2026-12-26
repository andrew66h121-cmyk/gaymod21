package com.cuerpos.client;

import com.cuerpos.BodyState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws the custom body while the player pose is still applied. */
public class BodyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public BodyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        BodyClient.Look look = BodyClient.look(player);
        if (look.sex() == BodyState.UNSET || player.isSpectator() || player.isInvisible()) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        if (look.training()) {
            float lift = (Mth.sin(age * 0.16F) + 1.0F) / 2.0F;
            model.rightArm.xRot = model.leftArm.xRot = -Mth.lerp(lift, 2.35F, 3.05F);
            model.rightArm.yRot = model.leftArm.yRot = 0.0F;
            model.rightArm.zRot = -0.05F;
            model.leftArm.zRot = 0.05F;
        }
        BodyMesh.draw(ps, buffers, light, player, model, look, partialTick);
        if (look.training()) {
            float pitch = model.rightArm.xRot;
            ps.pushPose();
            ps.translate(0.0F, (2.0F + 10.0F * Mth.cos(pitch)) / 16.0F, 10.0F * Mth.sin(pitch) / 16.0F);
            ps.mulPose(Axis.YP.rotationDegrees(180.0F));
            Minecraft.getInstance().getItemRenderer().renderStatic(
                com.cuerpos.ModContent.BARBELL.get().getDefaultInstance(),
                ItemDisplayContext.NONE,
                light,
                OverlayTexture.NO_OVERLAY,
                ps,
                buffers,
                player.level(),
                player.getId()
            );
            ps.popPose();
        }
    }
}
