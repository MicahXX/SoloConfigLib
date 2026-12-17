package me.micahcode.soloconfiglib.api;

import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.impl.ItemIcons;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** 16x16 icon. Can also be a lambda: {@code (d, x, y) -> d.fill(x, y, x + 16, y + 16, color)} */
@FunctionalInterface
public interface Icon {
    void draw(Draw d, int x, int y);

    /**
     * The stack is created on first draw, so this is fine in static fields. Before a world has
     * loaded (title screen) the item's flat texture is drawn instead.
     */
    static Icon item(ItemLike item) {
        return new Icon() {
            private ItemStack stack;

            @Override
            public void draw(Draw d, int x, int y) {
                if (stack == null && ItemIcons.stacksReady()) stack = new ItemStack(item);
                if (stack != null) d.item(stack, x, y, 1);
                else ItemIcons.drawFlat(d, item.asItem(), x, y);
            }
        };
    }

    static Icon item(ItemStack stack) {
        return (d, x, y) -> d.item(stack, x, y, 1);
    }

    static Icon texture(Identifier texture) {
        return (d, x, y) -> d.texture(texture, x, y, 16, 16);
    }

    /** e.g. {@code mymod:icon/settings} for {@code textures/gui/sprites/icon/settings.png} */
    static Icon sprite(Identifier sprite) {
        return (d, x, y) -> d.sprite(sprite, x, y, 16, 16);
    }
}
