package me.micahcode.soloconfiglib.impl.control;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.impl.Keys;
import me.micahcode.soloconfiglib.impl.screen.TextInput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** A text box that writes every valid edit to the option right away and turns red while the text is invalid. */
abstract class FieldControl extends Control {
    protected final TextInput input = new TextInput();
    private final Anim hover = new Anim(0);
    private Component problem;

    FieldControl(ControlContext context) {
        super(context);
        input.onChange(text -> problem = apply(text));
    }

    /** The text to show for the current value. */
    protected abstract String currentText();

    /** Stores the text if it's valid. Returns what's wrong with it otherwise. */
    protected abstract @Nullable Component apply(String text);

    protected Component placeholder() {
        return Component.empty();
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        Theme theme = d.theme();
        boolean focused = context.isFocused(this);
        if (!focused && problem == null && !input.text().equals(currentText())) input.setText(currentText());
        boolean over = enabled && area.contains(mouseX, mouseY);
        d.textField(area, focused, hover.approach(over && !focused ? 1 : 0, 30), problem != null);
        input.render(d, area.x() + 4, area.y() + (area.height() - 8) / 2, area.width() - 8, focused, placeholder(),
                enabled ? theme.text() : theme.disabledText(), theme.faint());
        if (over) {
            d.graphics().requestCursor(CursorTypes.IBEAM);
            if (problem != null) d.graphics().setTooltipForNextFrame(d.font(), problem, mouseX, mouseY);
        }
    }

    public @Nullable Component problem() {
        return problem;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!Keys.isLeftClick(event)) return false;
        boolean wasFocused = context.isFocused(this);
        context.focus(this);
        input.click(context.font(), event.x(), area.x() + 4, wasFocused && event.hasShiftDown());
        if (doubleClick || !wasFocused) input.selectAll();
        return !doubleClick;
    }

    @Override
    public void mouseDragged(MouseButtonEvent event) {
        input.drag(context.font(), event.x(), area.x() + 4);
    }

    @Override
    public boolean activate() {
        context.focus(this);
        input.selectAll();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Keys.isEnter(event)) {
            context.focus(null);
            return true;
        }
        return input.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return input.charTyped(event);
    }

    @Override
    public void focusChanged(boolean focused) {
        if (!focused) {
            // invalid text never got stored, so going back to the stored value loses nothing
            problem = null;
            input.setText(currentText());
        }
    }

    @Override
    public Component narration() {
        return Component.literal(input.text());
    }
}
