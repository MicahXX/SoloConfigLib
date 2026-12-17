package me.micahcode.soloconfiglib.api;

import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Widget;
import me.micahcode.soloconfiglib.impl.Lang;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * A row in the config screen. The name comes from {@code <modid>.config.<id>} and the description
 * from {@code <modid>.config.<id>.desc}. Without a translation the id gets turned into words.
 */
public abstract class Entry<S extends Entry<S>> {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_.-]+");

    private final String id;
    private SoloConfig config;
    private Category category;
    private Group group;
    private Component name;
    private Component description;
    private BooleanSupplier visible = () -> true;
    private BooleanSupplier enabled = () -> true;
    private Supplier<Component> disabledReason = () -> null;
    private List<String> keywords = List.of();
    private Widget preview;
    private boolean requiresRestart;

    protected Entry(String id) {
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Entry id '" + id + "' may only use letters, digits, '_', '-' and '.'");
        }
        this.id = id;
    }

    public S name(String name) {
        return name(Component.literal(name));
    }

    public S name(Component name) {
        this.name = Objects.requireNonNull(name);
        return self();
    }

    public S description(String description) {
        return description(Component.literal(description));
    }

    public S description(Component description) {
        this.description = Objects.requireNonNull(description);
        return self();
    }

    /**
     * Hides the row while condition is false. Checked every frame, so read other options with
     * pending().
     */
    public S visibleWhen(BooleanSupplier condition) {
        this.visible = Objects.requireNonNull(condition);
        return self();
    }

    public S visibleWhen(Option<Boolean> other) {
        return visibleWhen(() -> Boolean.TRUE.equals(other.pending()));
    }

    public <T> S visibleWhen(Option<T> other, Predicate<? super T> test) {
        return visibleWhen(() -> test.test(other.pending()));
    }

    /** Grays the row out while condition is false and shows reason in the side panel. */
    public S enabledWhen(BooleanSupplier condition, Component reason) {
        this.enabled = Objects.requireNonNull(condition);
        this.disabledReason = () -> reason;
        return self();
    }

    public S enabledWhen(Option<Boolean> other) {
        this.enabled = () -> Boolean.TRUE.equals(other.pending());
        this.disabledReason = () -> Component.translatable("soloconfiglib.disabled.needs", other.name());
        return self();
    }

    public <T> S enabledWhen(Option<T> other, Predicate<? super T> test) {
        this.enabled = () -> test.test(other.pending());
        this.disabledReason = () -> Component.translatable("soloconfiglib.disabled.dependsOn", other.name());
        return self();
    }

    public S keywords(String... keywords) {
        this.keywords = List.of(keywords);
        return self();
    }

    /** Preview under the description while the row is hovered or selected. */
    public S preview(Widget preview) {
        this.preview = preview;
        return self();
    }

    /** Tells the player to restart after saving. */
    public S requiresRestart() {
        this.requiresRestart = true;
        return self();
    }

    public String id() {
        return id;
    }

    public SoloConfig config() {
        return config;
    }

    public Category category() {
        return category;
    }

    public Group group() {
        return group;
    }

    public String translationKey() {
        return config == null ? id : config.id() + ".config." + id;
    }

    public Component name() {
        if (name != null) return name;
        return Lang.text(translationKey(), Lang.humanize(id));
    }

    public @Nullable Component description() {
        if (description != null) return description;
        return config == null ? null : Lang.optional(translationKey() + ".desc");
    }

    public boolean isVisible() {
        return visible.getAsBoolean();
    }

    public boolean isEnabled() {
        return enabled.getAsBoolean();
    }

    public @Nullable Component disabledReason() {
        return isEnabled() ? null : disabledReason.get();
    }

    public List<String> keywords() {
        return keywords;
    }

    public @Nullable Widget preview() {
        return preview;
    }

    public boolean isRestartRequired() {
        return requiresRestart;
    }

    /** Called every time a screen opens. */
    public abstract Control createControl(ControlContext context);

    void attach(SoloConfig config, Category category, Group group) {
        if (this.config != null) {
            throw new IllegalStateException("Entry '" + id + "' was already added to config '" + this.config.id() + "'");
        }
        this.config = config;
        this.category = category;
        this.group = group;
    }

    @ApiStatus.Internal
    public boolean isAttached() {
        return config != null;
    }

    @SuppressWarnings("unchecked")
    protected final S self() {
        return (S) this;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + translationKey() + "]";
    }
}
