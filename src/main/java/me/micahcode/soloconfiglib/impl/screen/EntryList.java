package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.Group;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Colors;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.option.TextEntry;
import me.micahcode.soloconfiglib.api.option.WidgetEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** The scrolling middle page: a heading and a faint block per group, one row per entry. */
final class EntryList {
    private static final int HEADING = 16;
    private static final int GROUP_GAP = 8;
    private static final int ROW = 22;
    private static final int CONTROL = 16;
    private static final int BLOCK_PAD = 6;
    private static final int MAX_COLUMN = 320;
    private static final int BOTTOM_ROOM = 8;
    private static final double GLOW_IN = 0.12;
    private static final double GLOW_OUT = 0.45;

    /** A group as the page shows it. title is null for the untitled group at the top. */
    record Section(Group group, @Nullable Component title, List<Entry<?>> entries, boolean foldable) {
    }

    private record Heading(Section section, Rect rect) {
    }

    private record Item(Section section, @Nullable Entry<?> entry, int y, int height) {
    }

    private record Block(Group group, int top, int bottom) {
    }

    record Row(Entry<?> entry, Control control, Rect rect, Rect controlRect, Rect reset, boolean enabled) {
    }

    private final Function<Entry<?>, Control> controls;
    private final List<Item> items = new ArrayList<>();
    private final List<Block> blocks = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final List<Heading> headings = new ArrayList<>();
    private final Map<Group, Boolean> folded = new HashMap<>();
    private final ScrollDrag scrollDrag = new ScrollDrag();
    private final Map<Object, Anim> anims = new HashMap<>();
    private final Anim scroll = new Anim(0);
    private final Anim scrollbarAlpha = new Anim(0);
    private Rect view = Rect.EMPTY;
    private int contentHeight;
    private double targetScroll;
    private double scrollNow;
    private long lastScrollNanos;
    private int pageOffset;
    private Entry<?> hovered;
    private Entry<?> selected;
    private Group flashGroup;
    private long flashStart = -1;
    private Group pendingGroup;
    private Entry<?> pendingEntry;

    EntryList(Function<Entry<?>, Control> controls) {
        this.controls = controls;
    }

    /** Cheap enough to run every frame, so rows can fold in and out smoothly. */
    void layout(List<Section> sections, Rect view, int pageOffset) {
        this.view = view;
        this.pageOffset = pageOffset;
        items.clear();
        blocks.clear();
        int width = columnWidth();
        int y = 4;
        boolean first = true;
        for (Section section : sections) {
            boolean folded = isFolded(section);
            // a group whose rows are all hidden takes its heading with it
            boolean any = section.entries().stream().anyMatch(Entry::isVisible);
            double shown = Colors.easeInOut(anim("group", section.group(), any ? 1 : 0).approach(any ? 1 : 0, 20));
            if (!first) y += (int) Math.round(GROUP_GAP * shown);
            first &= shown == 0;
            int headingHeight = section.title() != null ? (int) Math.round(HEADING * shown) : 0;
            items.add(new Item(section, null, y, headingHeight));
            y += headingHeight;
            int blockTop = y;
            for (Entry<?> entry : section.entries()) {
                boolean visible = !folded && entry.isVisible();
                double amount = Colors.easeInOut(anim("fold", entry, visible ? 1 : 0).approach(visible ? 1 : 0, 20));
                int height = (int) Math.round(rowHeight(entry, width) * amount);
                items.add(new Item(section, entry, y, height));
                y += height;
            }
            blocks.add(new Block(section.group(), blockTop, y));
        }
        contentHeight = y + BOTTOM_ROOM;
        if (pendingGroup != null) {
            for (Item item : items) {
                if (item.entry() == null && item.section().group() == pendingGroup) {
                    targetScroll = item.y() - 4;
                    break;
                }
            }
            pendingGroup = null;
        }
        if (pendingEntry != null) {
            for (Item item : items) {
                if (item.entry() != pendingEntry) continue;
                if (item.y() < targetScroll) targetScroll = item.y() - 4;
                else if (item.y() + item.height() > targetScroll + view.height()) targetScroll = item.y() + item.height() - view.height() + 4;
            }
            pendingEntry = null;
        }
        targetScroll = Math.clamp(targetScroll, 0, maxScroll());
        scrollNow = scroll.approach(targetScroll, 22);
    }

    private boolean isFolded(Section section) {
        return section.foldable() && folded.getOrDefault(section.group(), section.group().isCollapsedByDefault());
    }

    /** Folds or unfolds the group if its heading is there. */
    boolean toggleHeadingAt(double mouseX, double mouseY) {
        if (!view.contains(mouseX, mouseY)) return false;
        for (Heading heading : headings) {
            if (!heading.rect().contains(mouseX, mouseY)) continue;
            folded.put(heading.section().group(), !isFolded(heading.section()));
            if (selected != null && selected.group() == heading.section().group()) selected = null;
            return true;
        }
        return false;
    }

    private int rowHeight(Entry<?> entry, int width) {
        Control control = controls.apply(entry);
        return switch (control.layout()) {
            case INLINE -> ROW;
            case BLOCK -> ROW + control.height(width) + 3;
            case WIDE -> control.height(width) + 4;
        };
    }

    private int columnWidth() {
        return Math.max(40, Math.min(MAX_COLUMN, view.width() - 2 * BLOCK_PAD - 14));
    }

    private int columnX() {
        return view.x() + (view.width() - 6 - columnWidth()) / 2 + pageOffset;
    }

    void render(Draw d, int mouseX, int mouseY, boolean interactive) {
        Theme theme = d.theme();
        rows.clear();
        headings.clear();
        hovered = null;
        boolean mouseInside = interactive && view.contains(mouseX, mouseY);
        int width = columnWidth();
        int x = columnX();
        int scrolled = (int) Math.round(scrollNow);

        d.clip(view);
        for (Block block : blocks) {
            int top = view.y() + block.top() - scrolled;
            int bottom = view.y() + block.bottom() - scrolled;
            if (bottom > top) d.fill(x - BLOCK_PAD, top, x + width + BLOCK_PAD, bottom, theme.groupTone());
        }
        renderGlow(d, x, width, scrolled);
        for (Item item : items) {
            int top = view.y() + item.y() - scrolled;
            int height = item.height();
            if (height <= 0 || top > view.bottom() || top + height < view.y()) continue;
            if (item.entry() == null) {
                renderHeading(d, item.section(), x, top, width, height, mouseInside, mouseX, mouseY);
                continue;
            }
            Entry<?> entry = item.entry();
            int full = rowHeight(entry, width);
            Rect rect = new Rect(x - BLOCK_PAD, top, width + 2 * BLOCK_PAD, full);
            if (height < full) {
                // folding in or out, clip it and keep it from reacting until it settles
                d.clip(new Rect(view.x(), top, view.width(), height));
                renderRow(d, entry, rect, x, width, false, mouseX, mouseY);
                d.endClip();
                continue;
            }
            boolean over = mouseInside && rect.contains(mouseX, mouseY);
            if (over) hovered = entry;
            rows.add(renderRow(d, entry, rect, x, width, over, mouseX, mouseY));
        }
        d.endClip();

        boolean active = mouseInside || System.nanoTime() - lastScrollNanos < 800_000_000L;
        double alpha = scrollbarAlpha.approach(active ? 1 : 0.45, 12);
        d.scrollbar(track(), view.height(), contentHeight, scrollNow, scrollDrag.active() ? 1 : alpha);
    }

    private void renderHeading(Draw d, Section section, int x, int top, int width, int height, boolean mouseInside, int mouseX, int mouseY) {
        if (height < HEADING) {
            d.clip(new Rect(view.x(), top, view.width(), height));
            d.heading(section.title(), x, top + 5, width);
            d.endClip();
            return;
        }
        Theme theme = d.theme();
        d.heading(section.title(), x, top + 5, width - 20);
        if (!section.foldable()) return;
        Rect rect = new Rect(x - BLOCK_PAD, top, width + 2 * BLOCK_PAD, HEADING);
        headings.add(new Heading(section, rect));
        boolean over = mouseInside && rect.contains(mouseX, mouseY);
        boolean folded = isFolded(section);
        double hover = anim("heading", section.group(), 0).approach(over ? 1 : 0, over ? 40 : 25);
        Component title = theme.boldHeadings() ? section.title().copy().withStyle(ChatFormatting.BOLD) : section.title();
        int markX = x + Math.min(width - 20, d.font().width(title)) + 5;
        if (folded) d.chevronRight(markX + 1, top + 6, Colors.mix(theme.faint(), theme.text(), hover));
        else if (hover > 0) d.chevronDown(markX, top + 7, Colors.fade(theme.text(), hover));
        boolean unsaved = folded && section.entries().stream().anyMatch(entry -> entry instanceof AbstractOption<?, ?> option && option.isUnsaved());
        if (unsaved) d.text("*", markX + 9, top + 5, theme.accentText(), true);
    }

    private Rect track() {
        return new Rect(view.right() - 8, view.y() + 2, 6, view.height() - 4);
    }

    boolean startScrollbar(double mouseX, double mouseY) {
        if (!scrollDrag.start(track(), view.height(), contentHeight, scrollNow, mouseX, mouseY)) return false;
        dragScrollbar(mouseY);
        return true;
    }

    void dragScrollbar(double mouseY) {
        if (!scrollDrag.active()) return;
        targetScroll = scrollDrag.scrollAt(mouseY);
        scroll.set(targetScroll);
        lastScrollNanos = System.nanoTime();
    }

    void stopScrollbar() {
        scrollDrag.stop();
    }

    private Row renderRow(Draw d, Entry<?> entry, Rect rect, int x, int width, boolean over, int mouseX, int mouseY) {
        Theme theme = d.theme();
        Control control = controls.apply(entry);
        boolean enabled = entry.isEnabled();
        int top = rect.y();
        double hover = anim("hover", entry, 0).approach(over ? 1 : 0, over ? 40 : 25);
        if (hover > 0) d.fill(rect, Colors.fade(theme.rowHover(), hover));
        // the same white outline vanilla puts around focused widgets
        if (entry == selected) d.outline(rect, 0xB0FFFFFF);

        AbstractOption<?, ?> option = entry instanceof AbstractOption<?, ?> o ? o : null;

        int right = x + width;
        Control.Layout layout = control.layout();
        Rect controlRect;
        int controlLeft;
        switch (layout) {
            case INLINE -> {
                int slot = Math.clamp(width * 45 / 100, 90, 130);
                int w = Math.clamp(control.inlineWidth(slot), 10, slot);
                controlRect = new Rect(right - w, top + 3, w, CONTROL);
                controlLeft = controlRect.x();
            }
            case BLOCK -> {
                controlRect = new Rect(x, top + ROW - 2, width, control.height(width));
                controlLeft = right;
            }
            default -> {
                controlRect = new Rect(x, top + 2, width, control.height(width));
                controlLeft = right;
            }
        }
        boolean interactive = enabled && over;
        control.render(d, controlRect, interactive ? mouseX : Integer.MIN_VALUE / 2, interactive ? mouseY : Integer.MIN_VALUE / 2, enabled);
        if (layout == Control.Layout.WIDE) return new Row(entry, control, rect, controlRect, Rect.EMPTY, enabled);

        Rect reset = new Rect(controlLeft - 14, top + 3, 12, CONTROL);
        double resetShown = anim("reset", entry, 0).approach(option != null && enabled && !option.isDefault() ? 1 : 0, 30);
        if (resetShown > 0.01) {
            boolean overReset = over && reset.contains(mouseX, mouseY);
            int color = overReset ? theme.accentText() : over ? theme.text() : theme.faint();
            d.resetIcon(reset.x() + 2, reset.y() + (reset.height() - 8) / 2, Colors.fade(color, resetShown));
        }
        int nameRight = (resetShown > 0.01 ? reset.x() : controlLeft) - 6;
        int nameColor = enabled ? Colors.mix(theme.optionName(), theme.text(), hover) : theme.disabledText();
        int nameX = x;
        if (!enabled) {
            d.lockIcon(x, top + 7, theme.disabledText());
            nameX += 8;
        }
        // unsaved changes get a star after the name, like an unsaved file in an editor
        boolean unsaved = option != null && option.isUnsaved();
        int starWidth = unsaved ? d.font().width("*") + 2 : 0;
        d.text(entry.name(), nameX, top + 7, nameRight - nameX - starWidth, nameColor, true);
        if (unsaved) {
            int nameWidth = Math.min(d.font().width(entry.name()), nameRight - nameX - starWidth);
            d.text("*", nameX + nameWidth + 2, top + 7, theme.accentText(), true);
        }
        return new Row(entry, control, rect, controlRect, resetShown > 0.5 ? reset : Rect.EMPTY, enabled);
    }

    private void renderGlow(Draw d, int x, int width, int scrolled) {
        if (flashGroup == null) return;
        if (flashStart < 0) {
            if (Math.abs(scrollNow - targetScroll) > 1.5) return;
            flashStart = System.nanoTime();
        }
        double seconds = (System.nanoTime() - flashStart) / 1e9;
        if (seconds > GLOW_IN + GLOW_OUT) {
            flashGroup = null;
            return;
        }
        double alpha = seconds < GLOW_IN ? Colors.easeOut(seconds / GLOW_IN) : 1 - Colors.easeInOut((seconds - GLOW_IN) / GLOW_OUT);
        for (Block block : blocks) {
            if (block.group() != flashGroup) continue;
            int top = view.y() + block.top() - scrolled;
            int bottom = view.y() + block.bottom() - scrolled;
            d.fill(x - BLOCK_PAD, top, x + width + BLOCK_PAD, bottom, Colors.fade(0x24000000 | d.theme().accent() & 0xFFFFFF, alpha));
        }
    }

    @Nullable Row rowAt(double mouseX, double mouseY) {
        if (!view.contains(mouseX, mouseY)) return null;
        for (Row row : rows) {
            if (row.rect().contains(mouseX, mouseY)) return row;
        }
        return null;
    }

    @Nullable Entry<?> hovered() {
        return hovered;
    }

    @Nullable Entry<?> selected() {
        return selected;
    }

    void select(@Nullable Entry<?> entry) {
        selected = entry;
        if (entry != null) pendingEntry = entry;
    }

    /** The entries a keyboard can move through, in page order. */
    List<Entry<?>> navigable() {
        List<Entry<?>> result = new ArrayList<>();
        for (Item item : items) {
            Entry<?> entry = item.entry();
            if (entry != null && item.height() > 0 && entry.isVisible() && entry.isEnabled()
                    && !(entry instanceof TextEntry) && !(entry instanceof WidgetEntry)) {
                result.add(entry);
            }
        }
        return result;
    }

    void scrollBy(double wheel) {
        lastScrollNanos = System.nanoTime();
        targetScroll = Math.clamp(targetScroll - wheel * 24, 0, maxScroll());
    }

    void page(int direction) {
        scrollBy(-direction * Math.max(1, (view.height() - 30) / 24.0));
    }

    void scrollTo(Group group) {
        pendingGroup = group;
        flashGroup = group;
        flashStart = -1;
        lastScrollNanos = System.nanoTime();
    }

    void resetScroll() {
        scroll.set(0);
        targetScroll = 0;
        scrollNow = 0;
    }

    private double maxScroll() {
        return Math.max(0, contentHeight - view.height());
    }

    private Anim anim(String kind, Object key, double start) {
        return anims.computeIfAbsent(List.of(kind, key), k -> new Anim(start));
    }
}
