package me.micahcode.soloconfiglib.api.option;

import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Widget;

import java.util.Objects;

public final class WidgetEntry extends Entry<WidgetEntry> {
    private final Widget widget;

    public WidgetEntry(String id, Widget widget) {
        super(id);
        this.widget = Objects.requireNonNull(widget);
    }

    public Widget widget() {
        return widget;
    }

    @Override
    public Control createControl(ControlContext context) {
        return new Control(context) {
            @Override
            public Layout layout() {
                return Layout.WIDE;
            }

            @Override
            public int height(int width) {
                return widget.height(width);
            }

            @Override
            protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
                widget.render(d, area, mouseX, mouseY);
            }
        };
    }
}
