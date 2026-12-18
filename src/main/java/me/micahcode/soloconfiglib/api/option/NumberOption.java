package me.micahcode.soloconfiglib.api.option;

import com.mojang.serialization.Codec;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.NumberFieldControl;
import me.micahcode.soloconfiglib.impl.control.SliderControl;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * A slider when it has a range, a text field otherwise. Sliders can be typed into too (double
 * click or enter).
 * <pre>{@code
 * CONFIG.slider("opacity", 0.8, 0.0, 1.0).step(0.05).percent();
 * CONFIG.number("port", 25565).range(1, 65535);
 * }</pre>
 */
public final class NumberOption<N extends Number & Comparable<N>> extends AbstractOption<N, NumberOption<N>> {
    private final Kind<N> kind;
    private Double min;
    private Double max;
    private double step;
    private boolean slider;
    private boolean percent;
    private String unit = "";
    private Function<N, Component> formatter;

    private NumberOption(String id, N defaultValue, Kind<N> kind) {
        super(id, defaultValue, kind.codec());
        this.kind = kind;
        this.step = kind.integral() ? 1 : 0;
    }

    public static NumberOption<Integer> ofInt(String id, int defaultValue) {
        return new NumberOption<>(id, defaultValue, Kind.INT);
    }

    public static NumberOption<Long> ofLong(String id, long defaultValue) {
        return new NumberOption<>(id, defaultValue, Kind.LONG);
    }

    public static NumberOption<Float> ofFloat(String id, float defaultValue) {
        return new NumberOption<>(id, defaultValue, Kind.FLOAT);
    }

    public static NumberOption<Double> ofDouble(String id, double defaultValue) {
        return new NumberOption<>(id, defaultValue, Kind.DOUBLE);
    }

    /** Out of range values get clamped. */
    public NumberOption<N> range(double min, double max) {
        if (min > max) throw new IllegalArgumentException("min " + min + " is above max " + max);
        this.min = min;
        this.max = max;
        return this;
    }

    /** Counted from the minimum. */
    public NumberOption<N> step(double step) {
        if (step < 0) throw new IllegalArgumentException("step must not be negative");
        this.step = kind.integral() ? Math.max(1, Math.round(step)) : step;
        return this;
    }

    /** Needs a range. */
    public NumberOption<N> slider() {
        this.slider = true;
        return this;
    }

    public NumberOption<N> field() {
        this.slider = false;
        return this;
    }

    /** 0.25 shows as 25%, meant for 0 to 1 ranges. */
    public NumberOption<N> percent() {
        this.percent = true;
        return this;
    }

    public NumberOption<N> unit(String unit) {
        this.unit = unit;
        return this;
    }

    public NumberOption<N> format(Function<N, Component> formatter) {
        this.formatter = formatter;
        return this;
    }

    public boolean isSlider() {
        return slider && min != null;
    }

    public boolean hasRange() {
        return min != null;
    }

    public double min() {
        return min == null ? Double.NEGATIVE_INFINITY : min;
    }

    public double max() {
        return max == null ? Double.POSITIVE_INFINITY : max;
    }

    public double step() {
        return step;
    }

    public boolean isIntegral() {
        return kind.integral();
    }

    public double fraction() {
        if (min == null || max.equals(min)) return 0;
        return (pending().doubleValue() - min) / (max - min);
    }

    public void setFraction(double fraction) {
        if (min == null) return;
        setPending(kind.from(min + Math.clamp(fraction, 0, 1) * (max - min)));
    }

    /** Without a step, one step is 1/100 of the range. */
    public void nudge(int steps) {
        double size = step > 0 ? step : min != null ? (max - min) / 100 : 1;
        setPending(kind.from(pending().doubleValue() + steps * size));
    }

    public void setPendingNumber(double value) {
        setPending(kind.from(value));
    }

    public Optional<N> parse(String text) {
        String clean = text.strip().replace(',', '.');
        if (!unit.isBlank() && clean.endsWith(unit.strip())) clean = clean.substring(0, clean.length() - unit.strip().length()).strip();
        boolean typedPercent = clean.endsWith("%");
        if (typedPercent) clean = clean.substring(0, clean.length() - 1).strip();
        try {
            if ((Object) kind == Kind.LONG && clean.matches("[+-]?\\d{1,18}")) {
                @SuppressWarnings("unchecked") N whole = (N) Long.valueOf(clean);
                return Optional.of(normalize(whole));
            }
            double value = Double.parseDouble(clean);
            if (percent) value /= 100;
            if (!Double.isFinite(value)) return Optional.empty();
            return Optional.of(normalize(kind.from(value)));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public String editText(N value) {
        return percent ? plain(value.doubleValue() * 100) : plain(value);
    }

    @Override
    protected N normalize(N value) {
        double v = value.doubleValue();
        // a double can't hold every long, so whole numbers that fit stay untouched
        if (kind.integral() && step == 1 && (min == null || v >= min && v <= max)) return value;
        if (!Double.isFinite(v)) return defaultValue();
        if (min != null) v = Math.clamp(v, min, max);
        if (step > 0) {
            double base = min != null ? min : 0;
            v = base + Math.round((v - base) / step) * step;
            if (min != null) v = Math.clamp(v, min, max);
        }
        if (!kind.integral()) {
            // keeps stuff like 0.30000000000000004 out of the file
            v = BigDecimal.valueOf(v).setScale(6, RoundingMode.HALF_UP).doubleValue();
        }
        return kind.from(v);
    }

    @Override
    public Component format(N value) {
        if (formatter != null) return formatter.apply(value);
        if (percent) return Component.literal(plain(value.doubleValue() * 100) + "%" + unit);
        return Component.literal(plain(value) + unit);
    }

    @Override
    public List<String> fileComments() {
        if (min == null) return List.of();
        String range = "Range: " + plain(min) + " to " + plain(max);
        return List.of(step > 0 && !(kind.integral() && step == 1) ? range + ", in steps of " + plain(step) : range);
    }

    @Override
    public Control createControl(ControlContext context) {
        return isSlider() ? new SliderControl(context, this) : new NumberFieldControl(context, this);
    }

    private String plain(N value) {
        if (kind.integral()) return String.valueOf(value.longValue());
        // without a step every digit counts, 0.005 must not show as 0.01
        if (step == 0 && !isSlider()) {
            return new BigDecimal(value.toString()).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }
        return plain(value.doubleValue());
    }

    private String plain(double value) {
        if (kind.integral() || value == Math.rint(value) && Math.abs(value) < 1e15) {
            return String.valueOf(Math.round(value));
        }
        int decimals = 2;
        if (step > 0 && step < 1) decimals = Math.max(1, BigDecimal.valueOf(step).stripTrailingZeros().scale());
        if (percent) decimals = Math.max(0, decimals - 2);
        String text = String.format(Locale.ROOT, "%." + Math.min(decimals, 6) + "f", value);
        if (text.contains(".")) text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
        return text;
    }

    private record Kind<N extends Number & Comparable<N>>(Codec<N> codec, boolean integral, Function<Double, N> converter) {
        static final Kind<Integer> INT = new Kind<>(Codec.INT, true, d -> (int) Math.clamp(Math.round(d), Integer.MIN_VALUE, Integer.MAX_VALUE));
        static final Kind<Long> LONG = new Kind<>(Codec.LONG, true, Math::round);
        static final Kind<Float> FLOAT = new Kind<>(Codec.FLOAT, false, Double::floatValue);
        static final Kind<Double> DOUBLE = new Kind<>(Codec.DOUBLE, false, d -> d);

        N from(double value) {
            return converter.apply(value);
        }
    }
}
