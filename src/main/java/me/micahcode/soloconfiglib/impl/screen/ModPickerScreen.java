package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.impl.Keys;
import me.micahcode.soloconfiglib.impl.LibSettings;
import me.micahcode.soloconfiglib.impl.ModIcons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Picks which mod's settings to open, when more than one mod uses the lib. */
@ApiStatus.Internal
public final class ModPickerScreen extends Screen {
    private static final int ROW = 36;
    private static final int ROW_GAP = 2;
    private static final int ICON = 32;
    private static final int PAD = 4;
    private static final int MAX_WIDTH = 280;
    private static final int BUTTON_HEIGHT = 20;
    private static final int TITLE_SPACE = 16;
    private static final int BUTTON_SPACE = 6 + BUTTON_HEIGHT;

    private final Screen parent;
    private final List<SoloConfig> configs;
    private final List<Anim> rowHover = new ArrayList<>();
    private final Anim libHover = new Anim(0);
    private final Anim doneHover = new Anim(0);
    private final Anim scrollHover = new Anim(0);
    private final ScrollDrag scrollDrag = new ScrollDrag();
    private Theme theme = Theme.VANILLA;
    private double scroll;
    private int selected = -1;

    private Rect panel = Rect.EMPTY;
    private Rect view = Rect.EMPTY;
    private Rect libButton = Rect.EMPTY;
    private Rect doneButton = Rect.EMPTY;
    private int titleY;

    public ModPickerScreen(@Nullable Screen parent, List<SoloConfig> configs) {
        super(Component.translatable("soloconfiglib.picker.title"));
        this.parent = parent;
        this.configs = List.copyOf(configs);
        for (int i = 0; i < this.configs.size(); i++) rowHover.add(new Anim(0));
    }

    private int contentHeight() {
        return configs.size() * (ROW + ROW_GAP) - ROW_GAP;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - view.height());
    }

    private void layout() {
        int panelWidth = Math.min(MAX_WIDTH, width - 20);
        int room = height - TITLE_SPACE - BUTTON_SPACE - 16;
        int viewHeight = Math.max(ROW, Math.min(contentHeight(), room - 2 * PAD));
        int panelHeight = viewHeight + 2 * PAD;
        int top = Math.max(6, (height - (TITLE_SPACE + panelHeight + BUTTON_SPACE)) / 2);
        titleY = top;
        panel = new Rect((width - panelWidth) / 2, top + TITLE_SPACE, panelWidth, panelHeight);
        view = panel.inset(PAD);
        int buttonY = panel.bottom() + 6;
        int buttonWidth = (panelWidth - 4) / 2;
        libButton = new Rect(panel.x(), buttonY, buttonWidth, BUTTON_HEIGHT);
        doneButton = new Rect(panel.right() - buttonWidth, buttonY, buttonWidth, BUTTON_HEIGHT);
        scroll = Math.clamp(scroll, 0, maxScroll());
    }

    private Rect row(int index) {
        int rowWidth = view.width() - (maxScroll() > 0 ? 8 : 0);
        return new Rect(view.x(), view.y() + index * (ROW + ROW_GAP) - (int) Math.round(scroll), rowWidth, ROW);
    }

    private int rowAt(double mx, double my) {
        if (!view.contains(mx, my)) return -1;
        for (int i = 0; i < configs.size(); i++) {
            if (row(i).contains(mx, my)) return i;
        }
        return -1;
    }

    @Override
    //? if >=26.4 {
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();
    //?} elif >=26.1 {
    /*public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
    *///?} else {
    /*public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
    *///?}
        theme = LibSettings.CONFIG.theme();
        Draw d = new Draw(g, font, theme);
        layout();

        d.centeredText(title, new Rect(panel.x(), titleY, panel.width(), 10), theme.heading(), true);
        d.panel(panel, theme.mainPanel());

        int hovered = rowAt(mouseX, mouseY);
        d.clip(view);
        for (int i = 0; i < configs.size(); i++) {
            Rect r = row(i);
            double h = rowHover.get(i).approach(i == hovered || i == selected ? 1 : 0, i == hovered ? 45 : 25);
            if (r.bottom() < view.y() || r.y() > view.bottom()) continue;
            drawRow(d, configs.get(i), r, h);
        }
        d.endClip();

        Rect track = track();
        double overTrack = scrollHover.approach(scrollDrag.active() || track.contains(mouseX, mouseY) ? 1 : 0, 30);
        d.scrollbar(track, view.height(), contentHeight(), scroll, overTrack);

        d.button(libButton, Component.translatable("soloconfiglib.picker.libSettings"),
                libHover.approach(libButton.contains(mouseX, mouseY) ? 1 : 0, 45), true);
        d.button(doneButton, CommonComponents.GUI_DONE, doneHover.approach(doneButton.contains(mouseX, mouseY) ? 1 : 0, 45), true);
    }

    private Rect track() {
        return new Rect(view.right() - 6, view.y(), 6, view.height());
    }

    private void drawRow(Draw d, SoloConfig config, Rect r, double hover) {
        d.frame(r, hover, true);
        Rect icon = new Rect(r.x() + 2, r.y() + 2, ICON, ICON);
        Identifier texture = ModIcons.icon(config.id());
        Component name = config.title();
        if (texture != null) {
            d.texture(texture, icon.x(), icon.y(), ICON, ICON);
        } else {
            d.well(icon);
            String letter = name.getString().isEmpty() ? "?" : name.getString().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
            d.graphics().pose().pushMatrix();
            d.graphics().pose().translate(icon.centerX() - font.width(letter), icon.centerY() - 7);
            d.graphics().pose().scale(2, 2);
            d.text(letter, 0, 0, theme.text(), true);
            d.graphics().pose().popMatrix();
        }
        int textX = icon.right() + 6;
        int textWidth = r.right() - 14 - textX;
        d.text(name, textX, r.y() + 7, textWidth, theme.text(), true);
        int count = config.options().size();
        Component detail = count == 1 ? Component.translatable("soloconfiglib.picker.count.one")
                : Component.translatable("soloconfiglib.picker.count", count);
        d.text(detail, textX, r.y() + 20, textWidth, theme.description(), false);
        d.chevronRight(r.right() - 10, r.centerY() - 2, theme.faint());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!Keys.isLeftClick(event)) return false;
        double mx = event.x();
        double my = event.y();
        if (scrollDrag.start(track(), view.height(), contentHeight(), scroll, mx, my)) {
            scroll = scrollDrag.scrollAt(my);
            return true;
        }
        int index = rowAt(mx, my);
        if (index >= 0) {
            openConfig(index);
            return true;
        }
        if (libButton.contains(mx, my)) {
            Sounds.click();
            minecraft.gui.setScreen(LibSettings.CONFIG.screen(this));
            return true;
        }
        if (doneButton.contains(mx, my)) {
            Sounds.click();
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (scrollDrag.active()) scroll = scrollDrag.scrollAt(event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        scrollDrag.stop();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.clamp(scroll - vertical * (ROW + ROW_GAP) / 2.0, 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == Keys.DOWN || event.key() == Keys.UP) {
            int step = event.key() == Keys.DOWN ? 1 : -1;
            selected = selected < 0 ? (step > 0 ? 0 : configs.size() - 1) : Math.floorMod(selected + step, configs.size());
            reveal(selected);
            Sounds.tick(configs.size() > 1 ? (double) selected / (configs.size() - 1) : 0);
            return true;
        }
        if (Keys.isEnter(event) && selected >= 0) {
            openConfig(selected);
            return true;
        }
        return super.keyPressed(event);
    }

    private void reveal(int index) {
        int top = index * (ROW + ROW_GAP);
        if (top < scroll) scroll = top;
        else if (top + ROW > scroll + view.height()) scroll = top + ROW - view.height();
        scroll = Math.clamp(scroll, 0, maxScroll());
    }

    private void openConfig(int index) {
        Sounds.click();
        minecraft.gui.setScreen(configs.get(index).screen(this));
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
