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
    private void advsword$push(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.pushPose();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Animations.Anim anim = Animations.PLAYERS.get(mc.player.getId());
        if (anim == null) return;

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        float w = Animations.weight(anim, partial);
        float arm = Animations.pose(anim, partial)[0]; // xRot do braco: recuo e estocada
        float side = Mth.clamp(Mth.wrapDegrees(anim.wallYaw - mc.player.getViewYRot(partial)), -80F, 80F);
        float windUp = Mth.clamp((-arm - 0.35F) / 2F, 0F, 1F);

        pose.translate(Mth.sin(side * Mth.DEG_TO_RAD) * 0.3F * w, windUp * 0.35F * w, (windUp * 0.25F - 0.2F) * w);
        pose.translate(0.56F, -0.52F, -0.72F);
        pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(-side * w)));
        pose.mulPose(new org.joml.Matrix4f().rotation(Axis.XP.rotationDegrees((-75F + windUp * 110F) * w)));
        pose.translate(-0.56F, 0.52F, 0.72F);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void advsword$pop(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
