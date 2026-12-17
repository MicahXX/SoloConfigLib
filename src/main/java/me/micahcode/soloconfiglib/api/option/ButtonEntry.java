package me.micahcode.soloconfiglib.api.option;

import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.ButtonControl;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Without a label the whole row is the button. With one, the name stays on the left and the button
 * goes on the right.
 */
public final class ButtonEntry extends Entry<ButtonEntry> {
    private final Consumer<ControlContext> action;
    private Component label;
    private Component confirmation;

    public ButtonEntry(String id, Runnable action) {
        this(id, context -> action.run());
        Objects.requireNonNull(action);
    }

    public ButtonEntry(String id, Consumer<ControlContext> action) {
        super(id);
        this.action = Objects.requireNonNull(action);
    }

    public ButtonEntry label(Component label) {
        this.label = label;
        return this;
    }

    public ButtonEntry label(String label) {
        return label(Component.literal(label));
    }

    /** Asks first, for things that can't be undone. */
    public ButtonEntry confirmFirst(Component message) {
        this.confirmation = message;
        return this;
    }

    public @Nullable Component label() {
        return label;
    }

    public void press(ControlContext context) {
        if (confirmation == null) {
            action.accept(context);
            return;
        }
        context.confirm(name(), confirmation, label != null ? label : Component.translatable("gui.proceed"), () -> action.accept(context));
    }

    @Override
    public Control createControl(ControlContext context) {
        return new ButtonControl(context, this);
    }
}
