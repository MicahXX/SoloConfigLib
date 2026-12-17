package me.micahcode.soloconfiglib.mixin;

import me.micahcode.soloconfiglib.impl.MenuButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// on the first frame, not in init, so buttons Fabric mods add after init are already there
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Shadow
    protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void soloconfiglib$menuButton(CallbackInfo ci) {
        MenuButton.beforeRender((Screen) (Object) this, widget -> addRenderableWidget(widget));
    }
}
