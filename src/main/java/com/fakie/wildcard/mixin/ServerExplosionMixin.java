package com.fakie.wildcard.mixin;

import com.fakie.wildcard.logic.CardEngine;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    /** E2 — "БА-БАХ!": the explosion radius is doubled. */
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static float wildcard$doubleExplosionRadius(float radius) {
        return CardEngine.isExplosionBoostActive() ? radius * 2.0F : radius;
    }
}
