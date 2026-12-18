package me.micahcode.soloconfiglib.api.option;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.ListControl;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class ListOption<T> extends AbstractOption<List<T>, ListOption<T>> {
    private final Function<String, T> parser;
    private Function<T, String> printer = String::valueOf;
    private int maxSize = Integer.MAX_VALUE;
    private Component placeholder = Component.empty();

    private ListOption(String id, List<T> defaultValue, Codec<T> elementCodec, Function<String, T> parser) {
        super(id, List.copyOf(defaultValue), elementCodec.listOf());
        this.parser = parser;
    }

    public static ListOption<String> ofStrings(String id, List<String> defaultValue) {
        return new ListOption<>(id, defaultValue, Codec.STRING, text -> text);
    }

    /** May throw or return null for invalid text. */
    public static <T> ListOption<T> of(String id, List<T> defaultValue, Codec<T> elementCodec, Function<String, T> parser) {
        return new ListOption<>(id, defaultValue, elementCodec, parser);
    }

    public ListOption<T> printer(Function<T, String> printer) {
        this.printer = Objects.requireNonNull(printer);
        return this;
    }

    public ListOption<T> maxSize(int maxSize) {
        this.maxSize = maxSize;
        return this;
    }

    public ListOption<T> placeholder(Component placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    public int maxSize() {
        return maxSize;
    }

    public Component placeholder() {
        return placeholder;
    }

    public @Nullable T parse(String text) {
        try {
            return parser.apply(text);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public String print(T element) {
        return printer.apply(element);
    }

    @Override
    protected List<T> normalize(List<T> value) {
        List<T> copy = value.stream().filter(Objects::nonNull).toList();
        return copy.size() > maxSize ? copy.subList(0, maxSize) : copy;
    }

    /** One bad element only loses itself, not the whole list. */
    @Override
    public DataResult<List<T>> decode(JsonElement json) {
        DataResult<List<T>> result = super.decode(json);
        if (result.result().isPresent() || !json.isJsonArray()) return result;
        return result.resultOrPartial(error -> SoloConfig.LOGGER.warn("Skipped bad entries of list '{}': {}", id(), error))
                .map(DataResult::success).orElse(result);
    }

    @Override
    public Component format(List<T> value) {
        return Component.translatable("soloconfiglib.list.count", value.size());
    }

    @Override
    public Control createControl(ControlContext context) {
        return new ListControl<>(context, this);
    }
}
