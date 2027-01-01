package dev.advsword.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.advsword.client.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Primeira pessoa: gira a espada em torno da mao, apontando para a parede.
 * Usa so o PoseStack do metodo, para depender o minimo possivel da assinatura.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void advsword$push(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose,
                               @Local(argsOnly = true) net.minecraft.world.InteractionHand hand) {
        pose.pushPose();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || hand != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Animations.Anim anim = Animations.PLAYERS.get(mc.player.getId());
        if (anim == null) {
            Animations.Swing swing = Animations.SWINGS.get(mc.player.getId());
            if (swing == null) return;
            float[] p = Animations.swingPose(swing, partial);
            float s = Animations.swingWeight(swing, partial);
            pose.translate(p[1] * 0.35F * s, (-p[0] - 1.4F) * 0.22F * s, -0.1F * s);
            pose.translate(0.56F, -0.52F, -0.72F);
            pose.rotateDegrees(Axis.YP, -p[1] * 35F * s);
            pose.rotateDegrees(Axis.ZP, p[1] * 40F * s);
            pose.rotateDegrees(Axis.XP, (p[0] + 1.0F) * 40F * s);
            pose.translate(-0.56F, 0.52F, -0.0F + 0.72F);
            return;
        }

        float w = Animations.weight(anim, partial);
        float arm = Animations.pose(anim, partial)[0]; // xRot do braco: recuo e estocada
        float side = Mth.clamp(Mth.wrapDegrees(anim.wallYaw - mc.player.getViewYRot(partial)), -80F, 80F);
        float windUp = Mth.clamp((-arm - 0.35F) / 2F, 0F, 1F);

        pose.translate(Mth.sin(side * Mth.DEG_TO_RAD) * 0.3F * w, windUp * 0.35F * w, (windUp * 0.25F - 0.2F) * w);
        pose.translate(0.56F, -0.52F, -0.72F);
        pose.rotateDegrees(Axis.YP, -side * w);
        pose.rotateDegrees(Axis.XP, (-75F + windUp * 110F) * w);
        if (anim.attached) pose.translate(0F, Mth.sin((mc.player.tickCount + partial) * 2.6F) * 0.012F * w, 0F);
        pose.translate(-0.56F, 0.52F, 0.72F);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void advsword$pop(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
