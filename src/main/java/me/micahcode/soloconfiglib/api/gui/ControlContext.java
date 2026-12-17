package me.micahcode.soloconfiglib.api.gui;

import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.List;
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

    /** null clears the focus. */
    void focus(Control control);

    boolean isFocused(Control control);

    void toast(Component message);

    /** Groups edits into one undo step. */
    void batch(Runnable edits);
}
