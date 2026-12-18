package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.Icon;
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

import java.util.ArrayList;
import java.util.List;

@ApiStatus.Internal
public final class DropdownControl<T> extends Control {
    private final ChoiceOption<T> option;
    private final Anim hover = new Anim(0);

    public DropdownControl(ControlContext context, ChoiceOption<T> option) {
        super(context);
        this.option = option;
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        double h = hover.approach(enabled && area.contains(mouseX, mouseY) ? 1 : 0, 30);
        ChoiceVisuals.drawValue(d, area, option, h, enabled, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (Keys.isRightClick(event)) return adjust(-1);
        return Keys.isLeftClick(event) && activate();
    }

    @Override
    public boolean activate() {
        List<T> values = option.values();
        List<Component> names = new ArrayList<>();
        List<Icon> icons = new ArrayList<>();
        boolean anyIcon = false;
        for (T value : values) {
            names.add(option.format(value));
            Icon icon = option.icon(value);
            icons.add(icon);
            anyIcon |= icon != null;
        }
        Sounds.click();
        context.dropdown(area, names, anyIcon ? icons : null, values.indexOf(option.pending()),
                index -> option.setPending(values.get(index)));
        return true;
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
