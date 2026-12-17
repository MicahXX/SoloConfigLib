package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.impl.screen.ModPickerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** The button beside Mods on the title and pause screens that opens the settings of mods using the lib. */
@ApiStatus.Internal
public final class MenuButton {
    private static final Identifier SPRITE = Identifier.fromNamespaceAndPath("soloconfiglib", "icon/menu");
    private static final int SIZE = 20;
    private static final int GAP = 4;
    private static final int SCREEN_MARGIN = 2;
    private static final Set<String> MODS_KEYS = Set.of("fml.menu.mods", "modmenu.title");

    private static final Map<Screen, Placement> PLACED = new WeakHashMap<>();

    private record Placement(@Nullable AbstractWidget button, int width, int height, int widgets) {
    }

    private record Spot(Rect rect, List<AbstractWidget> row, int shift) {
    }

    private MenuButton() {
    }

    public static void beforeRender(Screen screen, Consumer<AbstractWidget> add) {
        boolean title = screen instanceof TitleScreen;
        if (!title && !(screen instanceof PauseScreen)) return;
        List<? extends GuiEventListener> children = screen.children();
        Placement last = PLACED.get(screen);
        if (last != null) {
            if (last.button() != null && children.contains(last.button())) return;
            if (last.button() == null && last.width() == screen.width && last.height() == screen.height
                    && last.widgets() == children.size()) return;
        }

        AbstractWidget button = null;
        List<SoloConfig> configs = configs();
        if (!configs.isEmpty() && LibSettings.showMenuButton()) {
            Spot spot = findSpot(screen, title);
            if (spot != null) {
                for (AbstractWidget widget : spot.row()) widget.setX(widget.getX() + spot.shift());
                button = create(configs);
                button.setPosition(spot.rect().x(), spot.rect().y());
                add.accept(button);
            }
        }
        PLACED.put(screen, new Placement(button, screen.width, screen.height, children.size()));
    }

    public static List<SoloConfig> configs() {
        Platform.loadDeclaredConfigs();
        List<SoloConfig> configs = new ArrayList<>(Registry.byMod().values());
        configs.remove(LibSettings.CONFIG);
        configs.sort(Comparator.comparing(config -> config.title().getString().toLowerCase(Locale.ROOT)));
        return configs;
    }

    public static void open(Screen parent) {
        List<SoloConfig> configs = configs();
        Minecraft minecraft = Minecraft.getInstance();
        if (configs.size() == 1) minecraft.gui.setScreen(configs.getFirst().screen(parent));
        else if (configs.isEmpty()) minecraft.gui.setScreen(LibSettings.CONFIG.screen(parent));
        else minecraft.gui.setScreen(new ModPickerScreen(parent, configs));
    }

    private static AbstractWidget create(List<SoloConfig> configs) {
        Component label = configs.size() == 1
                ? Component.translatable("soloconfiglib.menu.one", configs.getFirst().title())
                : Component.translatable("soloconfiglib.menu.many");
        // must not capture the screen, it's the weak key the button is stored under
        Button button = SpriteIconButton.builder(label, pressed -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    open(minecraft.gui.screen());
                }, true)
                .size(SIZE, SIZE)
                .sprite(SPRITE, 15, 15)
                .withTootip()
                .build();
        return button;
    }

    private static @Nullable Spot findSpot(Screen screen, boolean title) {
        List<AbstractWidget> widgets = visibleWidgets(screen);
        AbstractWidget anchor = null;
        for (AbstractWidget widget : widgets) {
            if (isModsButton(widget)) {
                anchor = widget;
                break;
            }
        }
        if (anchor == null) anchor = withKey(widgets, title ? "menu.online" : "menu.options");
        if (anchor == null && title) anchor = withKey(widgets, "menu.multiplayer");
        if (anchor == null) return null;

        int left = anchor.getX();
        int right = anchor.getRight();
        boolean grew = true;
        while (grew) {
            grew = false;
            for (AbstractWidget widget : widgets) {
                boolean sameRow = widget.getY() < anchor.getBottom() && widget.getBottom() > anchor.getY();
                boolean touching = widget.getX() <= right + 8 && widget.getRight() >= left - 8;
                if (sameRow && touching && (widget.getX() < left || widget.getRight() > right)) {
                    left = Math.min(left, widget.getX());
                    right = Math.max(right, widget.getRight());
                    grew = true;
                }
            }
        }

        List<AbstractWidget> row = new ArrayList<>();
        for (AbstractWidget widget : widgets) {
            boolean sameRow = widget.getY() < anchor.getBottom() && widget.getBottom() > anchor.getY();
            if (sameRow && widget.getX() >= left && widget.getRight() <= right) row.add(widget);
        }

        int y = anchor.getY() + (anchor.getHeight() - SIZE) / 2;
        // a row of icon buttons, like the one Mod Menu joins on newer versions, stays centered
        if (row.stream().allMatch(widget -> widget.getWidth() <= SIZE + GAP)) {
            int shift = -(SIZE + GAP) / 2;
            Rect spot = new Rect(right + GAP + shift, y, SIZE, SIZE);
            List<AbstractWidget> others = widgets.stream().filter(widget -> !row.contains(widget)).toList();
            boolean rowClear = row.stream().noneMatch(widget -> overlaps(
                    new Rect(widget.getX() + shift, widget.getY(), widget.getWidth(), widget.getHeight()), others));
            if (left + shift >= SCREEN_MARGIN && rowClear && fits(spot, screen, others)) return new Spot(spot, row, shift);
        }
        for (int x : new int[]{right + GAP, left - GAP - SIZE}) {
            Rect spot = new Rect(x, y, SIZE, SIZE);
            if (fits(spot, screen, widgets)) return new Spot(spot, List.of(), 0);
        }
        return null;
    }

    private static List<AbstractWidget> visibleWidgets(Screen screen) {
        List<AbstractWidget> widgets = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && shown(widget)) widgets.add(widget);
        }
        return widgets;
    }

    private static boolean fits(Rect spot, Screen screen, List<AbstractWidget> widgets) {
        if (spot.x() < SCREEN_MARGIN || spot.y() < SCREEN_MARGIN) return false;
        if (spot.right() > screen.width - SCREEN_MARGIN || spot.bottom() > screen.height - 12) return false;
        return !overlaps(spot, widgets);
    }

    private static boolean overlaps(Rect rect, List<AbstractWidget> widgets) {
        Rect clearance = rect.grow(1);
        for (AbstractWidget widget : widgets) {
            if (widget.getX() < clearance.right() && widget.getRight() > clearance.x()
                    && widget.getY() < clearance.bottom() && widget.getBottom() > clearance.y()) return true;
        }
        return false;
    }

    private static boolean isModsButton(AbstractWidget widget) {
        if (widget.getClass().getName().startsWith("com.terraformersmc.modmenu.")) return true;
        String key = key(widget);
        return key != null && MODS_KEYS.contains(key);
    }

    private static @Nullable AbstractWidget withKey(List<AbstractWidget> widgets, String key) {
        for (AbstractWidget widget : widgets) {
            if (key.equals(key(widget))) return widget;
        }
        return null;
    }

    private static @Nullable String key(AbstractWidget widget) {
        return widget.getMessage().getContents() instanceof TranslatableContents translatable ? translatable.getKey() : null;
    }

    private static boolean shown(AbstractWidget widget) {
        //? if >=26.4 {
        return widget.isVisible();
        //?} else {
        /*return widget.visible;
        *///?}
    }
}
