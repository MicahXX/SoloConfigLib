package me.micahcode.soloconfiglib.api.option;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.TextControl;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Text failing validate() is marked red and isn't kept until it's fixed. */
public final class TextOption extends AbstractOption<String, TextOption> {
    private int maxLength = 256;
    private Component placeholder = Component.empty();
    private Function<String, @Nullable Component> validator = text -> null;

    public TextOption(String id, String defaultValue) {
        super(id, defaultValue, Codec.STRING);
    }

    public TextOption maxLength(int maxLength) {
        this.maxLength = maxLength;
        return this;
    }

    public TextOption placeholder(Component placeholder) {
        this.placeholder = Objects.requireNonNull(placeholder);
        return this;
    }

    /** Return null if the text is fine, otherwise what's wrong with it. */
    public TextOption validate(Function<String, @Nullable Component> validator) {
        this.validator = Objects.requireNonNull(validator);
        return this;
    }

    public TextOption pattern(String regex, Component message) {
        Pattern pattern = Pattern.compile(regex);
        return validate(text -> pattern.matcher(text).matches() ? null : message);
    }

    public int maxLength() {
        return maxLength;
    }

    public Component placeholder() {
        return placeholder;
    }

    public @Nullable Component problem(String text) {
        if (text.length() > maxLength) return Component.translatable("soloconfiglib.error.tooLong", maxLength);
        return validator.apply(text);
    }

    @Override
    protected String normalize(String value) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    /** A hand-edited text that fails the check falls back to the default like any other bad value. */
    @Override
    public DataResult<String> decode(JsonElement json) {
        return super.decode(json).flatMap(text -> {
            if (text.length() > maxLength) return DataResult.success(text);
            Component problem = validator.apply(text);
            return problem == null ? DataResult.success(text) : DataResult.error(problem::getString);
        });
    }

    @Override
    public Component format(String value) {
        return Component.literal(value);
    }

    @Override
    public List<String> fileComments() {
        return List.of();
    }

    @Override
    public Control createControl(ControlContext context) {
        return new TextControl(context, this);
    }
}
