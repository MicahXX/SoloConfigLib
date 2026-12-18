package me.micahcode.soloconfiglib.impl.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Popup;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.impl.Keys;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;

/** Modal text box for naming something. Enter or Done accepts once the text passes the check. */
@ApiStatus.Internal
public final class PromptPopup extends Popup {
    private static final int PAD = 8;
    private static final int FIELD = 18;
    private static final int BUTTON = 18;
    private static final int WIDTH = 220;

    private final Component title;
    private final Function<String, @Nullable Component> problem;
    private final Consumer<String> onDone;
    private final TextInput input = new TextInput().maxLength(48);
    private final Anim cancelHover = new Anim(0);
    private final Anim doneHover = new Anim(0);
    private final int width;

    public PromptPopup(Component title, String initial, Function<String, @Nullable Component> problem, Consumer<String> onDone,
                       int screenWidth) {
        this.title = title;
        this.problem = problem;
        this.onDone = onDone;
        input.setText(initial);
        input.selectAll();
        this.width = Math.min(WIDTH, screenWidth - 20);
    }

    @Override
    public Rect bounds() {
        // title, field, one line for the problem, buttons
        int height = PAD + 13 + FIELD + 14 + BUTTON + PAD;
        return new Rect((context.screenWidth() - width) / 2, (context.screenHeight() - height) / 2, width, height);
    }

    private Rect field() {
        Rect bounds = bounds();
        return new Rect(bounds.x() + PAD, bounds.y() + PAD + 13, bounds.width() - 2 * PAD, FIELD);
    }

    private Rect doneButton() {
        Rect bounds = bounds();
        return new Rect(bounds.right() - PAD - 64, bounds.bottom() - PAD - BUTTON, 64, BUTTON);
    }

    private Rect cancelButton() {
        Rect done = doneButton();
        return new Rect(done.x() - 4 - 64, done.y(), 64, BUTTON);
    }

    /** What's wrong with the text, or null when it can be used. Blank text is never usable. */
    private @Nullable Component currentProblem() {
        String text = input.text().strip();
        return text.isEmpty() ? Component.empty() : problem.apply(text);
    }

    @Override
    public void render(Draw d, int mouseX, int mouseY) {
        Rect bounds = bounds();
        d.popupPanel(bounds);
        d.heading(title, bounds.x() + PAD, bounds.y() + PAD, bounds.width() - 2 * PAD);

        Rect field = field();
        Component issue = currentProblem();
        boolean shownIssue = issue != null && !issue.getString().isEmpty();
        d.textField(field, true, field.contains(mouseX, mouseY) ? 1 : 0, shownIssue);
        input.render(d, field.x() + 4, field.y() + (field.height() - 8) / 2, field.width() - 8, true,
                Component.empty(), d.theme().text(), d.theme().faint());
        if (shownIssue) d.text(issue, field.x(), field.bottom() + 4, field.width(), d.theme().error(), false);
        if (field.contains(mouseX, mouseY)) d.graphics().requestCursor(CursorTypes.IBEAM);

        Rect cancel = cancelButton();
        Rect done = doneButton();
        d.button(cancel, Component.translatable("gui.cancel"), cancelHover.approach(cancel.contains(mouseX, mouseY) ? 1 : 0, 30), true);
        double doneShown = doneHover.approach(done.contains(mouseX, mouseY) ? 1 : 0, 30);
        if (issue == null) d.accentButton(done, Component.translatable("gui.done"), doneShown);
        else d.button(done, Component.translatable("gui.done"), 0, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Rect field = field();
        if (field.contains(event.x(), event.y())) {
            input.click(context.font(), event.x(), field.x() + 4, false);
            if (doubleClick) input.selectAll();
        } else if (cancelButton().contains(event.x(), event.y())) {
            Sounds.click();
            close();
        } else if (doneButton().contains(event.x(), event.y())) {
            accept();
        }
        return true;
    }

    @Override
    public void mouseDragged(MouseButtonEvent event) {
        input.drag(context.font(), event.x(), field().x() + 4);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Keys.isEnter(event)) {
            accept();
            return true;
        }
        return input.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return input.charTyped(event);
    }

    @Override
    public boolean modal() {
        return true;
    }

    @Override
    public boolean wantsTextInput() {
        return true;
    }

    private void accept() {
        if (currentProblem() != null) {
            Sounds.denied();
            return;
        }
        Sounds.click();
        close();
        onDone.accept(input.text().strip());
    }
}
