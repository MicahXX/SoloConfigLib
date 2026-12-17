package me.micahcode.soloconfiglib.api.gui;

/** Custom drawn row, preview or sidebar card. Read options with pending(). */
public interface Widget {
    int height(int width);

    void render(Draw d, Rect area, int mouseX, int mouseY);
}
