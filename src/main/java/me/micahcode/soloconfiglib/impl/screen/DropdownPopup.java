package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Popup;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.function.IntConsumer;

@ApiStatus.Internal
public final class DropdownPopup extends Popup {
    private static final int ROW = 14;
    private static final int MAX_ROWS = 10;

    private final List<Component> choices;
    private final List<Icon> icons;
    private final IntConsumer onPick;
    private final Rect bounds;
    private final int selected;
    private int highlighted;
    private int scroll;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY;

    public DropdownPopup(Rect anchor, List<Component> choices, List<Icon> icons, int selected, IntConsumer onPick,
                         int screenWidth, int screenHeight, int textWidth) {
        this.choices = choices;
        this.icons = icons;
        this.onPick = onPick;
        this.selected = selected;
        this.highlighted = Math.max(0, selected);
        int rows = Math.min(MAX_ROWS, choices.size());
        int width = Math.min(Math.max(anchor.width(), textWidth + (icons != null ? 30 : 16)), screenWidth - 4);
        int height = rows * ROW + 4;
        int x = Math.clamp(anchor.right() - width, 2, Math.max(2, screenWidth - width - 2));
        int y = anchor.bottom() + 1;
        if (y + height > screenHeight - 2) y = Math.max(2, anchor.y() - height - 1);
        this.bounds = new Rect(x, y, width, height);
        scrollTo(highlighted);
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public void render(Draw d, int mouseX, int mouseY) {
        Theme theme = d.theme();
        d.popupPanel(bounds);
        int rows = Math.min(MAX_ROWS, choices.size());
        // only when it moved, so a resting mouse doesn't fight the arrow keys
        boolean moved = mouseX != lastMouseX || mouseY != lastMouseY;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (moved && bounds.contains(mouseX, mouseY)) {
            int index = scroll + (mouseY - bounds.y() - 2) / ROW;
            if (index >= scroll && index < Math.min(choices.size(), scroll + rows)) highlighted = index;
        }
        d.clip(bounds.inset(1));
        for (int i = 0; i < rows; i++) {
            int index = scroll + i;
            if (index >= choices.size()) break;
            Rect row = new Rect(bounds.x() + 2, bounds.y() + 2 + i * ROW, bounds.width() - 4, ROW);
            if (index == highlighted) d.fill(row, theme.rowHover());
            int textX = row.x() + 6;
            Icon icon = icons != null && index < icons.size() ? icons.get(index) : null;
            if (icon != null) {
                d.icon(icon, row.x() + 4, row.y() + 1, 0.75f);
                textX += 14;
            }
            int color = index == selected ? theme.accentText() : theme.text();
            d.text(choices.get(index), textX, row.y() + 3, row.right() - textX - 10, color, true);
        }
        d.endClip();
        d.scrollbar(new Rect(bounds.right() - 7, bounds.y() + 2, 6, bounds.height() - 4), rows * ROW, choices.size() * ROW, scroll * ROW, 0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!bounds.contains(event.x(), event.y())) return false;
        int index = scroll + (int) (event.y() - bounds.y() - 2) / ROW;
        if (index >= 0 && index < choices.size()) pick(index);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, choices.size() - MAX_ROWS));
        lastMouseX = Integer.MIN_VALUE;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        switch (event.key()) {
            case Keys.UP -> moveHighlight(-1);
            case Keys.DOWN, Keys.TAB -> moveHighlight(1);
            case Keys.ENTER, Keys.NUMPAD_ENTER, Keys.SPACE -> pick(highlighted);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void moveHighlight(int direction) {
        highlighted = Math.floorMod(highlighted + direction, choices.size());
        scrollTo(highlighted);
    }

    private void scrollTo(int index) {
        if (index < scroll) scroll = index;
        if (index >= scroll + MAX_ROWS) scroll = index - MAX_ROWS + 1;
    }

    private void pick(int index) {
        Sounds.click();
        close();
        if (index != selected) onPick.accept(index);
    }
}
