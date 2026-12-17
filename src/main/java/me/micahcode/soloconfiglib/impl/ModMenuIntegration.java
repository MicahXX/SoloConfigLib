package me.micahcode.soloconfiglib.impl;

//? if fabric {
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.micahcode.soloconfiglib.api.SoloConfig;
import org.jetbrains.annotations.ApiStatus;

import java.util.HashMap;
import java.util.Map;

/** Gives every config a Mod Menu button. Only loaded when Mod Menu is installed. */
@ApiStatus.Internal
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return LibSettings.CONFIG::screen;
    }

    @Override
    public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        SoloConfigLibClient.loadEntrypoints();
        Map<String, ConfigScreenFactory<?>> factories = new HashMap<>();
        for (Map.Entry<String, SoloConfig> entry : Registry.byMod().entrySet()) {
            if (entry.getValue() == LibSettings.CONFIG) continue;
            SoloConfig config = entry.getValue();
            factories.put(entry.getKey(), config::screen);
        }
        return factories;
    }
}
//?}
