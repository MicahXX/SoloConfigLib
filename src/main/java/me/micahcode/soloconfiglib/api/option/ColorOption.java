package me.micahcode.soloconfiglib.api.option;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.ColorControl;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** Stored as 0xRRGGBB (0xAARRGGBB with alpha()), saved as "#RRGGBB". */
public final class ColorOption extends AbstractOption<Integer, ColorOption> {
    public static final List<Integer> TEXT_COLORS = List.of(
            0xFFFFFF, 0xAAAAAA, 0x555555, 0x000000, 0xFF5555, 0xAA0000, 0xFFAA00, 0xFFFF55,
            0x55FF55, 0x00AA00, 0x55FFFF, 0x00AAAA, 0x5555FF, 0x0000AA, 0xFF55FF, 0xAA00AA);

    private static final Codec<Integer> CODEC = Codec.either(Codec.STRING, Codec.INT).comapFlatMap(
            either -> either.map(ColorOption::parseHex, DataResult::success),
            value -> Either.left(toHex(value)));

    private boolean alpha;
    private List<Integer> presets = TEXT_COLORS;

    public ColorOption(String id, int defaultValue) {
        super(id, defaultValue, CODEC);
    }

    /** Give the default an alpha too then. */
    public ColorOption alpha() {
        this.alpha = true;
        return this;
    }

    public ColorOption presets(List<Integer> presets) {
        this.presets = List.copyOf(presets);
        return this;
    }

    public boolean hasAlpha() {
        return alpha;
    }

    public List<Integer> presets() {
        return presets;
    }

    public int argb(int value) {
        return alpha ? value : 0xFF000000 | value;
    }

    @Override
    protected Integer normalize(Integer value) {
        return alpha ? value : value & 0xFFFFFF;
    }

    @Override
    public Component format(Integer value) {
        return Component.literal(text(value));
    }

    @Override
    public String toText(Integer value) {
        return text(value);
    }

    /** Always 8 digits with alpha, so a see-through color can't be mistaken for a solid one. */
    @Override
    public JsonElement encode(Integer value) {
        return new JsonPrimitive(text(value));
    }

    /** "#RRGGBB" typed for a color with alpha means a solid one. */
    @Override
    public DataResult<Integer> decode(JsonElement json) {
        DataResult<Integer> result = super.decode(json);
        boolean solid = alpha && json.isJsonPrimitive() && json.getAsString().strip().matches("(?:#|0[xX])?[0-9A-Fa-f]{6}");
        return solid ? result.map(value -> value | 0xFF000000) : result;
    }

    private String text(Integer value) {
        return alpha ? String.format(Locale.ROOT, "#%08X", value) : toHex(normalize(value));
    }

    @Override
    public Control createControl(ControlContext context) {
        return new ColorControl(context, this);
    }

    private static String toHex(int value) {
        return (value >>> 24) == 0 ? String.format(Locale.ROOT, "#%06X", value & 0xFFFFFF)
                : String.format(Locale.ROOT, "#%08X", value);
    }

    private static DataResult<Integer> parseHex(String text) {
        String digits = text.strip();
        if (digits.startsWith("#")) digits = digits.substring(1);
        else if (digits.startsWith("0x") || digits.startsWith("0X")) digits = digits.substring(2);
        if (digits.length() != 6 && digits.length() != 8) return DataResult.error(() -> "'" + text + "' is not a #RRGGBB color");
        try {
            return DataResult.success((int) Long.parseLong(digits, 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "'" + text + "' is not a #RRGGBB color");
        }
    }
}
