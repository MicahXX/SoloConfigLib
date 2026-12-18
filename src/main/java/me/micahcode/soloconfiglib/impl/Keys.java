package me.micahcode.soloconfiglib.impl;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.ApiStatus;

/** Key codes and mouse buttons in one place, since 26.3 moved from GLFW to SDL and changed both. */
@ApiStatus.Internal
public final class Keys {
    public static final int ENTER = InputConstants.KEY_RETURN;
    public static final int NUMPAD_ENTER = InputConstants.KEY_NUMPADENTER;
    public static final int ESCAPE = InputConstants.KEY_ESCAPE;
    public static final int TAB = InputConstants.KEY_TAB;
    public static final int SPACE = InputConstants.KEY_SPACE;
    public static final int BACKSPACE = InputConstants.KEY_BACKSPACE;
    public static final int DELETE = InputConstants.KEY_DELETE;
    public static final int LEFT = InputConstants.KEY_LEFT;
    public static final int RIGHT = InputConstants.KEY_RIGHT;
    public static final int UP = InputConstants.KEY_UP;
    public static final int DOWN = InputConstants.KEY_DOWN;
    public static final int HOME = InputConstants.KEY_HOME;
    public static final int END = InputConstants.KEY_END;
    public static final int PAGE_UP = InputConstants.KEY_PAGEUP;
    public static final int PAGE_DOWN = InputConstants.KEY_PAGEDOWN;

    private Keys() {
    }

    public static boolean isEnter(KeyEvent event) {
        return event.key() == ENTER || event.key() == NUMPAD_ENTER;
    }

    public static boolean isLeftClick(MouseButtonEvent event) {
        return event.button() == InputConstants.MOUSE_BUTTON_LEFT;
    }

    public static boolean isRightClick(MouseButtonEvent event) {
        return event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    /** Ctrl + letter, following the keyboard layout. */
    public static boolean isShortcut(KeyEvent event, char letter) {
        //? if >=26.3 {
        return event.hasControlDown() && event.shortcutKey() == Character.toLowerCase(letter);
        //?} else {
        /*// GLFW letter keys are their upper case character
        return event.hasControlDown() && event.key() == Character.toUpperCase(letter);
        *///?}
    }
}
