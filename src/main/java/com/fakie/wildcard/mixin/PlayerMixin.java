package com.fakie.wildcard.mixin;

import com.fakie.wildcard.logic.CardEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    /** E26 — every block breaks at one constant speed, like a log by hand. */
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void wildcard$uniformBreakSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (self.level() instanceof ServerLevel level && CardEngine.hasCard(level, "E26")) {
            cir.setReturnValue(1.0F);
        }
    }
}
