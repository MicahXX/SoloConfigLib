package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.option.TextOption;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public final class TextControl extends FieldControl {
    private final TextOption option;

    public TextControl(ControlContext context, TextOption option) {
        super(context);
        this.option = option;
        // one over the limit so typing past it shows the "too long" message
        input.maxLength(option.maxLength() + 1);
        input.setText(option.pending());
    }

    @Override
    protected String currentText() {
        return option.pending();
    }

    @Override
    protected @Nullable Component apply(String text) {
        Component problem = option.problem(text);
        if (problem == null) option.setPending(text);
        return problem;
    }

    @Override
    protected Component placeholder() {
        return option.placeholder();
    }
}
