package com.fakie.wildcard.client.mixin;

import com.fakie.wildcard.client.TaskSelector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public class CreateWorldScreenMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void wildcard$renderTaskSelector(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a,
                                              CallbackInfo ci) {
        TaskSelector.render(graphics, (Screen) (Object) this, mouseX, mouseY);
    }
}
