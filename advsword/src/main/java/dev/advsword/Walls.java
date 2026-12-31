package dev.advsword;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/** Regras compartilhadas entre cliente e servidor. */
public final class Walls {
    public static final TagKey<Item> WALL_SWORDS = TagKey.create(Registries.ITEM, AdvSword.id("wall_swords"));
    private static final double REACH = 0.65; // meia largura do jogador (0.3) + folga

    public static boolean canHold(Player p) {
        return Config.INSTANCE.wallSwordEnabled
                && p.isAlive() && !p.isSpectator() && !p.getAbilities().flying
                && !p.onGround() && !p.isInWater() && !p.isPassenger() && !p.isFallFlying()
                && (p.getMainHandItem().is(WALL_SWORDS) || p.getMainHandItem().is(ItemTags.SWORDS));
    }

    public static BlockPos contact(Player p, Direction dir) {
        return BlockPos.containing(p.getX() + dir.getStepX() * REACH, p.getY() + 1.0, p.getZ() + dir.getStepZ() * REACH);
    }

    public static boolean isWall(Player p, Direction dir) {
        BlockPos pos = contact(p, dir);
        return p.level().getBlockState(pos).isFaceSturdy(p.level(), pos, dir.getOpposite());
    }

    /** Parede mais proxima da direcao do olhar, ou null. */
    public static Direction find(Player p) {
        Direction best = null;
        double bestDiff = 360;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!isWall(p, d)) continue;
            double diff = Math.abs(net.minecraft.util.Mth.wrapDegrees(d.toYRot() - p.getYRot()));
            if (diff < bestDiff) { best = d; bestDiff = diff; }
        }
        return best;
    }

    /** {velocidade final, frenagem} */
    public static double[] friction(BlockState s) {
        Config c = Config.INSTANCE;
        if (s.is(BlockTags.ICE)) return new double[]{c.iceSpeed, c.iceBrake};
        if (s.is(BlockTags.MINEABLE_WITH_PICKAXE)) return new double[]{c.stoneSpeed, c.stoneBrake};
        if (s.is(BlockTags.MINEABLE_WITH_AXE)) return new double[]{c.woodSpeed, c.woodBrake};
        if (s.is(BlockTags.MINEABLE_WITH_SHOVEL)) return new double[]{c.softSpeed, c.softBrake};
        return new double[]{c.defaultSpeed, c.defaultBrake};
    }
}
