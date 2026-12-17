package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Colors;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.option.ChoiceOption;

import java.util.List;

/** The value button shared by the dropdown and the cycle button: icon, name, color strip, chevron. */
final class ChoiceVisuals {
    private ChoiceVisuals() {
    }

    static <T> void drawValue(Draw d, Rect area, ChoiceOption<T> option, double hover, boolean enabled, boolean chevron) {
        Theme theme = d.theme();
        d.frame(area, hover, enabled);
        T value = option.pending();
        int textX = area.x() + 5;
        int textRight = area.right() - (chevron ? 13 : 5);
        Icon icon = option.icon(value);
        if (icon != null) {
            d.icon(icon, area.x() + 3, area.y() + (area.height() - 12) / 2, 0.75f);
            textX = area.x() + 18;
        }
        List<Integer> swatches = option.swatches(value);
        if (swatches != null && !swatches.isEmpty()) {
            int stripX = textRight - swatches.size() * 3;
            d.swatchStrip(swatches, stripX, area.y() + (area.height() - 6) / 2, 3, 6);
            textRight = stripX - 4;
        }
        int color = enabled ? theme.text() : theme.disabledText();
        if (chevron) {
            d.text(option.format(value), textX, area.y() + (area.height() - 8) / 2, textRight - textX, color, enabled);
            d.chevronDown(area.right() - 10, area.centerY() - 1, enabled ? Colors.mix(theme.faint(), theme.text(), hover) : theme.disabledText());
        } else {
            int width = d.font().width(option.format(value));
            int x = icon == null && swatches == null ? area.centerX() - Math.min(width, textRight - textX) / 2 : textX;
            d.text(option.format(value), Math.max(textX, x), area.y() + (area.height() - 8) / 2, textRight - Math.max(textX, x), color, enabled);
        }
    }
}
