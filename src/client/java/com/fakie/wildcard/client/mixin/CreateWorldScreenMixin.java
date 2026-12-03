package com.fakie.wildcard.client.mixin;

import com.fakie.wildcard.client.TaskSelector;
import com.fakie.wildcard.task.GlobalTask;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public class CreateWorldScreenMixin {
    @Unique
    private CycleButton<GlobalTask> wildcard$taskButton;

    @Inject(method = "init", at = @At("TAIL"))
    private void wildcard$addTaskButton(CallbackInfo ci) {
        this.wildcard$taskButton = TaskSelector.createButton();
        ((ScreenInvoker) (Object) this).wildcard$addRenderableWidget(this.wildcard$taskButton);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void wildcard$positionTaskButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a,
                                             CallbackInfo ci) {
        if (this.wildcard$taskButton != null) {
            TaskSelector.positionUnder((Screen) (Object) this, this.wildcard$taskButton);
        }
    }
}
