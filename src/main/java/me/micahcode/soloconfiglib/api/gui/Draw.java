package me.micahcode.soloconfiglib.api.gui;

import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Draws themed panels, buttons, sliders and text for custom controls and previews. hover values go
 * from 0 to 1.
 */
public final class Draw {
    private static final Identifier LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HOVERED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
    private static final Identifier SLIDER = Identifier.withDefaultNamespace("widget/slider");
    private static final Identifier SLIDER_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/slider_highlighted");
    private static final Identifier SLIDER_HANDLE = Identifier.withDefaultNamespace("widget/slider_handle");
    private static final Identifier SLIDER_HANDLE_HOVERED = Identifier.withDefaultNamespace("widget/slider_handle_highlighted");
    private static final Identifier TEXT_FIELD = Identifier.withDefaultNamespace("widget/text_field");
    private static final Identifier TEXT_FIELD_FOCUSED = Identifier.withDefaultNamespace("widget/text_field_highlighted");
    private static final Identifier SCROLLER = Identifier.withDefaultNamespace("widget/scroller");
    private static final Identifier SCROLLER_BACKGROUND = Identifier.withDefaultNamespace("widget/scroller_background");
    private static final FormattedText ELLIPSIS = FormattedText.of("…");

    // '#' is a pixel
    // an arrow turning back, 8 x 8
    private static final String[] RESET_ICON = {
            "...###..",
            "#.#...#.",
            "##.....#",
            "###....#",
            ".......#",
            "#......#",
            ".#....#.",
            "..####..",
    };
    private static final String[] MAGNIFIER_ICON = {
            ".###...",
            "#...#..",
            "#...#..",
            "#...#..",
            ".###...",
            ".....#.",
            "......#",
    };
    private static final String[] CHECK_ICON = {
            "......#",
            ".....##",
            "#...##.",
            "##.##..",
            ".###...",
            "..#....",
    };
    private static final String[] LOCK_ICON = {
            ".###.",
            "#...#",
            "#...#",
            "#####",
            "##.##",
            "##.##",
            "#####",
    };

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final Theme theme;

    public Draw(GuiGraphicsExtractor graphics, Font font, Theme theme) {
        this.graphics = graphics;
        this.font = font;
        this.theme = theme;
    }

    public GuiGraphicsExtractor graphics() {
        return graphics;
    }

    public Font font() {
        return font;
    }

    public Theme theme() {
        return theme;
    }

    public void fill(Rect r, int color) {
        if (r.width() > 0 && r.height() > 0) graphics.fill(r.x(), r.y(), r.right(), r.bottom(), color);
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y2, color);
    }

    public void gradient(Rect r, int top, int bottom) {
        graphics.fillGradient(r.x(), r.y(), r.right(), r.bottom(), top, bottom);
    }

    public void outline(Rect r, int color) {
        graphics.fill(r.x(), r.y(), r.right(), r.y() + 1, color);
        graphics.fill(r.x(), r.bottom() - 1, r.right(), r.bottom(), color);
        graphics.fill(r.x(), r.y() + 1, r.x() + 1, r.bottom() - 1, color);
        graphics.fill(r.right() - 1, r.y() + 1, r.right(), r.bottom() - 1, color);
    }

    public void bevel(Rect r, int light, int dark) {
        graphics.fill(r.x(), r.y(), r.right(), r.y() + 1, light);
        graphics.fill(r.x(), r.y() + 1, r.x() + 1, r.bottom() - 1, light);
        graphics.fill(r.x(), r.bottom() - 1, r.right(), r.bottom(), dark);
        graphics.fill(r.right() - 1, r.y() + 1, r.right(), r.bottom() - 1, dark);
    }

    /** Clips until endClip(), nests. */
    public void clip(Rect r) {
        graphics.enableScissor(r.x(), r.y(), r.right(), r.bottom());
    }

    public void endClip() {
        graphics.disableScissor();
    }

    public void panel(Rect r, int background) {
        panel(r, background, r.x(), r.x());
    }

    /** A panel whose top edge stays open between openFrom and openTo, for a tab standing on it. */
    public void panel(Rect r, int background, int openFrom, int openTo) {
        panelBackground(r, background);
        bevel(r, theme.panelLight(), theme.panelDark());
        if (theme.panelLine() != 0) graphics.fill(r.x(), r.y(), r.right(), r.y() + 1, theme.panelLine());
        if (openTo > openFrom) {
            // repaint the edge with the inside so it matches the rest of the panel exactly
            panelBackground(new Rect(openFrom, r.y(), openTo - openFrom, 1), background);
        }
    }

    /**
     * Just the inside of a panel. Textures line up with the screen, so two touching pieces look like
     * one surface.
     */
    public void panelBackground(Rect r, int background) {
        if (theme.texturedPanels()) {
            Screen.extractMenuBackgroundTexture(graphics, LIST_BACKGROUND, r.x(), r.y(), r.x(), r.y(), r.width(), r.height());
            fill(r, 0xA0000000);
        } else {
            fill(r, background);
        }
    }

    public void popupPanel(Rect r) {
        outline(r.grow(1), 0x80000000);
        fill(r, theme.popup() | 0xFF000000);
        bevel(r, theme.panelLight(), theme.panelDark());
        if (theme.panelLine() != 0) graphics.fill(r.x(), r.y(), r.right(), r.y() + 1, theme.panelLine());
    }

    public void well(Rect r) {
        fill(r, theme.well());
        if (theme.wellEdge() != 0) outline(r, theme.wellEdge());
        else bevel(r, 0x80000000, 0x10FFFFFF);
    }

    public void frame(Rect r, double hover, boolean enabled) {
        if (theme.spriteControls()) {
            Identifier sprite = !enabled ? BUTTON_DISABLED : hover > 0.5 ? BUTTON_HOVERED : BUTTON;
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, r.x(), r.y(), r.width(), r.height());
            return;
        }
        fill(r, enabled ? Colors.mix(theme.frameBorder(), theme.frameBorderHover(), hover) : theme.frameBorder());
        Rect face = r.inset(1);
        if (!enabled) {
            fill(face, theme.faceDisabled());
            return;
        }
        gradient(face, Colors.mix(theme.faceTop(), theme.faceTopHover(), hover),
                Colors.mix(theme.faceBottom(), theme.faceBottomHover(), hover));
        graphics.fill(face.x(), face.y(), face.right(), face.y() + 1, theme.faceShine());
        graphics.fill(face.x(), face.y() + 1, face.x() + 1, face.bottom() - 1, Colors.fade(theme.faceShine(), 0.5));
        graphics.fill(face.x(), face.bottom() - 1, face.right(), face.bottom(), theme.faceShade());
    }

    public void button(Rect r, Component label, double hover, boolean enabled) {
        frame(r, hover, enabled);
        int color = !enabled ? theme.disabledText() : theme.text();
        centeredText(label, r, color, enabled);
    }

    /** Accent filled button. With sprite controls it's just a normal button. */
    public void accentButton(Rect r, Component label, double hover) {
        if (theme.spriteControls()) {
            button(r, label, hover, true);
            return;
        }
        // a normal button with lit text, a filled block of color would shout louder than anything vanilla does
        frame(r, hover, true);
        centeredText(label, r, theme.accentText(), true);
    }

    /** A closed dropdown, the value on a button with a chevron. Open it with ControlContext.dropdown. */
    public void dropdown(Rect r, Component value, double hover, boolean enabled) {
        frame(r, hover, enabled);
        int textX = r.x() + 5;
        text(value, textX, r.y() + (r.height() - 8) / 2, r.right() - 13 - textX, enabled ? theme.text() : theme.disabledText(), enabled);
        chevronDown(r.right() - 10, r.centerY() - 1, enabled ? Colors.mix(theme.faint(), theme.text(), hover) : theme.disabledText());
    }

    public void onOffButton(Rect r, boolean on, Component onLabel, Component offLabel, double hover, boolean enabled) {
        frame(r, hover, enabled);
        int color = !enabled ? theme.disabledText() : on ? theme.accentText() : 0xFF9A9A9A;
        centeredText(on ? onLabel : offLabel, r, color, enabled);
    }

    /** fraction goes from 0 to 1. */
    public void slider(Rect r, double fraction, Component label, double hover, boolean enabled) {
        int handleX = r.x() + (int) Math.round(Math.clamp(fraction, 0, 1) * (r.width() - 8));
        if (theme.spriteControls()) {
            graphics.blitSprite(GuiPipeline.TEXTURED, hover > 0.5 && enabled ? SLIDER_HIGHLIGHTED : SLIDER, r.x(), r.y(), r.width(), r.height());
            graphics.blitSprite(GuiPipeline.TEXTURED, hover > 0.5 && enabled ? SLIDER_HANDLE_HOVERED : SLIDER_HANDLE, handleX, r.y(), 8, r.height());
        } else {
            fill(r, enabled ? Colors.mix(theme.frameBorder(), Colors.darken(theme.frameBorderHover(), 0.5), hover) : theme.frameBorder());
            Rect groove = r.inset(1);
            fill(groove, theme.groove());
            graphics.fill(groove.x(), groove.y(), groove.right(), groove.y() + 1, 0x60000000);
            if (enabled) graphics.fill(groove.x(), groove.y() + 1, handleX, groove.bottom(), theme.grooveFill());
            frame(new Rect(handleX, r.y(), 8, r.height()), hover, enabled);
        }
        centeredText(label, r, enabled ? theme.text() : theme.disabledText(), true);
    }

    /** Only the frame, draw the text inside r.inset(4). */
    public void textField(Rect r, boolean focused, double hover, boolean invalid) {
        if (theme.spriteControls() && !invalid) {
            graphics.blitSprite(GuiPipeline.TEXTURED, focused ? TEXT_FIELD_FOCUSED : TEXT_FIELD, r.x(), r.y(), r.width(), r.height());
            return;
        }
        int border = invalid ? theme.error()
                : focused ? theme.fieldBorderFocused()
                : Colors.mix(theme.fieldBorder(), Colors.lighten(theme.fieldBorder(), 0.25), hover);
        fill(r, border);
        fill(r.inset(1), theme.fieldFill());
    }

    /** Draws nothing when everything fits. scroll is in pixels. */
    public void scrollbar(Rect track, int viewHeight, int contentHeight, double scroll, double hover) {
        if (contentHeight <= viewHeight) return;
        int thumbHeight = Math.max(16, track.height() * viewHeight / contentHeight);
        double maxScroll = contentHeight - viewHeight;
        int thumbY = track.y() + (int) Math.round(scroll / maxScroll * (track.height() - thumbHeight));
        int x = track.right() - 6;
        if (theme.spriteControls()) {
            graphics.blitSprite(GuiPipeline.TEXTURED, SCROLLER_BACKGROUND, x, track.y(), 6, track.height());
            graphics.blitSprite(GuiPipeline.TEXTURED, SCROLLER, x, thumbY, 6, thumbHeight);
            return;
        }
        graphics.fill(x, track.y(), track.right(), track.bottom(), 0x60000000);
        frame(new Rect(x, thumbY, 6, thumbHeight), hover, true);
    }

    public void swatch(Rect r, int argb) {
        fill(r, 0xFF000000);
        Rect inner = r.inset(1);
        if ((argb >>> 24) < 0xFF) {
            for (int y = inner.y(); y < inner.bottom(); y += 3) {
                for (int x = inner.x(); x < inner.right(); x += 3) {
                    boolean dark = ((x - inner.x()) / 3 + (y - inner.y()) / 3) % 2 == 0;
                    graphics.fill(x, y, Math.min(x + 3, inner.right()), Math.min(y + 3, inner.bottom()), dark ? 0xFF8A8A8A : 0xFFC8C8C8);
                }
            }
        }
        fill(inner, argb);
    }

    public void swatchStrip(List<Integer> colors, int x, int y, int cellWidth, int height) {
        int width = colors.size() * cellWidth;
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF000000);
        for (int i = 0; i < colors.size(); i++) {
            graphics.fill(x + i * cellWidth, y, x + (i + 1) * cellWidth, y + height, 0xFF000000 | colors.get(i));
        }
    }

    public void item(ItemStack stack, int x, int y, float scale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.item(stack, 0, 0);
        graphics.pose().popMatrix();
    }

    public void icon(Icon icon, int x, int y, float scale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        icon.draw(this, 0, 0);
        graphics.pose().popMatrix();
    }

    public void texture(Identifier texture, int x, int y, int width, int height) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, width, height, width, height);
    }

    public void sprite(Identifier sprite, int x, int y, int width, int height) {
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
    }

    public void chevronDown(int x, int y, int color) {
        graphics.fill(x, y, x + 5, y + 1, color);
        graphics.fill(x + 1, y + 1, x + 4, y + 2, color);
        graphics.fill(x + 2, y + 2, x + 3, y + 3, color);
    }

    public void chevronUp(int x, int y, int color) {
        graphics.fill(x + 2, y, x + 3, y + 1, color);
        graphics.fill(x + 1, y + 1, x + 4, y + 2, color);
        graphics.fill(x, y + 2, x + 5, y + 3, color);
    }

    public void chevronRight(int x, int y, int color) {
        graphics.fill(x, y, x + 1, y + 5, color);
        graphics.fill(x + 1, y + 1, x + 2, y + 4, color);
        graphics.fill(x + 2, y + 2, x + 3, y + 3, color);
    }

    public void chevronLeft(int x, int y, int color) {
        graphics.fill(x + 2, y, x + 3, y + 5, color);
        graphics.fill(x + 1, y + 1, x + 2, y + 4, color);
        graphics.fill(x, y + 2, x + 1, y + 3, color);
    }

    public void resetIcon(int x, int y, int color) {
        glyph(RESET_ICON, x, y, color);
    }

    public void checkIcon(int x, int y, int color) {
        glyph(CHECK_ICON, x, y, color);
    }

    public void lockIcon(int x, int y, int color) {
        glyph(LOCK_ICON, x, y, color);
    }

    public void plusIcon(int x, int y, int color) {
        graphics.fill(x + 2, y, x + 3, y + 5, color);
        graphics.fill(x, y + 2, x + 5, y + 3, color);
    }

    public void crossIcon(int x, int y, int color) {
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            graphics.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, color);
        }
    }

    /** 7 x 7, in one color. The lib's search field uses vanilla's colored search sprite instead. */
    public void magnifier(int x, int y, int color) {
        glyph(MAGNIFIER_ICON, x, y, color);
    }

    public void gripIcon(int x, int y, int color) {
        for (int i = 0; i < 3; i++) graphics.fill(x, y + i * 2, x + 5, y + i * 2 + 1, color);
    }

    private void glyph(String[] rows, int x, int y, int color) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                if (rows[row].charAt(col) == '#') graphics.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    public void text(Component text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void text(FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void text(Component text, int x, int y, int maxWidth, int color, boolean shadow) {
        graphics.text(font, ellipsize(text, maxWidth), x, y, color, shadow);
    }

    public void centeredText(Component text, Rect r, int color, boolean shadow) {
        FormattedCharSequence shown = ellipsize(text, r.width() - 6);
        int width = font.width(shown);
        graphics.text(font, shown, r.centerX() - width / 2, r.y() + (r.height() - 8) / 2, color, shadow);
    }

    /** Returns the y below the last line. */
    public int wrappedText(Component text, int x, int y, int width, int color, boolean shadow) {
        for (FormattedCharSequence line : font.split(text, width)) {
            graphics.text(font, line, x, y, color, shadow);
            y += font.lineHeight + 1;
        }
        return y;
    }

    public int wrappedHeight(Component text, int width) {
        return font.split(text, width).size() * (font.lineHeight + 1);
    }

    public void heading(Component text, int x, int y, int maxWidth) {
        Component shown = theme.boldHeadings() ? text.copy().withStyle(ChatFormatting.BOLD) : text;
        graphics.text(font, ellipsize(shown, maxWidth), x, y, theme.heading(), true);
    }

    public void smallText(Component text, int x, int y, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(0.75f, 0.75f);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    public FormattedCharSequence ellipsize(Component text, int maxWidth) {
        return ellipsize(font, text, maxWidth);
    }

    public static FormattedCharSequence ellipsize(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text.getVisualOrderText();
        FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width(ELLIPSIS)));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, ELLIPSIS));
    }

    public static String ellipsize(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("…"))) + "…";
    }
}
