package dev.advsword.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.advsword.AdvSword;
import dev.advsword.Config;
import dev.advsword.Payloads;
import dev.advsword.Walls;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class AdvSwordClient implements ClientModInitializer {
    private static KeyMapping wallKey;
    private boolean sentHeld, wasJumping, needsRelease;
    private double fallSpeed;
    private boolean sliding;

    @Override
    public void onInitializeClient() {
        Animations.load();
        KeyMapping.Category category = KeyMapping.Category.register(AdvSword.id("main"));
        wallKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.advsword.wall", InputConstants.KEY_V, category));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.State.TYPE, (payload, context) ->
                Animations.set(payload.entityId(), payload.attached(), payload.wallYaw()));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            Animations.PLAYERS.clear();
            sentHeld = sliding = needsRelease = false;
            return;
        }
        if (mc.isPaused()) return;
        Animations.tick();

        boolean down = wallKey.isDown();
        if (!down) needsRelease = false;
        boolean held = down && !needsRelease;
        boolean jumping = mc.options.keyJump.isDown();
        Animations.Anim anim = Animations.PLAYERS.get(p.getId());
        boolean attached = anim != null && anim.attached && held && Walls.canHold(p);
        boolean jumped = false;

        if (attached) {
            Direction dir = Direction.fromYRot(anim.wallYaw);
            if (jumping && !wasJumping) {
                Config c = Config.INSTANCE;
                p.setDeltaMovement(-dir.getStepX() * c.wallJumpAway, c.wallJumpUp, -dir.getStepZ() * c.wallJumpAway);
                Animations.set(p.getId(), false, anim.wallYaw);
                jumped = true;
                needsRelease = true;
                held = false;
                sliding = false;
            } else if (Walls.isWall(p, dir)) {
                if (!sliding) fallSpeed = Math.max(0, -p.getDeltaMovement().y);
                sliding = true;
                double[] f = Walls.friction(p.level().getBlockState(Walls.contact(p, dir)));
                fallSpeed += (f[0] - fallSpeed) * f[1];
                // Empurra de leve contra a parede para manter o contato.
                p.setDeltaMovement(dir.getStepX() * 0.08, -fallSpeed, dir.getStepZ() * 0.08);
                p.resetFallDistance();
            }
        } else {
            sliding = false;
        }
        wasJumping = jumping;

        if (held != sentHeld || jumped) {
            ClientPlayNetworking.send(new Payloads.Input(held, jumped));
            sentHeld = held;
        }

        // Gira o tronco de todos os jogadores cravados em direcao a parede.
        Animations.PLAYERS.forEach((id, a) -> {
            Entity e = mc.level.getEntity(id);
            if (a.attached && e instanceof LivingEntity living) {
                living.yBodyRotO = living.yBodyRot;
                living.yBodyRot = net.minecraft.util.Mth.rotLerp(0.5F, living.yBodyRot, a.wallYaw);
            }
        });
    }
}
