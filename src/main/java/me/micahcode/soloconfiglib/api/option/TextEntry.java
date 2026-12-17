package me.micahcode.soloconfiglib.api.option;

import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.TextEntryControl;
import net.minecraft.network.chat.Component;

public final class TextEntry extends Entry<TextEntry> {
    private Component text;

    public TextEntry(String id) {
        super(id);
    }

    public TextEntry text(Component text) {
        this.text = text;
        return this;
    }

    public TextEntry text(String text) {
        return text(Component.literal(text));
    }

    public Component text() {
        return text != null ? text : name();
    }

    @Override
    public Control createControl(ControlContext context) {
        return new TextEntryControl(context, this);
    }
}
