package com.marvelmod.companion.client;

import com.marvelmod.companion.CompanionEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class CompanionModel extends PlayerModel<CompanionEntity> {
    public CompanionModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(CompanionEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        riding |= e.isInSittingPose();
        super.setupAnim(e, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        switch (e.emote()) {
            case CompanionEntity.EMOTE_WAVE -> {
                rightArm.xRot = -0.2F;
                rightArm.yRot = 0.0F;
                rightArm.zRot = 2.5F + 0.3F * Mth.sin(age * 0.5F);
            }
            case CompanionEntity.EMOTE_HUG -> {
                rightArm.xRot = leftArm.xRot = -1.35F;
                rightArm.yRot = -0.45F + 0.05F * Mth.sin(age * 0.2F);
                leftArm.yRot = -rightArm.yRot;
                rightArm.zRot = leftArm.zRot = 0.0F;
            }
            default -> {
                return;
            }
        }
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }
}
