package dev.advsword;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AdvSword implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("advsword");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("advsword", path);
    }

    private static final class Session {
        final Direction dir;
        int ticks;
        Session(Direction dir) { this.dir = dir; }
    }

    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, Boolean> held = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Input.TYPE, Payloads.Input.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.State.TYPE, Payloads.State.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payloads.Input.TYPE, (payload, context) -> {
            ServerPlayer p = context.player();
            held.put(p.getUUID(), payload.held());
            if (payload.jumped() && sessions.containsKey(p.getUUID())) {
                stop(p);
                p.resetFallDistance();
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) tick(p);
            held.keySet().removeIf(u -> server.getPlayerList().getPlayer(u) == null);
            sessions.keySet().removeIf(u -> server.getPlayerList().getPlayer(u) == null);
        });
    }

    private void tick(ServerPlayer p) {
        boolean wants = held.getOrDefault(p.getUUID(), false);
        Session s = sessions.get(p.getUUID());

        if (s == null) {
            // fallDistance e acumulada pelo servidor a cada movimento; yo ja foi igualado a Y neste ponto do tick.
            if (!wants || !Walls.canHold(p) || p.fallDistance <= 0) return;
            Direction dir = Walls.find(p);
            if (dir == null) return;
            s = new Session(dir);
            sessions.put(p.getUUID(), s);
            send(p, new Payloads.State(p.getId(), true, dir.toYRot()));
            impact(p, dir, 14);
            return;
        }

        if (!wants || !Walls.canHold(p) || !Walls.isWall(p, s.dir)) {
            stop(p);
            return;
        }

        s.ticks++;
        p.resetFallDistance();
        if (s.ticks % 10 == 0) send(p, new Payloads.State(p.getId(), true, s.dir.toYRot()));
        if (s.ticks % Math.max(1, Config.INSTANCE.ticksPerDurability) == 0) {
            p.getMainHandItem().hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
        }
        impact(p, s.dir, s.ticks % 3 == 0 ? 3 : 0);
    }

    private void impact(ServerPlayer p, Direction dir, int debris) {
        ServerLevel level = (ServerLevel) p.level();
        BlockPos pos = Walls.contact(p, dir);
        BlockState state = level.getBlockState(pos);
        // Ponto na face do bloco, do lado do jogador.
        double x = dir.getStepX() == 0 ? p.getX() : pos.getX() + (dir.getStepX() > 0 ? -0.02 : 1.02);
        double z = dir.getStepZ() == 0 ? p.getZ() : pos.getZ() + (dir.getStepZ() > 0 ? -0.02 : 1.02);
        double y = p.getY() + 0.85;

        level.sendParticles(ParticleTypes.CRIT, x, y, z, 2, 0.04, 0.08, 0.04, 0.15);
        if (debris > 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y, z, debris, 0.08, 0.1, 0.08, 0.05);
            level.playSound(null, x, y, z, state.getSoundType().getHitSound(), SoundSource.PLAYERS, 0.8F, 0.7F);
        }
        if (p.tickCount % 4 == 0) {
            level.playSound(null, x, y, z, SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.25F, 1.6F);
        }
    }

    private void stop(ServerPlayer p) {
        Session s = sessions.remove(p.getUUID());
        if (s != null) send(p, new Payloads.State(p.getId(), false, s.dir.toYRot()));
    }

    private void send(ServerPlayer p, Payloads.State state) {
        ServerPlayNetworking.send(p, state);
        for (ServerPlayer other : PlayerLookup.tracking(p)) {
            if (other != p) ServerPlayNetworking.send(other, state);
        }
    }
}
