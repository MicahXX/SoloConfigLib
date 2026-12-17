package me.micahcode.soloconfiglib.testmod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.Codec;
import me.micahcode.soloconfiglib.api.Group;
import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Widget;
import me.micahcode.soloconfiglib.api.option.BooleanOption;
import me.micahcode.soloconfiglib.api.option.ChoiceOption;
import me.micahcode.soloconfiglib.api.option.ColorOption;
import me.micahcode.soloconfiglib.api.option.KeybindOption;
import me.micahcode.soloconfiglib.api.option.ListOption;
import me.micahcode.soloconfiglib.api.option.NumberOption;
import me.micahcode.soloconfiglib.api.option.TextOption;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

import java.util.List;

/** Every option type once, so the whole lib can be tried in one screen. */
public final class TestConfig {
    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    public enum Look { VANILLA, DEEPSLATE, GOLD }

    public enum Food { APPLE, BREAD, CAKE, COOKIE, GOLDEN_CARROT }

    public static final KeyMapping.Category KEYS = new KeyMapping.Category(Identifier.fromNamespaceAndPath("scltest", "keys"));
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.scltest.open", InputConstants.KEY_K, KEYS);

    public static final SoloConfig CONFIG = SoloConfig.of("scltest")
            .theme(() -> switch (TestConfig.LOOK.pending()) {
                case VANILLA -> Theme.VANILLA;
                case DEEPSLATE -> Theme.DEEPSLATE;
                case GOLD -> Theme.GOLD;
            });

    private static final Group HUD = CONFIG.category("hud").group("hud");
    public static final BooleanOption SHOW_HUD = HUD.toggle("showHud", true);
    public static final NumberOption<Double> OPACITY = HUD.slider("opacity", 0.8, 0.0, 1.0).step(0.05).percent()
            .enabledWhen(SHOW_HUD)
            .preview(new OpacityPreview());
    public static final NumberOption<Integer> SCALE = HUD.slider("scale", 2, 1, 4).enabledWhen(SHOW_HUD);
    public static final ChoiceOption<Corner> CORNER = HUD.choice("corner", Corner.TOP_LEFT).enabledWhen(SHOW_HUD);

    private static final Group CHAT = CONFIG.category("hud").group("chat");
    public static final BooleanOption SHOW_IN_CHAT = CHAT.toggle("showInChat", false).labels(
            Component.translatable("scltest.config.shown"), Component.translatable("scltest.config.hidden"));
    public static final TextOption PREFIX = CHAT.text("prefix", "[Test]").maxLength(16)
            .visibleWhen(SHOW_IN_CHAT);
    public static final ColorOption PREFIX_COLOR = CHAT.color("prefixColor", 0x55FFFF).visibleWhen(SHOW_IN_CHAT)
            .preview(new ColorPreview());

    private static final Group STYLE = CONFIG.category("style").group("screen");
    public static final ChoiceOption<Look> LOOK = STYLE.choice("look", Look.GOLD)
            .swatches(look -> switch (look) {
                case VANILLA -> List.of(0x8B8B8B, 0xFFFFFF, 0x3F3F3F);
                case DEEPSLATE -> List.of(0x2B2D33, 0x5A5F6B, 0xC8D0E0);
                case GOLD -> List.of(0x3A2A1A, 0xD4AF37, 0xFFE7A3);
            });
    public static final ColorOption HIGHLIGHT = STYLE.color("highlight", 0xC0FFAA00).alpha();

    private static final Group FOOD = CONFIG.category("style").group("food");
    public static final ChoiceOption<Food> SNACK = FOOD.choice("snack", Food.APPLE)
            .icons(food -> Icon.item(switch (food) {
                case APPLE -> Items.APPLE;
                case BREAD -> Items.BREAD;
                case CAKE -> Items.CAKE;
                case COOKIE -> Items.COOKIE;
                case GOLDEN_CARROT -> Items.GOLDEN_CARROT;
            }));
    public static final ChoiceOption<String> DRINK = FOOD.choice("drink", "water", "water", "milk", "honey").cycle();

    private static final Group LISTS = CONFIG.category("lists").group("people");
    public static final ListOption<String> FRIENDS = LISTS.stringList("friends", "Steve", "Alex").maxSize(8);
    public static final ListOption<Integer> LUCKY = CONFIG.category("lists").group("numbers")
            .list("luckyNumbers", List.of(7, 13), Codec.INT, Integer::parseInt);
    public static final NumberOption<Long> SEED = CONFIG.category("lists").group("numbers").number("seed", 12345L);

    private static final Group CONTROLS = CONFIG.category("controls").group("keys");
    public static final KeybindOption OPEN = CONTROLS.keybind(OPEN_KEY);

    static {
        Group actions = CONFIG.category("controls").group("actions");
        actions.label("about").text(Component.translatable("scltest.config.about.text"));
        actions.button("hello", context -> context.toast(Component.literal("Hello from the test mod!")));
        actions.button("resetHud", () -> {
            SHOW_HUD.set(true);
            OPACITY.set(0.8);
        }).label(Component.translatable("scltest.config.resetHud.label"))
                .confirmFirst(Component.translatable("scltest.config.resetHud.confirm"));
        CONFIG.card(new InfoCard(), new InfoCard.Details());
    }

    private TestConfig() {
    }

    static final class OpacityPreview implements Widget {
        @Override
        public int height(int width) {
            return 24;
        }

        @Override
        public void render(Draw d, Rect area, int mouseX, int mouseY) {
            int alpha = (int) Math.round(OPACITY.pending() * 255);
            d.fill(area.inset(4), alpha << 24 | 0x202020);
            d.text(Component.literal("HUD"), area.x() + 8, area.y() + 8, 0xFFFFFF | alpha << 24, true);
        }
    }

    static final class ColorPreview implements Widget {
        @Override
        public int height(int width) {
            return 16;
        }

        @Override
        public void render(Draw d, Rect area, int mouseX, int mouseY) {
            d.text(Component.literal(PREFIX.pending()), area.x() + 4, area.y() + 4, 0xFF000000 | PREFIX_COLOR.pending(), true);
            int x = area.x() + 6 + d.font().width(PREFIX.pending());
            d.text(Component.literal("Hi!"), x, area.y() + 4, 0xFFFFFFFF, true);
        }
    }
}
