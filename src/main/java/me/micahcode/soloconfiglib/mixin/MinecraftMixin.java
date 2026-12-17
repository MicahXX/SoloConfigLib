package me.micahcode.soloconfiglib.mixin;

import me.micahcode.soloconfiglib.impl.ClientEvents;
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
}
