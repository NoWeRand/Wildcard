package com.fakie.wildcard.mixin;

import com.fakie.wildcard.logic.CardEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    private static final ThreadLocal<Boolean> WILDCARD_APPLYING_DAMAGE = ThreadLocal.withInitial(() -> false);

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void wildcard$modifyIncomingDamage(ServerLevel level, DamageSource source, float damage,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (WILDCARD_APPLYING_DAMAGE.get()) {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        float modified = CardEngine.modifyIncomingDamage(self, source, damage);
        if (modified == damage) {
            return;
        }

        WILDCARD_APPLYING_DAMAGE.set(true);
        try {
            cir.setReturnValue(self.hurtServer(level, source, modified));
        } finally {
            WILDCARD_APPLYING_DAMAGE.set(false);
        }
    }
}
