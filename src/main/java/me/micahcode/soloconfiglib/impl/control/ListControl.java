package me.micahcode.soloconfiglib.impl.control;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Colors;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.ListOption;
import me.micahcode.soloconfiglib.impl.Keys;
import me.micahcode.soloconfiglib.impl.screen.TextInput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

/** One line per element with up, down and remove, plus an empty line at the end to add one. */
@ApiStatus.Internal
public final class ListControl<T> extends Control {
    private static final int LINE = 16;
    private static final int GAP = 2;
    private static final int BUTTON = 12;

    private final ListOption<T> option;
    private final TextInput input = new TextInput();
    // -1 is the add line
    private int editing = -1;
    private boolean invalid;

    public ListControl(ControlContext context, ListOption<T> option) {
        super(context);
        this.option = option;
        input.onChange(text -> invalid = !text.isBlank() && option.parse(text) == null);
    }

    @Override
    public Layout layout() {
        return Layout.BLOCK;
    }

    @Override
    public int height(int width) {
        return lines() * (LINE + GAP) + 2;
    }

    private int lines() {
        int size = option.pending().size();
        return size < option.maxSize() ? size + 1 : size;
    }

    private boolean canAdd() {
        return option.pending().size() < option.maxSize();
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        Theme theme = d.theme();
        List<T> values = option.pending();
        boolean focused = context.isFocused(this);
        if (!focused) editing = -1;
        if (editing >= values.size()) editing = -1;
        for (int i = 0; i < lines(); i++) {
            Rect line = line(i);
            boolean addLine = i == values.size();
            boolean editingThis = focused && (addLine ? editing == -1 : editing == i);
            Rect field = new Rect(line.x(), line.y(), line.width() - (addLine ? BUTTON + 2 : 3 * (BUTTON + 1) + 1), LINE);
            boolean overField = enabled && field.contains(mouseX, mouseY);
            d.textField(field, editingThis, overField ? 1 : 0, editingThis && invalid);
            int textY = field.y() + (LINE - 8) / 2;
            if (editingThis) {
                Component hint = addLine ? placeholder() : Component.empty();
                input.render(d, field.x() + 4, textY, field.width() - 8, true, hint, theme.text(), theme.faint());
            } else if (addLine) {
                d.text(placeholder(), field.x() + 4, textY, field.width() - 8, theme.faint(), false);
            } else {
                d.text(Component.literal(option.print(values.get(i))), field.x() + 4, textY, field.width() - 8,
                        enabled ? theme.text() : theme.disabledText(), false);
            }
            if (overField) d.graphics().requestCursor(CursorTypes.IBEAM);

            if (addLine) {
                Rect add = new Rect(line.right() - BUTTON, line.y() + 2, BUTTON, BUTTON);
                iconButton(d, add, enabled, mouseX, mouseY);
                d.plusIcon(add.x() + 4, add.y() + 4, enabled ? theme.text() : theme.disabledText());
            } else {
                Rect up = button(line, 2);
                Rect down = button(line, 1);
                Rect remove = button(line, 0);
                iconButton(d, up, enabled && i > 0, mouseX, mouseY);
                d.chevronUp(up.x() + 4, up.y() + 5, enabled && i > 0 ? theme.text() : theme.disabledText());
                iconButton(d, down, enabled && i < values.size() - 1, mouseX, mouseY);
                d.chevronDown(down.x() + 4, down.y() + 5, enabled && i < values.size() - 1 ? theme.text() : theme.disabledText());
                iconButton(d, remove, enabled, mouseX, mouseY);
                d.crossIcon(remove.x() + 4, remove.y() + 4, enabled ? Colors.mix(theme.text(), theme.error(), 0.4) : theme.disabledText());
            }
        }
    }

    private Component placeholder() {
        return option.placeholder().getString().isEmpty() ? Component.translatable("soloconfiglib.list.add") : option.placeholder();
    }

    private static void iconButton(Draw d, Rect r, boolean enabled, int mouseX, int mouseY) {
        d.frame(r, enabled && r.contains(mouseX, mouseY) ? 1 : 0, enabled);
    }

    private Rect line(int index) {
        return new Rect(area.x(), area.y() + 1 + index * (LINE + GAP), area.width(), LINE);
    }

    // slot 0 is the rightmost button
    private Rect button(Rect line, int slot) {
        return new Rect(line.right() - (slot + 1) * (BUTTON + 1) + 1, line.y() + 2, BUTTON, BUTTON);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!Keys.isLeftClick(event)) return false;
        double x = event.x();
        double y = event.y();
        // finish the open edit first, the buttons below change which line is which
        Rect addLine = line(option.pending().size());
        boolean onAddLine = y >= addLine.y();
        if (context.isFocused(this) && x >= button(addLine, onAddLine ? 0 : 2).x()) {
            if (onAddLine && editing == -1) {
                commitAdd();
                return false;
            }
            context.focus(null);
        }
        List<T> values = option.pending();
        for (int i = 0; i < lines(); i++) {
            Rect line = line(i);
            if (!line.contains(x, y)) continue;
            if (i == values.size()) {
                if (!(context.isFocused(this) && editing == -1)) startEditing(-1, "");
                input.click(context.font(), x, line.x() + 4, false);
                return true;
            }
            if (button(line, 0).contains(x, y)) {
                List<T> copy = new ArrayList<>(values);
                copy.remove(i);
                option.setPending(copy);
                Sounds.bundle(false);
            } else if (button(line, 1).contains(x, y)) {
                move(i, 1);
            } else if (button(line, 2).contains(x, y)) {
                move(i, -1);
            } else if (x < button(line, 2).x()) {
                if (!(context.isFocused(this) && editing == i)) startEditing(i, option.print(values.get(i)));
                input.click(context.font(), x, line.x() + 4, false);
                if (doubleClick) input.selectAll();
                return !doubleClick;
            }
            return false;
        }
        return false;
    }

    @Override
    public void mouseDragged(MouseButtonEvent event) {
        if (context.isFocused(this)) input.drag(context.font(), event.x(), area.x() + 4);
    }

    private void move(int index, int direction) {
        List<T> copy = new ArrayList<>(option.pending());
        int target = index + direction;
        if (target < 0 || target >= copy.size()) return;
        copy.add(target, copy.remove(index));
        option.setPending(copy);
        Sounds.click();
    }

    private void startEditing(int index, String text) {
        if (context.isFocused(this) && editing != index) {
            if (editing >= 0) commitEdit();
            else add();
        }
        context.focus(this);
        editing = index;
        invalid = false;
        input.setText(text);
    }

    @Override
    public boolean activate() {
        if (!canAdd()) return false;
        startEditing(-1, "");
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!context.isFocused(this)) return false;
        if (Keys.isEnter(event)) {
            if (editing == -1) commitAdd();
            else {
                commitEdit();
                context.focus(null);
            }
            return true;
        }
        // Escape drops the edit, clicking away keeps it
        if (event.key() == Keys.ESCAPE) input.setText("");
        return input.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return context.isFocused(this) && input.charTyped(event);
    }

    @Override
    public void focusChanged(boolean focused) {
        if (!focused) {
            if (editing >= 0) commitEdit();
            else add();
            editing = -1;
            input.setText("");
            invalid = false;
        }
    }

    private void commitAdd() {
        if (input.text().isBlank() || !canAdd()) return;
        if (!add()) {
            invalid = true;
            Sounds.denied();
            return;
        }
        Sounds.bundle(true);
        // stay in the add line so several can be typed in a row
        startEditing(-1, "");
    }

    private boolean add() {
        if (input.text().isBlank() || !canAdd()) return false;
        T parsed = option.parse(input.text().strip());
        if (parsed == null) return false;
        List<T> copy = new ArrayList<>(option.pending());
        copy.add(parsed);
        option.setPending(copy);
        return true;
    }

    private void commitEdit() {
        List<T> values = option.pending();
        if (editing < 0 || editing >= values.size()) return;
        T parsed = option.parse(input.text().strip());
        if (parsed == null || input.text().isBlank()) return;
        List<T> copy = new ArrayList<>(values);
        copy.set(editing, parsed);
        option.setPending(copy);
    }

    @Override
    public Component narration() {
        return option.format(option.pending());
    }
}
