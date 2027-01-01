package dev.advsword;

import dev.advsword.mixin.LivingEntityAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Combos: o servidor escolhe o golpe e aplica o dano quando a lamina passa. */
public final class Combat {
    public static final int SWING_TICKS = 12, HIT_TICK = 5, COMBO_COUNT = 5;

    private static final class Fighter {
        int combo = -1, lastSwing = -1000;
        Entity target;
        ItemStack weapon;
        int hitIn, strength;
    }

    private static final Map<UUID, Fighter> FIGHTERS = new HashMap<>();
    private static boolean resolving;

    public static boolean isSword(Player p) {
        return p.getMainHandItem().is(ItemTags.SWORDS) || p.getMainHandItem().is(Walls.WALL_SWORDS);
    }

    static void init() {
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Swing.TYPE, Payloads.Swing.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.Combo.TYPE, Payloads.Combo.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payloads.Swing.TYPE, (payload, context) -> swing(context.player()));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (resolving || !Config.INSTANCE.comboEnabled || level.isClientSide() || player.isSpectator()
                    || !isSword(player) || !(entity instanceof LivingEntity)) {
                return InteractionResult.PASS;
            }
            Fighter f = FIGHTERS.computeIfAbsent(player.getUUID(), u -> new Fighter());
            if (f.target == null) {
                f.target = entity;
                f.weapon = player.getMainHandItem();
                f.hitIn = HIT_TICK;
                // Guarda a carga do golpe: o gesto de balancar o braco zera o contador.
                f.strength = ((LivingEntityAccessor) player).advsword$getAttackTicker();
            }
            return InteractionResult.FAIL;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            FIGHTERS.keySet().removeIf(u -> server.getPlayerList().getPlayer(u) == null);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) resolve(p);
        });
    }

    private static void swing(ServerPlayer p) {
        if (!Config.INSTANCE.comboEnabled || p.isSpectator() || !isSword(p)) return;
        Fighter f = FIGHTERS.computeIfAbsent(p.getUUID(), u -> new Fighter());
        int since = p.tickCount - f.lastSwing;
        if (since >= 0 && since < SWING_TICKS - 4) return;
        f.combo = since >= 0 && since <= SWING_TICKS + 10 ? (f.combo + 1) % COMBO_COUNT : 0;
        f.lastSwing = p.tickCount;

        Payloads.Combo packet = new Payloads.Combo(p.getId(), f.combo);
        ServerPlayNetworking.send(p, packet);
        for (ServerPlayer other : PlayerLookup.tracking(p)) {
            if (other != p) ServerPlayNetworking.send(other, packet);
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.6F, 0.9F + f.combo * 0.1F);
    }

    private static void resolve(ServerPlayer p) {
        Fighter f = FIGHTERS.get(p.getUUID());
        if (f == null || f.target == null || --f.hitIn > 0) return;
        Entity target = f.target;
        f.target = null;
        if (!p.isAlive() || !target.isAlive() || target.level() != p.level()
                || p.getMainHandItem() != f.weapon || p.distanceTo(target) > 6.0F) {
            return;
        }
        ((LivingEntityAccessor) p).advsword$setAttackTicker(f.strength + HIT_TICK);
        resolving = true;
        try {
            p.attack(target);
        } finally {
            resolving = false;
        }
    }
}
