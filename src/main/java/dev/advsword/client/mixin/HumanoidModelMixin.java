package dev.advsword.client.mixin;

import dev.advsword.client.Animations;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Terceira pessoa. Aplicado em HumanoidModel para que a armadura acompanhe o corpo. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void advsword$pose(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar)) return;
        float partial = net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Animations.Swing swing = Animations.SWINGS.get(avatar.id);
        Animations.Anim anim = Animations.PLAYERS.get(avatar.id);
        if (anim == null) {
            if (swing != null) advsword$apply(Animations.swingPose(swing, partial), Animations.swingWeight(swing, partial));
            return;
        }

        float w = Animations.weight(anim, partial);
        float[] p = Animations.pose(anim, partial);

        advsword$apply(p, w);
        // Balanco sutil das pernas durante o deslizamento.
        if (anim.attached) {
            float sway = Mth.sin(state.ageInTicks * 0.6F) * 0.06F * w;
            rightLeg.xRot += sway;
            leftLeg.xRot -= sway;
            rightArm.xRot += Mth.sin(state.ageInTicks * 2.6F) * 0.035F * w;
            body.zRot = Mth.sin(state.ageInTicks * 1.9F) * 0.02F * w;
        }
        head.xRot += p[12] * w;
    }

    private void advsword$apply(float[] p, float w) {
        advsword$blend(rightArm, p[0], p[1], p[2], w);
        advsword$blend(leftArm, p[3], p[4], p[5], w);
        body.xRot = Mth.lerp(w, body.xRot, p[6]);
        body.yRot = Mth.lerp(w, body.yRot, p[7]);
        // Os ombros acompanham a torcao do tronco, para o braco nao se soltar.
        rightArm.x = -Mth.cos(body.yRot) * 5F;
        rightArm.z = Mth.sin(body.yRot) * 5F;
        leftArm.x = Mth.cos(body.yRot) * 5F;
        leftArm.z = -Mth.sin(body.yRot) * 5F;
        advsword$blend(rightLeg, p[8], rightLeg.yRot, p[9], w);
        advsword$blend(leftLeg, p[10], leftLeg.yRot, p[11], w);
    }

    private static void advsword$blend(ModelPart part, float x, float y, float z, float w) {
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }
}
