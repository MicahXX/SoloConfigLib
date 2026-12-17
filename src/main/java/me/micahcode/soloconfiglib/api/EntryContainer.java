package me.micahcode.soloconfiglib.api;

import com.mojang.serialization.Codec;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Widget;
import me.micahcode.soloconfiglib.api.option.BooleanOption;
import me.micahcode.soloconfiglib.api.option.ButtonEntry;
import me.micahcode.soloconfiglib.api.option.ChoiceOption;
import me.micahcode.soloconfiglib.api.option.ColorOption;
import me.micahcode.soloconfiglib.api.option.CustomOption;
import me.micahcode.soloconfiglib.api.option.KeybindOption;
import me.micahcode.soloconfiglib.api.option.ListOption;
import me.micahcode.soloconfiglib.api.option.NumberOption;
import me.micahcode.soloconfiglib.api.option.TextEntry;
import me.micahcode.soloconfiglib.api.option.TextOption;
import me.micahcode.soloconfiglib.api.option.WidgetEntry;
import net.minecraft.client.KeyMapping;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A config, category or group. Every method returns the new entry so it can go in a field:
 * <pre>{@code
 * public static final NumberOption<Integer> RANGE = GROUP.slider("range", 8, 1, 64).step(2);
 * }</pre>
 */
public interface EntryContainer {
    <E extends Entry<?>> E add(E entry);

    default BooleanOption toggle(String id, boolean defaultValue) {
        return add(new BooleanOption(id, defaultValue));
    }

    default NumberOption<Integer> slider(String id, int defaultValue, int min, int max) {
        return add(NumberOption.ofInt(id, defaultValue).range(min, max).slider());
    }

    default NumberOption<Double> slider(String id, double defaultValue, double min, double max) {
        return add(NumberOption.ofDouble(id, defaultValue).range(min, max).slider());
    }

    default NumberOption<Float> slider(String id, float defaultValue, float min, float max) {
        return add(NumberOption.ofFloat(id, defaultValue).range(min, max).slider());
    }

    default NumberOption<Integer> number(String id, int defaultValue) {
        return add(NumberOption.ofInt(id, defaultValue));
    }

    default NumberOption<Long> number(String id, long defaultValue) {
        return add(NumberOption.ofLong(id, defaultValue));
    }

    default NumberOption<Double> number(String id, double defaultValue) {
        return add(NumberOption.ofDouble(id, defaultValue));
    }

    /**
     * Value names come from {@code <modid>.config.<id>.<value>}, otherwise the constant name in
     * words.
     */
    default <E extends Enum<E>> ChoiceOption<E> choice(String id, E defaultValue) {
        return add(ChoiceOption.ofEnum(id, defaultValue));
    }

    default ChoiceOption<String> choice(String id, String defaultValue, String... values) {
        return add(ChoiceOption.of(id, defaultValue, Arrays.asList(values), Codec.STRING));
    }

    default <T> ChoiceOption<T> choice(String id, T defaultValue, List<T> values, Codec<T> codec) {
        return add(ChoiceOption.of(id, defaultValue, values, codec));
    }

    default TextOption text(String id, String defaultValue) {
        return add(new TextOption(id, defaultValue));
    }

    /** 0xRRGGBB, use .alpha() for transparency. */
    default ColorOption color(String id, int defaultRgb) {
        return add(new ColorOption(id, defaultRgb));
    }

    default ListOption<String> stringList(String id, String... defaultValues) {
        return add(ListOption.ofStrings(id, List.of(defaultValues)));
    }

    /** parser should throw or return null for invalid text. */
    default <T> ListOption<T> list(String id, List<T> defaultValues, Codec<T> codec, Function<String, T> parser) {
        return add(ListOption.of(id, defaultValues, codec, parser));
    }

    /** Stays a vanilla key binding, saved in options.txt and still shown in Controls. */
    default KeybindOption keybind(KeyMapping mapping) {
        return add(new KeybindOption(mapping));
    }

    default ButtonEntry button(String id, Runnable action) {
        return add(new ButtonEntry(id, action));
    }

    /** The action gets the screen, for toasts, popups and confirmations. */
    default ButtonEntry button(String id, Consumer<ControlContext> action) {
        return add(new ButtonEntry(id, action));
    }

    default TextEntry label(String id) {
        return add(new TextEntry(id));
    }

    default WidgetEntry widget(String id, Widget widget) {
        return add(new WidgetEntry(id, widget));
    }

    default <T> CustomOption<T> custom(String id, T defaultValue, Codec<T> codec, CustomOption.ControlFactory<T> control) {
        return add(new CustomOption<>(id, defaultValue, codec, control));
    }
}
