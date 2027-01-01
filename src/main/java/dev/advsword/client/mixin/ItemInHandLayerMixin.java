package dev.advsword.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.advsword.client.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Terceira pessoa: gira a espada na mao (ja no referencial do item; +Y = frente, +Z = cima). */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void advsword$rotateSword(CallbackInfo ci, @Local(argsOnly = true) HumanoidArm arm,
                                      @Local(argsOnly = true) PoseStack pose,
                                      @Local(argsOnly = true) net.minecraft.client.renderer.entity.state.ArmedEntityRenderState state) {
        if (!(state instanceof AvatarRenderState avatar) || arm != state.mainArm) return;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        float angle = 0F;
        Animations.Anim anim = Animations.PLAYERS.get(avatar.id);
        Animations.Swing swing = Animations.SWINGS.get(avatar.id);
        if (anim != null) {
            angle = Animations.pose(anim, partial)[13] * Animations.weight(anim, partial);
        } else if (swing != null) {
            angle = Animations.swingPose(swing, partial)[13] * Animations.swingWeight(swing, partial);
        }
        if (angle != 0F) pose.rotateDegrees(Axis.XP, (float) Math.toDegrees(angle));
    }
}
