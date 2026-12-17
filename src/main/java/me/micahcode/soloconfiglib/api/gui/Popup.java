package me.micahcode.soloconfiglib.api.gui;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Only one popup is open at a time and it gets input first. Escape and outside clicks close it
 * unless it's modal.
 */
public abstract class Popup {
    protected ControlContext context;

    public final void attach(ControlContext context) {
        this.context = context;
    }

    public abstract Rect bounds();

    public abstract void render(Draw d, int mouseX, int mouseY);

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return true;
    }

    public void mouseDragged(MouseButtonEvent event) {
    }

    public void mouseReleased(MouseButtonEvent event) {
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return true;
    }

    /** Escape always closes the popup and never gets here. */
    public boolean keyPressed(KeyEvent event) {
        return false;
    }

    public boolean charTyped(CharacterEvent event) {
        return false;
    }

    /** Dims the screen and ignores outside clicks. */
    public boolean modal() {
        return false;
    }

    /** Turns on text input (IME) while open. */
    public boolean wantsTextInput() {
        return false;
    }

    public void onClosed() {
    }

    protected final void close() {
        context.closePopup(this);
    }
}
