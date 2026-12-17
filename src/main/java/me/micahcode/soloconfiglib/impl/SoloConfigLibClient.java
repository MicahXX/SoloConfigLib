package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.impl.screen.ConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class SoloConfigLibClient implements ClientModInitializer {
    private static boolean entrypointsLoaded;

    @Override
    public void onInitializeClient() {
        LibSettings.init();
        loadEntrypoints();
    }

    /**
     * Mods can list their config under the "soloconfiglib" entrypoint, like
     * {@code "com.example.MyConfig::CONFIG"}, to get a Mod Menu button without their own integration.
     */
    public static synchronized void loadEntrypoints() {
        if (entrypointsLoaded) return;
        entrypointsLoaded = true;
        for (EntrypointContainer<SoloConfig> container : FabricLoader.getInstance().getEntrypointContainers("soloconfiglib", SoloConfig.class)) {
            try {
                container.getEntrypoint();
            } catch (RuntimeException e) {
                SoloConfig.LOGGER.error("Couldn't load the config of {}", container.getProvider().getMetadata().getId(), e);
            }
        }
    }

    public static void endTick(Minecraft minecraft) {
        Registry.flush();
        Toasts.show(minecraft);
        if (minecraft.gui.screen() instanceof ConfigScreen) Lang.reportMissing();
    }
}
