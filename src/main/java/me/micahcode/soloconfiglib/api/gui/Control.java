package me.micahcode.soloconfiglib.api.gui;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The interactive part of a row. The screen draws the name, hover and reset arrow itself. A new
 * control is made every time a screen opens, so it can keep its own state. Input coordinates are
 * absolute GUI pixels.
 */
public abstract class Control {
    public enum Layout {
        /** Fixed slot right of the name. */
        INLINE,
        /** Below the name, full width. */
        BLOCK,
        /** Whole row, no name. */
        WIDE
    }

    protected final ControlContext context;
    protected Rect area = Rect.EMPTY;

    protected Control(ControlContext context) {
        this.context = context;
    }

    public Layout layout() {
        return Layout.INLINE;
    }

    /** Width of the inline slot to use, right aligned. */
    public int inlineWidth(int slotWidth) {
        return slotWidth;
    }

    public int height(int width) {
        return 0;
    }

    public final void render(Draw d, Rect area, int mouseX, int mouseY, boolean enabled) {
        this.area = area;
        draw(d, mouseX, mouseY, enabled);
    }

    /** When disabled, draw it grayed out and ignore input. */
    protected abstract void draw(Draw d, int mouseX, int mouseY, boolean enabled);

    public Rect area() {
        return area;
    }

    /** Return true to also get the drag and release events of this click. */
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return false;
    }

    public void mouseDragged(MouseButtonEvent event) {
    }

    public void mouseReleased(MouseButtonEvent event) {
    }

    public boolean keyPressed(KeyEvent event) {
        return false;
    }

    public boolean charTyped(CharacterEvent event) {
        return false;
    }

    public void focusChanged(boolean focused) {
    }

    /** Enter or space while selected with the keyboard. */
    public boolean activate() {
        return false;
    }

    /** Left (-1) or right (+1) while selected with the keyboard. */
    public boolean adjust(int direction) {
        return false;
    }

    /** For the narrator. */
    public Component narration() {
        return Component.empty();
    }
}
