package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.Category;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Colors;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Folder tabs standing on the settings panel. The open tab is cut from the same surface as the
 * panel, the others sit a little lower and darker. They scroll sideways when they don't fit.
 */
final class TabBar {
    static final int HEIGHT = 18;
    private static final int PAD = 10;
    private static final int GAP = 2;
    private static final int MIN_WIDTH = 46;
    private static final int INDENT = 0;
    private static final int ARROW_ROOM = 12;
    private static final int LOWERED = 3;

    private record Tab(Rect rect, Category category, Component name) {
    }

    private final List<Tab> tabs = new ArrayList<>();
    private final Map<Category, Anim> hover = new HashMap<>();
    private final Anim scroll = new Anim(0);
    private Rect row = Rect.EMPTY;
    private Rect strip = Rect.EMPTY;
    private double scrollTarget;
    private int maxScroll;
    private @Nullable Category reveal;
    private @Nullable Tab openTab;

    /** Places the tabs. Call before drawing the panel, so it can leave its edge open under the open tab. */
    void layout(Draw d, Rect row, List<Category> categories, List<Component> names, @Nullable Category open) {
        this.row = row;
        tabs.clear();
        openTab = null;

        int[] widths = new int[categories.size()];
        int total = 0;
        for (int i = 0; i < widths.length; i++) {
            widths[i] = Math.max(MIN_WIDTH, d.font().width(names.get(i)) + 2 * PAD);
            total += widths[i] + (i > 0 ? GAP : 0);
        }
        int room = row.width() - 2 * INDENT;
        maxScroll = Math.max(0, total - room);
        strip = maxScroll > 0
                ? new Rect(row.x() + INDENT + ARROW_ROOM, row.y(), room - 2 * ARROW_ROOM, row.height())
                : new Rect(row.x() + INDENT, row.y(), room, row.height());
        if (maxScroll > 0) maxScroll = total - strip.width();
        revealPending(categories, widths);
        scrollTarget = Math.clamp(scrollTarget, 0, maxScroll);
        int x = strip.x() - (int) Math.round(scroll.approach(scrollTarget, 20));

        for (int i = 0; i < widths.length; i++) {
            Tab tab = new Tab(new Rect(x, row.y(), widths[i], row.height()), categories.get(i), names.get(i));
            x += widths[i] + GAP;
            tabs.add(tab);
            if (tab.category() == open) openTab = tab;
        }
    }

    /** Where the panel's top edge has to stay open, empty when no tab is open or it's scrolled away. */
    int openFrom() {
        if (openTab == null) return 0;
        return Math.max(openTab.rect().x() + 1, strip.x());
    }

    int openTo() {
        if (openTab == null) return 0;
        return Math.min(openTab.rect().right() - 1, strip.right());
    }

    /** While searching, tabs without results are grayed out. */
    void render(Draw d, @Nullable Set<Category> matching, int mouseX, int mouseY) {
        Theme theme = d.theme();
        // one pixel lower than the row, so the open tab's sides run down into the panel's edge
        d.clip(new Rect(strip.x(), strip.y(), strip.width(), strip.height() + 1));
        for (Tab tab : tabs) {
            Rect r = tab.rect();
            if (r.right() < strip.x() || r.x() > strip.right()) continue;
            boolean selected = tab == openTab;
            boolean grayed = matching != null && !matching.contains(tab.category());
            boolean over = !selected && !grayed && r.contains(mouseX, mouseY) && strip.contains(mouseX, mouseY);
            double h = hover.computeIfAbsent(tab.category(), c -> new Anim(0)).approach(over ? 1 : 0, over ? 45 : 25);

            Rect body;
            if (selected) {
                body = r;
                raised(d, r);
            } else {
                // the others are only a soft shade that brightens and rises a pixel when pointed at
                body = new Rect(r.x() + 1, r.y() + LOWERED - (int) Math.round(h), r.width() - 2, r.height() - LOWERED + (int) Math.round(h));
                d.fill(body, 0x50000000);
                if (h > 0) {
                    d.fill(body, Colors.fade(theme.rowHover(), h));
                    d.fill(body.x(), body.y(), body.right(), body.y() + 1, Colors.fade(0x30FFFFFF, h));
                }
            }

            int color = grayed ? theme.disabledText() : selected ? theme.text() : Colors.mix(theme.description(), theme.text(), h);
            boolean unsaved = hasUnsaved(tab.category());
            int starWidth = unsaved ? d.font().width("*") + 1 : 0;
            int textWidth = Math.min(d.font().width(tab.name()), r.width() - 8 - starWidth);
            int textX = r.x() + (r.width() - textWidth - starWidth) / 2;
            int textY = body.y() + (body.height() - 8) / 2 + (selected ? 1 : 0);
            d.text(tab.name(), textX, textY, textWidth, color, !grayed);
            if (unsaved) d.text("*", textX + textWidth + 1, textY, theme.accentText(), true);
        }
        d.endClip();

        if (maxScroll > 0) {
            int arrowY = row.y() + 8;
            d.chevronLeft(row.x() + INDENT + 3, arrowY, scrollTarget > 0 ? theme.text() : theme.disabledText());
            d.chevronRight(row.right() - INDENT - ARROW_ROOM + 4, arrowY, scrollTarget < maxScroll ? theme.text() : theme.disabledText());
        }
    }

    /**
     * The open tab: cut from the panel's surface with a lit top and left edge, a shaded right edge
     * and the corner pixels left out, the way vanilla rounds its widgets.
     */
    private static void raised(Draw d, Rect r) {
        Theme theme = d.theme();
        d.panelBackground(new Rect(r.x() + 1, r.y(), r.width() - 2, 1), theme.mainPanel());
        d.panelBackground(new Rect(r.x(), r.y() + 1, r.width(), r.height() - 1), theme.mainPanel());
        d.gradient(new Rect(r.x() + 1, r.y() + 1, r.width() - 2, r.height() / 2), 0x12FFFFFF, 0);
        int light = (theme.panelLight() & 0xFFFFFF) | 0x48000000;
        d.fill(r.x() + 1, r.y(), r.right() - 1, r.y() + 1, light);
        d.fill(r.x(), r.y() + 1, r.x() + 1, r.bottom() + 1, light);
        // the theme's full dark edge reads as a black line next to the faint lit side, so it is toned down
        int dark = (theme.panelDark() & 0xFFFFFF) | 0x40000000;
        d.fill(r.right() - 1, r.y() + 1, r.right(), r.bottom(), dark);
    }

    private void revealPending(List<Category> categories, int[] widths) {
        if (reveal == null) return;
        int offset = 0;
        for (int i = 0; i < widths.length; i++) {
            if (categories.get(i) == reveal) {
                if (offset < scrollTarget) scrollTarget = offset;
                else if (offset + widths[i] > scrollTarget + strip.width()) scrollTarget = offset + widths[i] - strip.width();
                break;
            }
            offset += widths[i] + GAP;
        }
        reveal = null;
    }

    /** Scrolls sideways when the tabs don't fit. */
    boolean scroll(double mouseX, double mouseY, double amount) {
        if (maxScroll <= 0 || !row.contains(mouseX, mouseY)) return false;
        scrollTarget = Math.clamp(scrollTarget - amount * 24, 0, maxScroll);
        return true;
    }

    /** Scrolls the tab into view on the next frame. */
    void reveal(Category category) {
        reveal = category;
    }

    @Nullable Category tabAt(double mouseX, double mouseY) {
        if (!strip.contains(mouseX, mouseY)) return null;
        for (Tab tab : tabs) {
            if (tab.rect().contains(mouseX, mouseY)) return tab.category();
        }
        return null;
    }

    /** The arrows at either end scroll by about one tab. */
    boolean arrowAt(double mouseX, double mouseY) {
        if (maxScroll <= 0 || !row.contains(mouseX, mouseY)) return false;
        if (mouseX < strip.x()) {
            scrollTarget = Math.clamp(scrollTarget - 60, 0, maxScroll);
            return true;
        }
        if (mouseX >= strip.right()) {
            scrollTarget = Math.clamp(scrollTarget + 60, 0, maxScroll);
            return true;
        }
        return false;
    }

    private static boolean hasUnsaved(Category category) {
        return category.entries().anyMatch(entry -> entry instanceof AbstractOption<?, ?> option && option.isUnsaved());
    }
}
