package me.micahcode.soloconfiglib.impl.control;

import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.ColorOption;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class ColorControl extends Control {
    private final ColorOption option;
    private final Anim hover = new Anim(0);

    public ColorControl(ControlContext context, ColorOption option) {
        super(context);
        this.option = option;
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        Theme theme = d.theme();
        double h = hover.approach(enabled && area.contains(mouseX, mouseY) ? 1 : 0, 30);
        d.frame(area, h, enabled);
        Rect swatch = new Rect(area.x() + 3, area.y() + 3, area.height() + 4, area.height() - 6);
        d.swatch(swatch, option.argb(option.pending()));
        int textX = swatch.right() + 5;
        d.text(option.format(option.pending()), textX, area.y() + (area.height() - 8) / 2, area.right() - 4 - textX,
                enabled ? theme.text() : theme.disabledText(), enabled);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return Keys.isLeftClick(event) && activate();
    }

    @Override
    public boolean activate() {
        Sounds.click();
        context.pickColor(area, option.name(), option.argb(option.pending()), option.hasAlpha(), option.presets(),
                option::setPending);
        return true;
    }

    @Override
    public Component narration() {
        return option.format(option.pending());
    }
}
