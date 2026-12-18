package me.micahcode.soloconfiglib.api.option;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.Codec;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.impl.control.KeybindControl;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Stays a vanilla key binding, saved in options.txt and shown in Controls. A new key applies on
 * save like everything else.
 */
public final class KeybindOption extends AbstractOption<InputConstants.Key, KeybindOption> {
    private static final Codec<InputConstants.Key> CODEC = Codec.STRING.xmap(InputConstants::getKey, InputConstants.Key::getName);

    private final KeyMapping mapping;

    public KeybindOption(KeyMapping mapping) {
        super(mapping.getName().replaceAll("[^A-Za-z0-9_.-]", "_"), mapping.getDefaultKey(), CODEC);
        this.mapping = mapping;
        notStored();
        name(Component.translatable(mapping.getName()));
        bind(() -> InputConstants.getKey(mapping.saveString()), key -> {
            mapping.setKey(key);
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        });
    }

    public KeyMapping mapping() {
        return mapping;
    }

    public List<Component> conflicts(InputConstants.Key key) {
        List<Component> conflicts = new ArrayList<>();
        if (key.equals(InputConstants.UNKNOWN)) return conflicts;
        for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
            if (other != mapping && keyOf(other).equals(key)) {
                conflicts.add(Component.translatable(other.getName()));
            }
        }
        return conflicts;
    }

    /** An unsaved key of another binding in this config already counts. */
    private InputConstants.Key keyOf(KeyMapping other) {
        if (config() != null) {
            for (AbstractOption<?, ?> option : config().options()) {
                if (option instanceof KeybindOption keybind && keybind.mapping == other) return keybind.pending();
            }
        }
        return InputConstants.getKey(other.saveString());
    }

    @Override
    public Component format(InputConstants.Key value) {
        return value.equals(InputConstants.UNKNOWN) ? Component.translatable("key.keyboard.unknown") : value.getDisplayName();
    }

    @Override
    public Control createControl(ControlContext context) {
        return new KeybindControl(context, this);
    }
}
