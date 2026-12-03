package com.fakie.wildcard.client.mixin;

import com.fakie.wildcard.client.TaskSelector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void wildcard$clickTaskSelector(long handle, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        if (action != 1) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.gui.screen() instanceof CreateWorldScreen screen)) {
            return;
        }

        MouseHandler self = (MouseHandler) (Object) this;
        double mouseX = MouseHandler.getScaledXPos(minecraft.getWindow(), self.xpos());
        double mouseY = MouseHandler.getScaledYPos(minecraft.getWindow(), self.ypos());
        if (TaskSelector.click(mouseX, mouseY, buttonInfo.button(), screen)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            ci.cancel();
        }
    }
}
