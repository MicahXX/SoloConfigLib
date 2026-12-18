package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Popup;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

/** Modal question with a row of buttons. The last button is the main one and Enter presses it. */
@ApiStatus.Internal
public final class ConfirmPopup extends Popup {
    public record Choice(Component label, Runnable action) {
    }

    private static final int PAD = 8;
    private static final int BUTTON = 18;

    private final Component title;
    private final Component message;
    private final List<Choice> choices;
    private final List<Anim> hover = new ArrayList<>();
    private final int height;
    private final int width;

    public ConfirmPopup(Font font, Component title, Component message, List<Choice> choices, int screenWidth) {
        this.title = title;
        this.message = message;
        this.choices = choices;
        choices.forEach(choice -> hover.add(new Anim(0)));
        int buttons = choices.stream().mapToInt(choice -> Math.max(56, font.width(choice.label()) + 16) + 4).sum();
        this.width = Math.clamp(Math.max(buttons + 2 * PAD, font.width(title) + 2 * PAD), 180, Math.max(180, screenWidth - 20));
        int textHeight = font.split(message, width - 2 * PAD).size() * (font.lineHeight + 1);
        this.height = PAD + 12 + textHeight + 8 + BUTTON + PAD;
    }

    @Override
    public Rect bounds() {
        return new Rect((context.screenWidth() - width) / 2, (context.screenHeight() - height) / 2, width, height);
    }

    @Override
    public void render(Draw d, int mouseX, int mouseY) {
        Rect bounds = bounds();
        d.popupPanel(bounds);
        d.heading(title, bounds.x() + PAD, bounds.y() + PAD, width - 2 * PAD);
        d.wrappedText(message, bounds.x() + PAD, bounds.y() + PAD + 13, width - 2 * PAD, d.theme().description(), false);
        List<Rect> buttons = buttons(d.font());
        for (int i = 0; i < choices.size(); i++) {
            Rect r = buttons.get(i);
            double h = hover.get(i).approach(r.contains(mouseX, mouseY) ? 1 : 0, 30);
            if (i == choices.size() - 1) d.accentButton(r, choices.get(i).label(), h);
            else d.button(r, choices.get(i).label(), h, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        List<Rect> buttons = buttons(context.font());
        for (int i = 0; i < choices.size(); i++) {
            if (buttons.get(i).contains(event.x(), event.y())) {
                choose(i);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Keys.isEnter(event)) {
            choose(choices.size() - 1);
            return true;
        }
        return false;
    }

    @Override
    public boolean modal() {
        return true;
    }

    private void choose(int index) {
        Sounds.click();
        close();
        choices.get(index).action().run();
    }

    private List<Rect> buttons(Font font) {
        List<Rect> rects = new ArrayList<>();
        Rect bounds = bounds();
        int x = bounds.right() - PAD;
        int y = bounds.bottom() - PAD - BUTTON;
        for (int i = choices.size() - 1; i >= 0; i--) {
            int w = Math.max(56, font.width(choices.get(i).label()) + 16);
            x -= w;
            rects.addFirst(new Rect(x, y, w, BUTTON));
            x -= 4;
        }
        return rects;
    }
}
