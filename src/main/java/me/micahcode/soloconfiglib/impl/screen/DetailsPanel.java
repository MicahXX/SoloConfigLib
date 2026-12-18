package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.Category;
import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Widget;
import me.micahcode.soloconfiglib.api.option.ChoiceOption;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * The right panel: the last pointed-at entry with its description and preview, and at the bottom
 * search, Undo | Save and Done.
 */
final class DetailsPanel {
    enum Action { NONE, UNDO, SAVE, RESET, DONE }

    private static final int PAD = 6;
    private static final long SAVED_NANOS = 1_000_000_000L;

    private final Map<Action, Anim> hover = new EnumMap<>(Action.class);
    private final Anim saveLit = new Anim(0);
    private Entry<?> shown;
    private Widget details;
    private Rect undo = Rect.EMPTY;
    private Rect save = Rect.EMPTY;
    private Rect done = Rect.EMPTY;
    private Rect reset = Rect.EMPTY;
    private boolean canReset;
    private Rect search = Rect.EMPTY;
    private Rect text = Rect.EMPTY;
    private Rect card = Rect.EMPTY;
    private boolean canSave;
    private boolean canUndo;
    private double scroll;
    private int overflow;
    private long savedAt = Long.MIN_VALUE / 2;

    /** null keeps what was shown before. */
    void show(@Nullable Entry<?> entry) {
        if (entry == null) return;
        if (entry != shown) scroll = 0;
        shown = entry;
        details = null;
    }

    /** Shows a widget instead, like the sidebar card's details. */
    void showWidget(Widget widget) {
        details = widget;
    }

    void clear() {
        shown = null;
        details = null;
    }

    void saved() {
        savedAt = System.nanoTime();
    }

    void layout(Rect panel, @Nullable Widget cardWidget) {
        Rect inner = panel.inset(1);
        int left = inner.x() + 5;
        int full = inner.width() - 10;
        reset = new Rect(left, inner.bottom() - 5 - 16, 16, 16);
        done = new Rect(reset.right() + 3, reset.y(), full - 16 - 3, 16);
        int half = (full - 3) / 2;
        undo = new Rect(left, done.y() - 3 - 16, half, 16);
        save = new Rect(left + full - half, undo.y(), half, 16);
        search = new Rect(left, undo.y() - 6 - 16, full, 16);
        int textBottom = search.y() - 6;
        card = Rect.EMPTY;
        if (cardWidget != null) {
            int cardHeight = cardWidget.height(search.width());
            // the card only shows when the description keeps a sensible amount of room
            if (textBottom - cardHeight - 6 - inner.y() >= 60) {
                card = new Rect(search.x(), textBottom - cardHeight, search.width(), cardHeight);
                textBottom = card.y() - 6;
            }
        }
        text = new Rect(inner.x(), inner.y(), inner.width(), textBottom - inner.y());
    }

    boolean cardAt(double mouseX, double mouseY) {
        return card.contains(mouseX, mouseY);
    }

    Rect searchRect() {
        return search;
    }

    void render(Draw d, @Nullable Widget cardWidget, Category tab, boolean resettable, boolean unsaved, boolean undoable,
                int mouseX, int mouseY) {
        canSave = unsaved;
        canUndo = undoable;
        canReset = resettable;
        renderEntry(d, text, mouseX, mouseY);
        if (cardWidget != null && !card.isEmpty()) cardWidget.render(d, card, mouseX, mouseY);

        d.button(undo, Component.translatable("soloconfiglib.screen.undo"), hover(Action.UNDO, canUndo && undo.contains(mouseX, mouseY)), canUndo);
        double overSave = hover(Action.SAVE, canSave && save.contains(mouseX, mouseY));
        double lit = saveLit.approach(canSave ? 1 : 0, 20);
        boolean justSaved = System.nanoTime() - savedAt < SAVED_NANOS;
        if (lit > 0.5) {
            d.accentButton(save, Component.translatable("soloconfiglib.screen.save"), overSave);
        } else if (justSaved) {
            d.frame(save, 0, false);
            d.centeredText(Component.translatable("soloconfiglib.screen.saved"), save, d.theme().accentText(), true);
        } else {
            d.button(save, Component.translatable("soloconfiglib.screen.save"), 0, false);
        }
        d.button(done, Component.translatable("gui.done"), hover(Action.DONE, done.contains(mouseX, mouseY)), true);

        boolean overReset = reset.contains(mouseX, mouseY);
        d.frame(reset, hover(Action.RESET, canReset && overReset), canReset);
        d.resetIcon(reset.x() + (reset.width() - 8) / 2, reset.y() + (reset.height() - 8) / 2, canReset ? d.theme().text() : d.theme().disabledText());
        if (overReset) {
            d.graphics().setTooltipForNextFrame(d.font(), Component.translatable("soloconfiglib.screen.resetTab", tab.name()), mouseX, mouseY);
        }
    }

    private double hover(Action action, boolean over) {
        return hover.computeIfAbsent(action, a -> new Anim(0)).approach(over ? 1 : 0, over ? 40 : 25);
    }

    private void renderEntry(Draw d, Rect area, int mouseX, int mouseY) {
        if (area.height() <= 0) return;
        Theme theme = d.theme();
        int x = area.x() + PAD;
        int width = area.width() - 2 * PAD;
        if (overflow > 0 && details == null && shown != null) width -= 5;
        scroll = Math.clamp(scroll, 0, overflow);
        int y = area.y() + PAD + 1;
        d.clip(area);
        if (details != null) {
            details.render(d, new Rect(x, y, width, details.height(width)), mouseX, mouseY);
            d.endClip();
            return;
        }
        if (shown == null) {
            d.wrappedText(Component.translatable("soloconfiglib.screen.hint"), x, y, width, theme.faint(), false);
            d.endClip();
            return;
        }
        y -= (int) Math.round(scroll);
        y = d.wrappedText(shown.name(), x, y, width, theme.text(), true);
        y += 2;
        d.fill(x, y, x + width, y + 1, theme.rule());
        y += 5;
        Component description = shown.description();
        if (description != null) y = d.wrappedText(description, x, y, width, theme.description(), false);
        if (shown instanceof ChoiceOption<?> choice) y = choiceDescription(d, choice, x, y, width);
        Component reason = shown.disabledReason();
        if (reason != null) {
            y += 4;
            d.lockIcon(x, y, theme.error());
            y = d.wrappedText(reason, x + 8, y, width - 8, theme.error(), false);
        }
        if (shown.isRestartRequired()) {
            y += 4;
            y = d.wrappedText(Component.translatable("soloconfiglib.screen.restartNote"), x, y, width, theme.faint(), false);
        }
        Widget preview = shown.preview();
        if (preview != null) {
            y += 6;
            int height = preview.height(width);
            Rect box = new Rect(x - 1, y, width + 2, height + 2);
            d.well(box);
            d.clip(box.inset(1));
            preview.render(d, box.inset(1), mouseX, mouseY);
            d.endClip();
            y = box.bottom();
        }
        d.endClip();
        overflow = Math.max(0, y + (int) Math.round(scroll) + PAD - area.bottom());
        Rect track = new Rect(area.right() - 7, area.y() + 2, 6, area.height() - 4);
        d.scrollbar(track, area.height(), area.height() + overflow, scroll, 0);
    }

    /** Long descriptions scroll. */
    void scroll(double mouseX, double mouseY, double amount) {
        if (text.contains(mouseX, mouseY)) scroll = Math.clamp(scroll - amount * 12, 0, overflow);
    }

    private static <T> int choiceDescription(Draw d, ChoiceOption<T> choice, int x, int y, int width) {
        Component text = choice.valueDescription(choice.pending());
        if (text == null) return y;
        y += 4;
        Component line = choice.format(choice.pending()).copy().append(": ").append(text);
        return d.wrappedText(line, x, y, width, d.theme().faint(), false);
    }

    Action actionAt(double mouseX, double mouseY) {
        if (done.contains(mouseX, mouseY)) return Action.DONE;
        if (canSave && save.contains(mouseX, mouseY)) return Action.SAVE;
        if (canUndo && undo.contains(mouseX, mouseY)) return Action.UNDO;
        if (canReset && reset.contains(mouseX, mouseY)) return Action.RESET;
        return Action.NONE;
    }
}
