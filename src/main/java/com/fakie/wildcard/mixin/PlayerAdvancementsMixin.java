package com.fakie.wildcard.mixin;

import com.fakie.wildcard.logic.CardEngine;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    @Inject(method = "award", at = @At("RETURN"))
    private void wildcard$onAdvancementAwarded(AdvancementHolder holder, String criterion,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (this.player == null) {
            return;
        }
        if (this.player.getAdvancements().getOrStartProgress(holder).isDone()) {
            CardEngine.onAdvancement(this.player, holder);
        }
    }
}
