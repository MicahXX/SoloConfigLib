package me.micahcode.soloconfiglib.impl.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Popup;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Saturation/brightness square, hue bar, optional alpha bar, hex field and presets. */
@ApiStatus.Internal
public final class ColorPickerPopup extends Popup {
    private static final int PAD = 6;
    private static final int SQUARE = 90;
    private static final int BAR = 9;
    private static final int GAP = 5;
    private static final int TITLE = 13;
    private static final int ROW = 14;
    private static final int SWATCH = 10;

    private enum Drag { NONE, SQUARE, HUE, ALPHA }

    private final Component title;
    private final boolean allowAlpha;
    private final List<Integer> presets;
    private final IntConsumer onChange;
    private final int original;
    private final TextInput hex = new TextInput();
    private final Rect bounds;
    private float hue;
    private float saturation;
    private float value;
    private int alpha;
    private Drag drag = Drag.NONE;
    private boolean hexFocused;

    public ColorPickerPopup(Rect anchor, Component title, int argb, boolean allowAlpha, List<Integer> presets,
                            IntConsumer onChange, int screenWidth, int screenHeight) {
        this.title = title;
        this.allowAlpha = allowAlpha;
        this.presets = presets;
        this.onChange = onChange;
        this.original = allowAlpha ? argb : argb | 0xFF000000;
        loadColor(original);
        int width = PAD + SQUARE + GAP + BAR + (allowAlpha ? GAP + BAR : 0) + PAD;
        int perRow = perRow(width);
        int presetRows = (presets.size() + perRow - 1) / perRow;
        int height = PAD + TITLE + SQUARE + GAP + ROW + (presetRows > 0 ? GAP + presetRows * (SWATCH + 2) - 2 : 0) + PAD;
        int x = Math.clamp(anchor.right() - width, 2, Math.max(2, screenWidth - width - 2));
        int y = anchor.bottom() + 2;
        if (y + height > screenHeight - 2) y = Math.max(2, anchor.y() - height - 2);
        this.bounds = new Rect(x, y, width, height);
        hex.maxLength(allowAlpha ? 9 : 7)
                .allow(cp -> cp == '#' || Character.digit(cp, 16) >= 0)
                .onChange(text -> {
                    Integer parsed = parseHex(text);
                    if (parsed != null) {
                        loadColor(allowAlpha ? parsed : parsed | 0xFF000000);
                        onChange.accept(color());
                    }
                });
        hex.setText(toHex(original));
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public void render(Draw d, int mouseX, int mouseY) {
        Theme theme = d.theme();
        d.popupPanel(bounds);
        d.text(title, bounds.x() + PAD, bounds.y() + PAD, bounds.width() - 2 * PAD, theme.text(), true);

        Rect square = square();
        // each 2px column fades from the full color down to black, saturation grows to the right
        for (int x = 0; x < SQUARE; x += 2) {
            int top = hsv(hue, x / (float) (SQUARE - 2), 1);
            d.graphics().fillGradient(square.x() + x, square.y(), square.x() + x + 2, square.bottom(), top, 0xFF000000);
        }
        int mx = square.x() + Math.round(saturation * (SQUARE - 1));
        int my = square.y() + Math.round((1 - value) * (SQUARE - 1));
        d.outline(new Rect(mx - 3, my - 3, 7, 7), 0xFF000000);
        d.outline(new Rect(mx - 2, my - 2, 5, 5), 0xFFFFFFFF);

        Rect hueBar = hueBar();
        for (int i = 0; i < 6; i++) {
            int y1 = hueBar.y() + i * SQUARE / 6;
            int y2 = hueBar.y() + (i + 1) * SQUARE / 6;
            d.graphics().fillGradient(hueBar.x(), y1, hueBar.right(), y2, hsv(i / 6f, 1, 1), hsv((i + 1) / 6f, 1, 1));
        }
        barMarker(d, hueBar, hue);

        if (allowAlpha) {
            Rect alphaBar = alphaBar();
            d.swatch(alphaBar, 0);
            int rgb = hsv(hue, saturation, value);
            d.gradient(alphaBar.inset(1), rgb, rgb & 0xFFFFFF);
            barMarker(d, alphaBar, 1 - alpha / 255f);
        }

        // left half is the color the picker opened with, clicking it goes back to that
        Rect compare = compareRect();
        int half = compare.width() / 2;
        d.swatch(compare, color());
        d.fill(compare.x() + 1, compare.y() + 1, compare.x() + half, compare.bottom() - 1, original);

        Rect hexBox = hexRect();
        boolean valid = parseHex(hex.text()) != null;
        d.textField(hexBox, hexFocused, hexBox.contains(mouseX, mouseY) ? 1 : 0, !valid);
        hex.render(d, hexBox.x() + 4, hexBox.y() + (hexBox.height() - 8) / 2, hexBox.width() - 8, hexFocused,
                Component.literal(allowAlpha ? "#AARRGGBB" : "#RRGGBB"), theme.text(), theme.faint());

        for (int i = 0; i < presets.size(); i++) {
            Rect swatch = presetRect(i);
            d.swatch(swatch, 0xFF000000 | presets.get(i));
            if (swatch.contains(mouseX, mouseY)) d.outline(swatch.grow(1), 0xFFFFFFFF);
        }
        if (square.contains(mouseX, mouseY) || hueBar.contains(mouseX, mouseY)
                || allowAlpha && alphaBar().contains(mouseX, mouseY) || drag != Drag.NONE) {
            d.graphics().requestCursor(CursorTypes.CROSSHAIR);
        } else if (hexBox.contains(mouseX, mouseY)) {
            d.graphics().requestCursor(CursorTypes.IBEAM);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        hexFocused = false;
        if (square().contains(mouseX, mouseY)) drag = Drag.SQUARE;
        else if (hueBar().contains(mouseX, mouseY)) drag = Drag.HUE;
        else if (allowAlpha && alphaBar().contains(mouseX, mouseY)) drag = Drag.ALPHA;
        else if (hexRect().contains(mouseX, mouseY)) {
            hexFocused = true;
            hex.click(context.font(), mouseX, hexRect().x() + 4, false);
            if (doubleClick) hex.selectAll();
            return true;
        } else if (compareRect().contains(mouseX, mouseY) && mouseX < compareRect().centerX()) {
            setColor(original);
            Sounds.click();
            return true;
        } else {
            for (int i = 0; i < presets.size(); i++) {
                if (presetRect(i).contains(mouseX, mouseY)) {
                    // presets are only a hue, so the current alpha stays
                    setColor(alpha << 24 | presets.get(i) & 0xFFFFFF);
                    Sounds.dye();
                    return true;
                }
            }
            return true;
        }
        mouseDragged(event);
        return true;
    }

    @Override
    public void mouseDragged(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        switch (drag) {
            case SQUARE -> {
                Rect square = square();
                saturation = (float) Math.clamp((mouseX - square.x()) / (SQUARE - 1), 0, 1);
                value = 1 - (float) Math.clamp((mouseY - square.y()) / (SQUARE - 1), 0, 1);
            }
            case HUE -> hue = (float) Math.clamp((mouseY - hueBar().y()) / (SQUARE - 1), 0, 0.999);
            case ALPHA -> alpha = Math.round(255 * (1 - (float) Math.clamp((mouseY - alphaBar().y()) / (SQUARE - 1), 0, 1)));
            case NONE -> {
                return;
            }
        }
        onChange.accept(color());
        hex.setText(toHex(color()));
    }

    @Override
    public void mouseReleased(MouseButtonEvent event) {
        drag = Drag.NONE;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!hexFocused) return false;
        if (Keys.isEnter(event)) {
            close();
            return true;
        }
        return hex.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return hexFocused && hex.charTyped(event);
    }

    @Override
    public boolean wantsTextInput() {
        return hexFocused;
    }

    private void setColor(int argb) {
        loadColor(allowAlpha ? argb : argb | 0xFF000000);
        onChange.accept(color());
        hex.setText(toHex(color()));
    }

    // hue is kept on its own so it survives grays and black, where the color has none
    private void loadColor(int argb) {
        float r = (argb >> 16 & 0xFF) / 255f;
        float g = (argb >> 8 & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        if (delta > 0 && max > 0) {
            float h;
            if (max == r) h = ((g - b) / delta) % 6;
            else if (max == g) h = (b - r) / delta + 2;
            else h = (r - g) / delta + 4;
            hue = ((h / 6) % 1 + 1) % 1;
        }
        saturation = max == 0 ? 0 : delta / max;
        value = max;
        alpha = argb >>> 24;
    }

    private int color() {
        return (allowAlpha ? alpha : 0xFF) << 24 | hsv(hue, saturation, value) & 0xFFFFFF;
    }

    private String toHex(int argb) {
        return allowAlpha ? String.format(Locale.ROOT, "#%08X", argb) : String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
    }

    private Integer parseHex(String text) {
        String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() != 6 && !(allowAlpha && digits.length() == 8)) return null;
        try {
            int parsed = (int) Long.parseLong(digits, 16);
            return digits.length() == 6 ? 0xFF000000 | parsed : parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int hsv(float h, float s, float v) {
        float c = v * s;
        float x = c * (1 - Math.abs((h * 6) % 2 - 1));
        float m = v - c;
        float r, g, b;
        switch ((int) (h * 6) % 6) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        return 0xFF000000 | Math.round((r + m) * 255) << 16 | Math.round((g + m) * 255) << 8 | Math.round((b + m) * 255);
    }

    private static void barMarker(Draw d, Rect bar, float t) {
        int y = bar.y() + Math.round(t * (bar.height() - 1));
        d.fill(bar.x() - 2, y - 2, bar.right() + 2, y + 2, 0xFF000000);
        d.fill(bar.x() - 1, y - 1, bar.right() + 1, y + 1, 0xFFFFFFFF);
    }

    private static int perRow(int width) {
        return Math.max(1, (width - PAD * 2 + 2) / (SWATCH + 2));
    }

    private Rect square() {
        return new Rect(bounds.x() + PAD, bounds.y() + PAD + TITLE, SQUARE, SQUARE);
    }

    private Rect hueBar() {
        return new Rect(square().right() + GAP, square().y(), BAR, SQUARE);
    }

    private Rect alphaBar() {
        return new Rect(hueBar().right() + GAP, square().y(), BAR, SQUARE);
    }

    private Rect compareRect() {
        return new Rect(bounds.x() + PAD, square().bottom() + GAP, 28, ROW);
    }

    private Rect hexRect() {
        Rect compare = compareRect();
        return new Rect(compare.right() + 4, compare.y(), bounds.right() - PAD - compare.right() - 4, ROW);
    }

    private Rect presetRect(int index) {
        int perRow = perRow(bounds.width());
        int x = bounds.x() + PAD + index % perRow * (SWATCH + 2);
        int y = compareRect().bottom() + GAP + index / perRow * (SWATCH + 2);
        return new Rect(x, y, SWATCH, SWATCH);
    }
}
