package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.SoloConfig;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;
import java.util.Optional;

/** The few things the lib needs from the mod loader. */
@ApiStatus.Internal
public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        //? if fabric {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        //?} else {
        /*return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
        *///?}
    }

    public static boolean isDevelopment() {
        //? if fabric {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment();
        //?} else {
        /*return !net.neoforged.fml.loading.FMLEnvironment.isProduction();
        *///?}
    }

    /** The display name the mod gives itself, if it's loaded. */
    public static Optional<String> modName(String modId) {
        //? if fabric {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getName());
        //?} else {
        /*var mods = net.neoforged.fml.ModList.get();
        if (mods == null) return Optional.empty();
        return mods.getModContainerById(modId).map(mod -> mod.getModInfo().getDisplayName());
        *///?}
    }

    /**
     * Puts the config behind the mod list's config button. Mod Menu asks for screens itself, NeoForge
     * needs one registered on the mod, unless the mod registered its own.
     */
    public static void offerScreen(SoloConfig config) {
        //? if neoforge {
        /*var mods = net.neoforged.fml.ModList.get();
        if (mods == null) return;
        mods.getModContainerById(config.id()).ifPresent(container -> {
            var factory = net.neoforged.neoforge.client.gui.IConfigScreenFactory.class;
            if (container.getCustomExtension(factory).isEmpty()) {
                container.registerExtensionPoint(factory, (mod, parent) -> config.screen(parent));
            }
        });
        *///?}
    }
}
