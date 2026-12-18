package me.micahcode.soloconfiglib.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Base for options that store a value. Values are saved with a {@link Codec} and must be
 * immutable with a working equals().
 */
public abstract class AbstractOption<T, S extends AbstractOption<T, S>> extends Entry<S> implements Option<T> {
    private final T defaultValue;
    private final Codec<T> codec;
    private final List<ChangeListener<T>> listeners = new ArrayList<>();
    private List<String> aliases = List.of();
    private T value;
    private T pending;
    private Supplier<T> getter;
    private Consumer<T> setter;
    private boolean stored = true;
    private Runnable customReset;
    private Predicate<T> customDefault;

    protected AbstractOption(String id, T defaultValue, Codec<T> codec) {
        super(id);
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.value = defaultValue;
        this.pending = defaultValue;
    }

    public S onChange(ChangeListener<T> listener) {
        listeners.add(Objects.requireNonNull(listener));
        return self();
    }

    public S onChange(Consumer<T> listener) {
        Objects.requireNonNull(listener);
        return onChange((oldValue, newValue) -> listener.accept(newValue));
    }

    /**
     * Stores the value in your own field. The getter is read every time, the setter runs on save
     * and load.
     */
    public S bind(Supplier<T> getter, Consumer<T> setter) {
        this.getter = Objects.requireNonNull(getter);
        this.setter = Objects.requireNonNull(setter);
        return self();
    }

    /**
     * Replaces what reset does, for values where going back to the default would lose something,
     * like a preset picker that should keep the player's saved presets. {@code isDefault} decides
     * when the reset arrow shows. The reset may change other options too.
     */
    public S resetWith(Runnable reset, Predicate<T> isDefault) {
        this.customReset = Objects.requireNonNull(reset);
        this.customDefault = Objects.requireNonNull(isDefault);
        return self();
    }

    /** Old ids, so values saved under them still load. */
    public S aliases(String... oldIds) {
        this.aliases = List.of(oldIds);
        return self();
    }

    /** Not written to the config file, for values stored somewhere else (like key bindings). */
    protected final void notStored() {
        this.stored = false;
    }

    @Override
    public T get() {
        SoloConfig config = config();
        if (config != null) config.ensureLoaded();
        return getter != null ? getter.get() : value;
    }

    @Override
    public T pending() {
        SoloConfig config = config();
        if (config != null) config.ensureLoaded();
        return pending;
    }

    @Override
    public T defaultValue() {
        return defaultValue;
    }

    @Override
    public boolean isUnsaved() {
        return !Objects.equals(pending, value);
    }

    @Override
    public boolean isDefault() {
        if (customDefault != null) return customDefault.test(pending);
        return Objects.equals(pending, defaultValue) || Objects.equals(pending, normalize(defaultValue));
    }

    @Override
    public void set(T newValue) {
        SoloConfig config = Objects.requireNonNull(config(), "Option '" + id() + "' is not in a config yet");
        config.ensureLoaded();
        T clean = clean(newValue);
        T old = get();
        boolean draftClean = Objects.equals(pending, value);
        value = clean;
        if (draftClean) pending = clean;
        if (Objects.equals(old, clean)) return;
        if (setter != null) setter.accept(clean);
        notifyListeners(old, clean);
        config.markDirty();
    }

    /** Sets the on-screen value, it only sticks once the player saves. */
    public void setPending(T newValue) {
        T clean = clean(newValue);
        T old = pending;
        if (Objects.equals(old, clean)) return;
        pending = clean;
        SoloConfig config = config();
        if (config != null) config.recordEdit(this, old, clean);
    }

    public void resetPending() {
        if (customReset != null) customReset.run();
        else setPending(defaultValue);
    }

    public void revertPending() {
        setPending(value);
    }

    /** Every value goes through here before it's stored, override to clamp or clean it up. */
    protected T normalize(T value) {
        return value;
    }

    // a default between two steps has to survive, otherwise reset could never reach it
    private T clean(T value) {
        return Objects.equals(value, defaultValue) ? value : normalize(value);
    }

    public Component format(T value) {
        return Component.literal(String.valueOf(value));
    }

    /** Clipboard text, same format as the config file. */
    public String toText(T value) {
        return encode(value).toString();
    }

    public Optional<T> fromText(String text) {
        try {
            return decode(JsonParser.parseString(text.strip())).result().map(this::clean);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    @ApiStatus.Internal
    public boolean isStored() {
        return stored;
    }

    @ApiStatus.Internal
    public List<String> aliasIds() {
        return aliases;
    }

    @ApiStatus.Internal
    public Codec<T> codec() {
        return codec;
    }

    @ApiStatus.Internal
    public JsonElement encode(T value) {
        return codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow();
    }

    @ApiStatus.Internal
    public DataResult<T> decode(JsonElement json) {
        return codec.parse(JsonOps.INSTANCE, json);
    }

    @ApiStatus.Internal
    public JsonElement encodeSaved() {
        return encode(getter != null ? getter.get() : value);
    }

    /** Extra comment lines above the value in the file, like "Range: 1 to 64". */
    public List<String> fileComments() {
        return List.of();
    }

    /** Loads from the file without running listeners. */
    @ApiStatus.Internal
    public void loadValue(T loaded) {
        value = clean(loaded);
        pending = value;
        if (setter != null) setter.accept(value);
    }

    /** Re-reads a bound field. Drops the unsaved edit unless keepDraft is set. */
    @ApiStatus.Internal
    public void beginEdit(boolean keepDraft) {
        T before = value;
        if (getter != null) value = clean(getter.get());
        if (!keepDraft || Objects.equals(pending, before)) pending = value;
    }

    /**
     * Saves the pending value. Returns the listener call to run once everything is saved, or null
     * if nothing changed.
     */
    @ApiStatus.Internal
    public Runnable commit() {
        if (Objects.equals(pending, value)) return null;
        T old = value;
        T now = pending;
        value = now;
        if (setter != null) setter.accept(now);
        return () -> notifyListeners(old, now);
    }

    @ApiStatus.Internal
    public void discardPending() {
        pending = value;
    }

    /** For undo/redo, doesn't record a step. */
    @ApiStatus.Internal
    public void restorePending(Object pendingValue) {
        @SuppressWarnings("unchecked") T typed = (T) pendingValue;
        pending = typed;
    }

    private void notifyListeners(T old, T now) {
        for (ChangeListener<T> listener : listeners) {
            try {
                listener.changed(old, now);
            } catch (RuntimeException e) {
                SoloConfig.LOGGER.error("A change listener of option '{}' failed", translationKey(), e);
            }
        }
    }
}
