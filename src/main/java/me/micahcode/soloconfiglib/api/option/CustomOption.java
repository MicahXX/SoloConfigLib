package me.micahcode.soloconfiglib.api.option;

import com.mojang.serialization.Codec;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import net.minecraft.network.chat.Component;

import java.util.Objects;
import java.util.function.Function;

/**
 * A value of your own type with your own control.
 * Records with a RecordCodecBuilder codec work well.
 * <pre>{@code CONFIG.custom("hudPosition", new Pos(10, 10), Pos.CODEC, PositionControl::new); }</pre>
 */
public final class CustomOption<T> extends AbstractOption<T, CustomOption<T>> {
    @FunctionalInterface
    public interface ControlFactory<T> {
        Control create(ControlContext context, CustomOption<T> option);
    }

    private final ControlFactory<T> control;
    private Function<T, Component> formatter = value -> Component.literal(String.valueOf(value));

    public CustomOption(String id, T defaultValue, Codec<T> codec, ControlFactory<T> control) {
        super(id, defaultValue, codec);
        this.control = Objects.requireNonNull(control);
    }

    public CustomOption<T> format(Function<T, Component> formatter) {
        this.formatter = Objects.requireNonNull(formatter);
        return this;
    }

    @Override
    public Component format(T value) {
        return formatter.apply(value);
    }

    @Override
    public Control createControl(ControlContext context) {
        return control.create(context, this);
    }
}
