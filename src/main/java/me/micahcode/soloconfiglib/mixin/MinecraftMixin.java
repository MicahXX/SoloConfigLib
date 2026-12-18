package me.micahcode.soloconfiglib.mixin;

import me.micahcode.soloconfiglib.impl.ClientEvents;
import me.micahcode.soloconfiglib.impl.Registry;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// saves and toasts once per tick, a mixin works the same on every loader
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void soloconfiglib$endTick(CallbackInfo ci) {
        ClientEvents.endTick((Minecraft) (Object) this);
    }

    // no tick comes after this, so values set while quitting are written here
    @Inject(method = "close", at = @At("HEAD"))
    private void soloconfiglib$saveOnExit(CallbackInfo ci) {
        Registry.flush();
    }
}
