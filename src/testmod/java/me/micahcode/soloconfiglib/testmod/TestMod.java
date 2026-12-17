package me.micahcode.soloconfiglib.testmod;

import me.micahcode.soloconfiglib.impl.LibSettings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class TestMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category.register(TestConfig.KEYS.id());
        KeyMappingHelper.registerKeyMapping(TestConfig.OPEN_KEY);
        TestConfig.CONFIG.load();
        DevShots.init(Minecraft.getInstance());
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            DevShots.tick(minecraft);
            while (TestConfig.OPEN_KEY.consumeClick()) {
                // shift + K opens the lib's own settings
                if (minecraft.hasShiftDown()) LibSettings.CONFIG.open();
                else TestConfig.CONFIG.open();
            }
        });
    }
}
