package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.impl.screen.ConfigScreen;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;

/** Work done once per client tick, on every loader. */
@ApiStatus.Internal
public final class ClientEvents {
    private ClientEvents() {
    }

    public static void endTick(Minecraft minecraft) {
        Registry.flush();
        Toasts.show(minecraft);
        if (minecraft.gui.screen() instanceof ConfigScreen) Lang.reportMissing();
    }
}
