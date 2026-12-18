package me.micahcode.soloconfiglib.impl.control;

import com.mojang.blaze3d.platform.InputConstants;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.option.KeybindOption;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.ChatFormatting;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/** Click, then press a key or mouse button. Escape unbinds, like in Controls. */
@ApiStatus.Internal
public final class KeybindControl extends Control {
    private final KeybindOption option;
    private final Anim hover = new Anim(0);

    public KeybindControl(ControlContext context, KeybindOption option) {
        super(context);
        this.option = option;
    }

    @Override
    protected void draw(Draw d, int mouseX, int mouseY, boolean enabled) {
        Theme theme = d.theme();
        boolean listening = context.isFocused(this);
        boolean over = enabled && area.contains(mouseX, mouseY);
        double h = hover.approach(over || listening ? 1 : 0, 30);
        d.frame(area, h, enabled);
        InputConstants.Key key = option.pending();
        List<Component> conflicts = option.conflicts(key);
        Component label = option.format(key);
        int color = !enabled ? theme.disabledText() : !conflicts.isEmpty() ? theme.error() : theme.text();
        if (listening) {
            label = Component.literal("> ").append(label.copy().withStyle(ChatFormatting.UNDERLINE)).append(" <");
            color = theme.accentText();
        }
        d.centeredText(label, area, color, enabled);
        if (over && !conflicts.isEmpty() && !listening) {
            d.graphics().setTooltipForNextFrame(d.font(),
                    Component.translatable("soloconfiglib.keybind.conflict", ComponentUtils.formatList(conflicts, Component.literal(", "))),
                    mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (context.isFocused(this)) {
            bind(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            return false;
        }
        return Keys.isLeftClick(event) && activate();
    }

    @Override
    public boolean activate() {
        Sounds.click();
        context.focus(this);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!context.isFocused(this)) return false;
        bind(event.key() == Keys.ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(event));
        return true;
    }

    @Override
    public Component narration() {
        return option.format(option.pending());
    }

    private void bind(InputConstants.Key key) {
        option.setPending(key);
        Sounds.click();
        context.focus(null);
    }
}
