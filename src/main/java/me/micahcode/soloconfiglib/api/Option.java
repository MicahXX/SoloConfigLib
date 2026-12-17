package me.micahcode.soloconfiglib.api;

import net.minecraft.network.chat.Component;

/**
 * Use {@link #get()} in your mod. While the screen is open the player edits {@link #pending()},
 * which only becomes the real value on save, so previews should read pending().
 */
public interface Option<T> {
    String id();

    /** Loads the config file on first use. */
    T get();

    T pending();

    T defaultValue();

    /**
     * Sets the saved value from code, like a keybind toggling something. Listeners run and the file
     * is written at the end of the tick.
     */
    void set(T value);

    boolean isUnsaved();

    boolean isDefault();

    Component name();

    SoloConfig config();
}
