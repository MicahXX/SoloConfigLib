package me.micahcode.soloconfiglib.api;

/** Runs on the client thread after the saved value changed. Not called on the first load. */
@FunctionalInterface
public interface ChangeListener<T> {
    void changed(T oldValue, T newValue);
}
