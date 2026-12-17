package me.micahcode.soloconfiglib.api.gui;

import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

public interface ControlContext {
    SoloConfig config();

    Theme theme();

    Font font();

    int screenWidth();

    int screenHeight();

    void openPopup(Popup popup);

    void closePopup(Popup popup);

    /**
     * Opens above the anchor when there's no room below.
     * icons can be null and selected can be -1.
     */
    void dropdown(Rect anchor, List<Component> choices, List<Icon> icons, int selected, IntConsumer onPick);

    /** onChange gets every edit right away, so previews follow. */
    void pickColor(Rect anchor, Component title, int argb, boolean alpha, List<Integer> presets, IntConsumer onChange);

    void confirm(Component title, Component message, Component confirmLabel, Runnable onConfirm);

    /**
     * Asks for a line of text, like a name for a preset. {@code problem} gets the trimmed text and
     * returns why it can't be used, or null when it's fine. onDone gets the trimmed text.
     */
    void prompt(Component title, String initial, Function<String, @Nullable Component> problem, Consumer<String> onDone);

    /** null clears the focus. */
    void focus(Control control);

    boolean isFocused(Control control);

    void toast(Component message);

    /** Groups edits into one undo step. */
    void batch(Runnable edits);
}
