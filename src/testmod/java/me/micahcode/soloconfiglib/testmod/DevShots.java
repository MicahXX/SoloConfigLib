package me.micahcode.soloconfiglib.testmod;

import me.micahcode.soloconfiglib.impl.Keys;
import me.micahcode.soloconfiglib.impl.LibSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.nio.file.Files;
import java.util.List;

/**
 * Dev only: with a file called scltest-shots in the run folder, walks through the test screen and
 * takes a screenshot of every step, then closes the game.
 */
final class DevShots {
    private static final int STEP = 30;

    private static final List<Runnable> STEPS = List.of(
            () -> TestConfig.CONFIG.open(),
            DevShots::shot,
            () -> TestConfig.LOOK.setPending(TestConfig.Look.VANILLA),
            DevShots::shot,
            () -> TestConfig.LOOK.setPending(TestConfig.Look.DEEPSLATE),
            DevShots::shot,
            () -> TestConfig.LOOK.setPending(TestConfig.Look.GOLD),
            () -> press(Keys.DOWN, 5),
            () -> press(Keys.ENTER, 1),
            DevShots::shot,
            () -> press(Keys.DOWN, 2),
            () -> press(Keys.ENTER, 1),
            DevShots::shot,
            () -> press(Keys.ESCAPE, 1),
            () -> press(Keys.TAB, 1),
            () -> press(Keys.DOWN, 1),
            () -> press(Keys.ENTER, 1),
            DevShots::shot,
            () -> press(Keys.ESCAPE, 1),
            () -> type("op"),
            DevShots::shot,
            () -> press(Keys.ESCAPE, 2),
            () -> press(Keys.TAB, 1),
            DevShots::shot,
            () -> press(Keys.TAB, 1),
            DevShots::shot,
            () -> press(Keys.ESCAPE, 1),
            DevShots::shot,
            () -> LibSettings.CONFIG.open(),
            DevShots::shot,
            () -> Minecraft.getInstance().stop()
    );

    private static boolean enabled;
    private static int ticks = -1;
    private static int step;

    private DevShots() {
    }

    static void init(Minecraft minecraft) {
        enabled = Files.exists(minecraft.gameDirectory.toPath().resolve("scltest-shots"));
    }

    static void tick(Minecraft minecraft) {
        if (!enabled || step >= STEPS.size()) return;
        if (ticks < 0) {
            if (minecraft.gui.overlay() == null && minecraft.gui.screen() != null) ticks = 0;
            return;
        }
        if (++ticks % STEP == 0) STEPS.get(step++).run();
    }

    private static void shot() {
        Screenshot.grab(Minecraft.getInstance(), false);
    }

    private static void press(int key, int times) {
        var screen = Minecraft.getInstance().gui.screen();
        for (int i = 0; i < times && screen != null; i++) screen.keyPressed(new KeyEvent(key, 0, 0, false));
    }

    private static void type(String text) {
        var screen = Minecraft.getInstance().gui.screen();
        if (screen != null) text.codePoints().forEach(cp -> screen.charTyped(new CharacterEvent(cp)));
    }
}
