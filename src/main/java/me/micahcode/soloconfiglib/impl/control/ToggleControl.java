package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.BooleanOption;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class ToggleControl extends Control {
    private final BooleanOption option;
    private final Anim hover = new Anim(0);

    public ToggleControl(ControlContext context, BooleanOption option) {
        super(context);
        this.option = option;
    }

    @Override
    public int inlineWidth(int slotWidth) {
        int label = Math.max(context.font().width(option.onLabel()), context.font().width(option.offLabel()));
        return Math.min(slotWidth, Math.max(40, label + 14));
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        double h = hover.approach(enabled && area.contains(mouseX, mouseY) ? 1 : 0, 30);
        d.onOffButton(area, option.pending(), option.onLabel(), option.offLabel(), h, enabled);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return Keys.isLeftClick(event) && activate();
    }

    @Override
    public boolean activate() {
        option.toggle();
        Sounds.toggle(option.pending());
        return true;
    }

    @Override
    public boolean adjust(int direction) {
        boolean wanted = direction > 0;
        if (option.pending() == wanted) return false;
        return activate();
    }

    @Override
    public Component narration() {
        return option.format(option.pending());
    }
}
