package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.option.TextEntry;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class TextEntryControl extends Control {
    private final TextEntry entry;

    public TextEntryControl(ControlContext context, TextEntry entry) {
        super(context);
        this.entry = entry;
    }

    @Override
    public Layout layout() {
        return Layout.WIDE;
    }

    @Override
    public int height(int width) {
        return context.font().split(entry.text(), width).size() * (context.font().lineHeight + 1) + 6;
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        d.wrappedText(entry.text(), area.x(), area.y() + 3, area.width(), d.theme().description(), false);
    }

    @Override
    public Component narration() {
        return entry.text();
    }
}
