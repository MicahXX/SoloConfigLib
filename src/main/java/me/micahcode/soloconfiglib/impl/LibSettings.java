package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.Group;
import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.option.BooleanOption;
import me.micahcode.soloconfiglib.api.option.ChoiceOption;
import me.micahcode.soloconfiglib.api.option.NumberOption;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/** The player's settings for all SoloConfigLib screens, built with the lib itself. */
@ApiStatus.Internal
public final class LibSettings {
    public enum ThemeChoice {
        MOD(null), VANILLA(Theme.VANILLA), DEEPSLATE(Theme.DEEPSLATE), GOLD(Theme.GOLD);

        private final Theme theme;

        ThemeChoice(Theme theme) {
            this.theme = theme;
        }
    }

    public static final SoloConfig CONFIG = SoloConfig.of("soloconfiglib");

    private static final Group LOOK = CONFIG.category("screens").group("look");
    public static final ChoiceOption<ThemeChoice> THEME = LOOK.choice("theme", ThemeChoice.MOD)
            .swatches(choice -> choice.theme == null ? null
                    : List.of(choice.theme.mainPanel() & 0xFFFFFF, choice.theme.faceTop() & 0xFFFFFF, choice.theme.accent() & 0xFFFFFF));
    public static final BooleanOption FOLLOW_HIGH_CONTRAST = LOOK.toggle("followHighContrast", true);

    private static final Group FEEL = CONFIG.category("screens").group("feel");
    public static final NumberOption<Integer> SOUND_VOLUME = FEEL.slider("soundVolume", 100, 0, 100).step(5).unit("%");
    public static final BooleanOption REDUCED_MOTION = FEEL.toggle("reducedMotion", false);

    private static final Group BEHAVIOR = CONFIG.category("screens").group("behavior");
    public static final BooleanOption TYPE_TO_SEARCH = BEHAVIOR.toggle("typeToSearch", true);
    public static final BooleanOption ASK_BEFORE_DISCARD = BEHAVIOR.toggle("askBeforeDiscard", true);
    public static final BooleanOption MENU_BUTTON = BEHAVIOR.toggle("menuButton", true);

    private LibSettings() {
    }

    public static void init() {
        CONFIG.theme(Theme.VANILLA);
    }

    public static Theme themeFor(Theme own) {
        if (FOLLOW_HIGH_CONTRAST.pending() && highContrast()) return Theme.VANILLA;
        Theme chosen = THEME.pending().theme;
        return chosen != null ? chosen : own;
    }

    /** 0 to 1 */
    public static float soundVolume() {
        return SOUND_VOLUME.pending() / 100f;
    }

    public static boolean reducedMotion() {
        return REDUCED_MOTION.pending();
    }

    public static boolean typeToSearch() {
        return TYPE_TO_SEARCH.pending();
    }

    public static boolean askBeforeDiscard() {
        return ASK_BEFORE_DISCARD.pending();
    }

    public static boolean showMenuButton() {
        return MENU_BUTTON.get();
    }

    private static boolean highContrast() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.options != null && minecraft.options.highContrast().get();
    }
}
