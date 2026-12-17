package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.NumberOption;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

@ApiStatus.Internal
public final class NumberFieldControl<N extends Number & Comparable<N>> extends FieldControl {
    private final NumberOption<N> option;

    public NumberFieldControl(ControlContext context, NumberOption<N> option) {
        super(context);
        this.option = option;
        input.maxLength(32).allow(cp -> Character.isDigit(cp) || "-+.,%eE ".indexOf(cp) >= 0 || Character.isLetter(cp));
        input.setText(currentText());
    }

    @Override
    protected String currentText() {
        return context.isFocused(this) ? option.editText(option.pending()) : option.format(option.pending()).getString();
    }

    @Override
    protected @Nullable Component apply(String text) {
        Optional<N> parsed = option.parse(text);
        if (parsed.isEmpty()) return Component.translatable("soloconfiglib.error.notANumber");
        option.setPending(parsed.get());
        return null;
    }

    @Override
    public void focusChanged(boolean focused) {
        super.focusChanged(focused);
        if (focused) {
            input.setText(option.editText(option.pending()));
            input.selectAll();
        }
    }

    @Override
    public boolean adjust(int direction) {
        option.nudge(direction);
        Sounds.tick(option.hasRange() ? option.fraction() : 0.5);
        return true;
    }
}
