package me.micahcode.soloconfiglib.mixin;

import me.micahcode.soloconfiglib.impl.SoloConfigLibClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// saves and toasts once per tick, done here so the lib doesn't need fabric api
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void soloconfiglib$endTick(CallbackInfo ci) {
        SoloConfigLibClient.endTick((Minecraft) (Object) this);
    }
}
