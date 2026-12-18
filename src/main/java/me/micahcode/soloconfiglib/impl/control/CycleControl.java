package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.ChoiceOption;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class CycleControl<T> extends Control {
    private final ChoiceOption<T> option;
    private final Anim hover = new Anim(0);

    public CycleControl(ControlContext context, ChoiceOption<T> option) {
        super(context);
        this.option = option;
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        double h = hover.approach(enabled && area.contains(mouseX, mouseY) ? 1 : 0, 30);
        ChoiceVisuals.drawValue(d, area, option, h, enabled, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (Keys.isRightClick(event)) return adjust(-1);
        return Keys.isLeftClick(event) && adjust(1);
    }

    @Override
    public boolean activate() {
        return adjust(1);
    }

    @Override
    public boolean adjust(int direction) {
        option.step(direction);
        Sounds.click();
        return true;
    }

    @Override
    public Component narration() {
        return option.format(option.pending());
    }
}
