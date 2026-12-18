package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.ButtonEntry;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class ButtonControl extends Control {
    private final ButtonEntry entry;
    private final Anim hover = new Anim(0);

    public ButtonControl(ControlContext context, ButtonEntry entry) {
        super(context);
        this.entry = entry;
    }

    @Override
    public Layout layout() {
        return entry.label() == null ? Layout.WIDE : Layout.INLINE;
    }

    @Override
    public int height(int width) {
        return 20;
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        double h = hover.approach(enabled && area.contains(mouseX, mouseY) ? 1 : 0, 30);
        Component label = entry.label() != null ? entry.label() : entry.name();
        d.button(layout() == Layout.WIDE ? area.inset(2) : area, label, h, enabled);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return Keys.isLeftClick(event) && activate();
    }

    @Override
    public boolean activate() {
        Sounds.click();
        entry.press(context);
        return true;
    }

    @Override
    public Component narration() {
        return entry.label() != null ? entry.label() : entry.name();
    }
}
