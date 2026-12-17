package me.micahcode.soloconfiglib.testmod;

import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Widget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

/** The card above the search field. */
final class InfoCard implements Widget {
    private final Icon icon = Icon.item(Items.NETHER_STAR);

    @Override
    public int height(int width) {
        return 26;
    }

    @Override
    public void render(Draw d, Rect area, int mouseX, int mouseY) {
        d.well(area);
        icon.draw(d, area.x() + 5, area.y() + 5);
        d.text(Component.literal("Test mod"), area.x() + 25, area.y() + 5, area.width() - 30, d.theme().text(), true);
        d.smallText(Component.literal("point here"), area.x() + 25, area.y() + 16, d.theme().faint());
    }

    static final class Details implements Widget {
        @Override
        public int height(int width) {
            return 60;
        }

        @Override
        public void render(Draw d, Rect area, int mouseX, int mouseY) {
            int y = d.wrappedText(Component.literal("Card"), area.x(), area.y(), area.width(), d.theme().text(), true);
            d.wrappedText(Component.literal("Mods can put anything here, like the player's skin and stats in HQTiers."),
                    area.x(), y + 4, area.width(), d.theme().description(), false);
        }
    }
}
