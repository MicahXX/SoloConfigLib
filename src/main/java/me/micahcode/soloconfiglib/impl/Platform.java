package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.SoloConfig;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;
import java.util.Optional;

/** The few things the lib needs from the mod loader. */
@ApiStatus.Internal
public final class Platform {
    private static boolean declaredLoaded;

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
     * Loads the configs mods list for the lib, the "soloconfiglib" entrypoint on Fabric and a mod
     * property of the same name on NeoForge, both like {@code "com.example.MyConfig::CONFIG"}.
     */
    public static synchronized void loadDeclaredConfigs() {
        //? if fabric {
        SoloConfigLibClient.loadEntrypoints();
        //?} else {
        /*if (declaredLoaded) return;
        var mods = net.neoforged.fml.ModList.get();
        if (mods == null) return;
        declaredLoaded = true;
        for (var mod : mods.getMods()) {
            if (!(mod.getModProperties().get("soloconfiglib") instanceof String reference)) continue;
            try {
                int split = reference.indexOf("::");
                Class<?> owner = Class.forName(split < 0 ? reference : reference.substring(0, split), true, Platform.class.getClassLoader());
                if (split >= 0) owner.getField(reference.substring(split + 2)).get(null);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                SoloConfig.LOGGER.error("Couldn't load the config of {}", mod.getModId(), e);
            }
        }
        *///?}
    }

    public static Optional<String> modIconPath(String modId) {
        //? if fabric {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(modId)
                .flatMap(mod -> mod.getMetadata().getIconPath(64));
        //?} else {
        /*var mods = net.neoforged.fml.ModList.get();
        if (mods == null) return Optional.empty();
        return mods.getModContainerById(modId).flatMap(mod ->
                // newer neoforge versions have their own key for square icons
                mod.getModInfo().getConfig().<String>getConfigElement("iconFile").or(() -> mod.getModInfo().getLogoFile()));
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
