package me.micahcode.soloconfiglib.impl.control;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.NumberOption;
import me.micahcode.soloconfiglib.impl.Keys;
import me.micahcode.soloconfiglib.impl.screen.TextInput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

/** Drag to change, double click or Enter to type a value. */
@ApiStatus.Internal
public final class SliderControl<N extends Number & Comparable<N>> extends Control {
    private final NumberOption<N> option;
    private final Anim hover = new Anim(0);
    private final TextInput input = new TextInput();
    private boolean dragging;
    private boolean typing;
    private boolean invalid;

    public SliderControl(ControlContext context, NumberOption<N> option) {
        super(context);
        this.option = option;
        input.maxLength(32).onChange(text -> {
            var parsed = option.parse(text);
            invalid = parsed.isEmpty();
            parsed.ifPresent(option::setPending);
        });
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        Theme theme = d.theme();
        if (typing && !context.isFocused(this)) typing = false;
        boolean over = enabled && area.contains(mouseX, mouseY);
        if (typing) {
            d.textField(area, true, 0, invalid);
            input.render(d, area.x() + 4, area.y() + (area.height() - 8) / 2, area.width() - 8, true, Component.empty(), theme.text(), theme.faint());
            return;
        }
        double h = hover.approach(over || dragging ? 1 : 0, 30);
        d.slider(area, option.fraction(), option.format(option.pending()), h, enabled);
        if (over || dragging) d.graphics().requestCursor(CursorTypes.RESIZE_EW);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!Keys.isLeftClick(event)) return false;
        if (typing) {
            input.click(context.font(), event.x(), area.x() + 4, event.hasShiftDown());
            if (doubleClick) input.selectAll();
            return !doubleClick;
        }
        if (doubleClick) {
            startTyping();
            return false;
        }
        dragging = true;
        mouseDragged(event);
        return true;
    }

    @Override
    public void mouseDragged(MouseButtonEvent event) {
        if (typing) input.drag(context.font(), event.x(), area.x() + 4);
        if (!dragging) return;
        N before = option.pending();
        option.setFraction((event.x() - area.x() - 4) / Math.max(1, area.width() - 8));
        if (!option.pending().equals(before)) Sounds.tick(option.fraction());
    }

    @Override
    public void mouseReleased(MouseButtonEvent event) {
        dragging = false;
    }

    @Override
    public boolean activate() {
        startTyping();
        return true;
    }

    @Override
    public boolean adjust(int direction) {
        N before = option.pending();
        option.nudge(direction);
        if (!option.pending().equals(before)) Sounds.tick(option.fraction());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!typing) return false;
        if (Keys.isEnter(event)) {
            context.focus(null);
            return true;
        }
        return input.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return typing && input.charTyped(event);
    }

    @Override
    public void focusChanged(boolean focused) {
        if (!focused) {
            typing = false;
            invalid = false;
        }
    }

    @Override
    public Component narration() {
        return option.format(option.pending());
    }

    private void startTyping() {
        typing = true;
        invalid = false;
        input.setText(option.editText(option.pending()));
        input.selectAll();
        context.focus(this);
    }
}
