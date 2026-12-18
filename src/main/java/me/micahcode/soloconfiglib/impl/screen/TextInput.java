package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.gui.Colors;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;
import java.util.function.IntPredicate;

/** One line of editable text with cursor, selection and clipboard. Draws only the text, not the box. */
@ApiStatus.Internal
public final class TextInput {
    private String text = "";
    private int cursor;
    private int anchor;
    private int scroll;
    private int pressed;
    private boolean dragged;
    private int maxLength = 256;
    private IntPredicate allowed = codepoint -> true;
    private Consumer<String> listener = text -> {
    };
    private long blinkStart = System.currentTimeMillis();

    public String text() {
        return text;
    }

    /** Doesn't call the listener. */
    public void setText(String text) {
        this.text = text.length() > maxLength ? text.substring(0, maxLength) : text;
        cursor = anchor = this.text.length();
        scroll = 0;
    }

    public TextInput maxLength(int maxLength) {
        this.maxLength = maxLength;
        if (text.length() > maxLength) setText(text);
        return this;
    }

    public TextInput allow(IntPredicate allowed) {
        this.allowed = allowed;
        return this;
    }

    public TextInput onChange(Consumer<String> listener) {
        this.listener = listener;
        return this;
    }

    public void selectAll() {
        anchor = 0;
        cursor = text.length();
    }

    public boolean keyPressed(KeyEvent event) {
        blinkStart = System.currentTimeMillis();
        if (event.isSelectAll()) {
            selectAll();
            return true;
        }
        if (event.isCopy()) {
            if (hasSelection()) Minecraft.getInstance().keyboardHandler.setClipboard(selected());
            return true;
        }
        if (event.isCut()) {
            if (hasSelection()) {
                Minecraft.getInstance().keyboardHandler.setClipboard(selected());
                replaceSelection("");
            }
            return true;
        }
        if (event.isPaste()) {
            replaceSelection(Minecraft.getInstance().keyboardHandler.getClipboard());
            return true;
        }
        boolean select = event.hasShiftDown();
        boolean word = event.hasControlDown();
        switch (event.key()) {
            case Keys.BACKSPACE -> {
                if (!hasSelection()) anchor = word ? wordStart(cursor) : previous(cursor);
                replaceSelection("");
            }
            case Keys.DELETE -> {
                if (!hasSelection()) anchor = word ? wordEnd(cursor) : next(cursor);
                replaceSelection("");
            }
            case Keys.LEFT -> moveTo(word ? wordStart(cursor)
                    : hasSelection() && !select ? Math.min(cursor, anchor) : previous(cursor), select);
            case Keys.RIGHT -> moveTo(word ? wordEnd(cursor)
                    : hasSelection() && !select ? Math.max(cursor, anchor) : next(cursor), select);
            case Keys.HOME -> moveTo(0, select);
            case Keys.END -> moveTo(text.length(), select);
            default -> {
                return false;
            }
        }
        return true;
    }

    public boolean charTyped(CharacterEvent event) {
        if (!event.isAllowedChatCharacter()) return false;
        replaceSelection(event.codepointAsString());
        blinkStart = System.currentTimeMillis();
        return true;
    }

    /** textX is where render() drew the text. */
    public void click(Font font, double mouseX, int textX, boolean extendSelection) {
        pressed = indexAt(font, mouseX, textX);
        dragged = false;
        moveTo(pressed, extendSelection);
        blinkStart = System.currentTimeMillis();
    }

    /** Selects from where the mouse went down to where it is now. */
    public void drag(Font font, double mouseX, int textX) {
        int index = indexAt(font, mouseX, textX);
        if (!dragged && index == pressed) return;
        dragged = true;
        anchor = Math.min(pressed, text.length());
        cursor = index;
        blinkStart = System.currentTimeMillis();
    }

    private int indexAt(Font font, double mouseX, int textX) {
        int start = Math.min(scroll, text.length());
        if (mouseX < textX) return previous(start);
        return start + font.plainSubstrByWidth(text.substring(start), (int) Math.round(mouseX - textX)).length();
    }

    // whole characters, an emoji is two chars
    private int previous(int index) {
        return index <= 0 ? 0 : text.offsetByCodePoints(index, -1);
    }

    private int next(int index) {
        return index >= text.length() ? text.length() : text.offsetByCodePoints(index, 1);
    }

    public void render(Draw d, int x, int y, int width, boolean focused, Component placeholder, int color, int hintColor) {
        Font font = d.font();
        scroll = Math.min(scroll, text.length());
        if (cursor < scroll) scroll = cursor;
        while (scroll < cursor && font.width(text.substring(scroll, cursor)) > width - 2) scroll++;
        String visible = font.plainSubstrByWidth(text.substring(scroll), width);

        if (text.isEmpty()) d.text(placeholder, x, y, width, hintColor, false);
        if (focused && hasSelection()) {
            int from = Math.clamp(Math.min(cursor, anchor) - scroll, 0, visible.length());
            int to = Math.clamp(Math.max(cursor, anchor) - scroll, 0, visible.length());
            d.fill(x + font.width(visible.substring(0, from)), y - 1, x + font.width(visible.substring(0, to)), y + 9,
                    Colors.fade(d.theme().accent(), 0.45));
        }
        d.text(visible, x, y, color, false);
        // restarts on every key so the cursor is visible while typing
        if (focused && (System.currentTimeMillis() - blinkStart) / 530 % 2 == 0) {
            int cursorX = x + font.width(visible.substring(0, Math.clamp(cursor - scroll, 0, visible.length())));
            d.fill(cursorX, y - 1, cursorX + 1, y + 9, color | 0xFF000000);
        }
    }

    private boolean hasSelection() {
        return cursor != anchor;
    }

    private String selected() {
        return text.substring(Math.min(cursor, anchor), Math.max(cursor, anchor));
    }

    private void replaceSelection(String insert) {
        StringBuilder filtered = new StringBuilder();
        insert.codePoints().filter(cp -> cp >= 32 && cp != 127 && allowed.test(cp)).forEach(filtered::appendCodePoint);
        int from = Math.min(cursor, anchor);
        int to = Math.max(cursor, anchor);
        int room = maxLength - (text.length() - (to - from));
        String added = filtered.length() > room ? filtered.substring(0, Math.max(0, room)) : filtered.toString();
        if (!added.isEmpty() && Character.isHighSurrogate(added.charAt(added.length() - 1))) added = added.substring(0, added.length() - 1);
        String updated = text.substring(0, from) + added + text.substring(to);
        boolean changed = !updated.equals(text);
        text = updated;
        cursor = anchor = from + added.length();
        if (changed) listener.accept(text);
    }

    private void moveTo(int index, boolean extendSelection) {
        cursor = Math.clamp(index, 0, text.length());
        if (!extendSelection) anchor = cursor;
    }

    private int wordStart(int from) {
        int i = from;
        while (i > 0 && text.charAt(i - 1) == ' ') i--;
        while (i > 0 && text.charAt(i - 1) != ' ') i--;
        return i;
    }

    private int wordEnd(int from) {
        int i = from;
        while (i < text.length() && text.charAt(i) == ' ') i++;
        while (i < text.length() && text.charAt(i) != ' ') i++;
        return i;
    }
}
