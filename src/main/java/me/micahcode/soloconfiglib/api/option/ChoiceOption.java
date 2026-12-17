package me.micahcode.soloconfiglib.api.option;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.Lang;
import me.micahcode.soloconfiglib.impl.control.CycleControl;
import me.micahcode.soloconfiglib.impl.control.DropdownControl;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.function.Function;

/**
 * Value names come from {@code <modid>.config.<id>.<value>}, otherwise enum constants get turned
 * into words.
 */
public final class ChoiceOption<T> extends AbstractOption<T, ChoiceOption<T>> {
    private final List<T> values;
    private Function<T, Component> formatter;
    private Function<T, Component> valueDescriptions;
    private Function<T, Icon> icons;
    private final Map<T, Icon> iconCache = new HashMap<>();
    private Function<T, List<Integer>> swatches;
    private boolean cycle;

    private ChoiceOption(String id, T defaultValue, List<T> values, Codec<T> codec) {
        super(id, defaultValue, codec);
        this.values = List.copyOf(values);
        if (!this.values.contains(defaultValue)) {
            throw new IllegalArgumentException("Default value " + defaultValue + " of '" + id + "' is not one of " + values);
        }
    }

    /** Saved by name, read back in any letter case. */
    public static <E extends Enum<E>> ChoiceOption<E> ofEnum(String id, E defaultValue) {
        Class<E> type = defaultValue.getDeclaringClass();
        Codec<E> codec = Codec.STRING.comapFlatMap(name -> {
            for (E constant : type.getEnumConstants()) {
                if (constant.name().equalsIgnoreCase(name.strip())) return DataResult.success(constant);
            }
            return DataResult.error(() -> "Unknown value '" + name + "'");
        }, constant -> constant.name().toLowerCase(Locale.ROOT));
        return new ChoiceOption<>(id, defaultValue, List.of(type.getEnumConstants()), codec);
    }

    /** Values that aren't in the list get rejected. */
    public static <T> ChoiceOption<T> of(String id, T defaultValue, List<T> values, Codec<T> codec) {
        List<T> allowed = List.copyOf(values);
        Codec<T> checked = codec.validate(value -> allowed.contains(value)
                ? DataResult.success(value) : DataResult.error(() -> "'" + value + "' is not one of the choices"));
        return new ChoiceOption<>(id, defaultValue, allowed, checked);
    }

    public ChoiceOption<T> format(Function<T, Component> formatter) {
        this.formatter = formatter;
        return this;
    }

    /** Shown under the description for the selected value. */
    public ChoiceOption<T> valueDescriptions(Function<T, Component> descriptions) {
        this.valueDescriptions = descriptions;
        return this;
    }

    /** Use Icon.item(...) for items, it also works on the title screen. */
    public ChoiceOption<T> icons(Function<T, Icon> icons) {
        this.icons = icons;
        iconCache.clear();
        return this;
    }

    public ChoiceOption<T> swatches(Function<T, List<Integer>> swatches) {
        this.swatches = swatches;
        return this;
    }

    /** Cycles on click (right click goes back) instead of opening a list. */
    public ChoiceOption<T> cycle() {
        this.cycle = true;
        return this;
    }

    public List<T> values() {
        return values;
    }

    public @Nullable Icon icon(T value) {
        return icons == null ? null : iconCache.computeIfAbsent(value, icons);
    }

    public @Nullable List<Integer> swatches(T value) {
        return swatches == null ? null : swatches.apply(value);
    }

    public @Nullable Component valueDescription(T value) {
        if (valueDescriptions != null) return valueDescriptions.apply(value);
        return config() == null ? null : Lang.optional(translationKey() + "." + key(value) + ".desc");
    }

    public void step(int direction) {
        int index = values.indexOf(pending());
        setPending(values.get(Math.floorMod(index + direction, values.size())));
    }

    @Override
    public Component format(T value) {
        if (formatter != null) return formatter.apply(value);
        String fallback = value instanceof Enum<?> constant ? Lang.humanize(constant.name())
                : value instanceof String text ? Lang.humanize(text) : String.valueOf(value);
        return config() == null ? Component.literal(fallback) : Lang.text(translationKey() + "." + key(value), fallback);
    }

    @Override
    protected T normalize(T value) {
        return values.contains(value) ? value : defaultValue();
    }

    @Override
    public List<String> fileComments() {
        StringBuilder line = new StringBuilder("Values:");
        for (T value : values) line.append(' ').append(encode(value)).append(',');
        line.setLength(line.length() - 1);
        return List.of(line.toString());
    }

    @Override
    public Control createControl(ControlContext context) {
        return cycle ? new CycleControl(context, this) : new DropdownControl(context, this);
    }

    private static String key(Object value) {
        String raw = value instanceof Enum<?> constant ? constant.name() : String.valueOf(value);
        return raw.toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
