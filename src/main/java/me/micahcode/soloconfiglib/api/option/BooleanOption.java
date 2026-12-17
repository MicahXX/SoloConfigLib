package me.micahcode.soloconfiglib.api.option;

import com.mojang.serialization.Codec;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.ToggleControl;
import net.minecraft.network.chat.Component;

public final class BooleanOption extends AbstractOption<Boolean, BooleanOption> {
    private Component onLabel = Component.translatable("options.on");
    private Component offLabel = Component.translatable("options.off");

    public BooleanOption(String id, boolean defaultValue) {
        super(id, defaultValue, Codec.BOOL);
    }

    /** Like Shown / Hidden instead of ON / OFF. */
    public BooleanOption labels(Component on, Component off) {
        this.onLabel = on;
        this.offLabel = off;
        return this;
    }

    public BooleanOption yesNo() {
        return labels(Component.translatable("gui.yes"), Component.translatable("gui.no"));
    }

    public Component onLabel() {
        return onLabel;
    }

    public Component offLabel() {
        return offLabel;
    }

    public void toggle() {
        setPending(!pending());
    }

    @Override
    public Component format(Boolean value) {
        return value ? onLabel : offLabel;
    }

    @Override
    public Control createControl(ControlContext context) {
        return new ToggleControl(context, this);
    }
}
