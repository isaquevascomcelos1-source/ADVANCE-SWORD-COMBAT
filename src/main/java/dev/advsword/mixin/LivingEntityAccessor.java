package dev.advsword.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("attackStrengthTicker") int advsword$getAttackTicker();
    @Accessor("attackStrengthTicker") void advsword$setAttackTicker(int value);
}
