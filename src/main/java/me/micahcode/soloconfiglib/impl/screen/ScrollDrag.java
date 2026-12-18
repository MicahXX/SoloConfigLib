package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.gui.Rect;

/** Dragging the thumb drawn by Draw.scrollbar. */
final class ScrollDrag {
    private Rect track = Rect.EMPTY;
    private int thumbHeight;
    private double maxScroll;
    private double grab;
    private boolean active;

    /** A click beside the thumb jumps there first. */
    boolean start(Rect track, int viewHeight, int contentHeight, double scroll, double mouseX, double mouseY) {
        if (contentHeight <= viewHeight || !track.contains(mouseX, mouseY)) return false;
        this.track = track;
        maxScroll = contentHeight - viewHeight;
        thumbHeight = Math.max(16, track.height() * viewHeight / contentHeight);
        double thumbY = track.y() + scroll / maxScroll * (track.height() - thumbHeight);
        boolean onThumb = mouseY >= thumbY && mouseY < thumbY + thumbHeight;
        grab = onThumb ? mouseY - thumbY : thumbHeight / 2.0;
        active = true;
        return true;
    }

    double scrollAt(double mouseY) {
        double room = Math.max(1, track.height() - thumbHeight);
        return Math.clamp((mouseY - grab - track.y()) / room, 0, 1) * maxScroll;
    }

    boolean active() {
        return active;
    }

    void stop() {
        active = false;
    }
}
