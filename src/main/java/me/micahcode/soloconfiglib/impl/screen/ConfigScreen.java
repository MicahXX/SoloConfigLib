package me.micahcode.soloconfiglib.impl.screen;

import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.Category;
import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.Group;
import me.micahcode.soloconfiglib.api.Icon;
import me.micahcode.soloconfiglib.api.SoloConfig;
import me.micahcode.soloconfiglib.api.Theme;
import me.micahcode.soloconfiglib.api.gui.Anim;
import me.micahcode.soloconfiglib.api.gui.Colors;
import me.micahcode.soloconfiglib.api.gui.Control;
import me.micahcode.soloconfiglib.api.gui.ControlContext;
import me.micahcode.soloconfiglib.api.gui.Draw;
import me.micahcode.soloconfiglib.api.gui.Popup;
import me.micahcode.soloconfiglib.api.gui.Rect;
import me.micahcode.soloconfiglib.api.gui.Sounds;
import me.micahcode.soloconfiglib.api.gui.Widget;
import me.micahcode.soloconfiglib.impl.EditSession;
import me.micahcode.soloconfiglib.impl.Keys;
import me.micahcode.soloconfiglib.impl.LibSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Tabs on the left, the open tab's settings in the middle, details and the buttons on the right.
 * Input goes to an open popup first, then the focused control, the search field and the rest.
 */
@ApiStatus.Internal
public final class ConfigScreen extends Screen implements ControlContext {
    private static final int TOP = 6;
    private static final int MARGIN = 6;
    private static final int GAP = 4;
    private static final int OFFSCREEN = Integer.MIN_VALUE / 2;
    private static final Identifier SEARCH_ICON = Identifier.withDefaultNamespace("icon/search");
    // the search text starts right of the 12 px icon
    private static final int SEARCH_TEXT_X = 17;

    private final SoloConfig config;
    private final Screen parent;
    private final EditSession session = new EditSession();
    private final Map<Entry<?>, Control> controls = new IdentityHashMap<>();
    private final EntryList list = new EntryList(this::control);
    private final TabBar tabs = new TabBar();
    private final DetailsPanel details = new DetailsPanel();
    private final TextInput search = new TextInput().maxLength(48);
    private final Anim pageIn = new Anim(1);
    private final Anim searchHover = new Anim(0);
    private final long openedAt = System.nanoTime();
    private Category open;
    private final Map<AbstractOption<?, ?>, Object> draft = new IdentityHashMap<>();
    private boolean selectingSearch;
    private Popup popup;
    private long popupOpenedAt;
    private Control focused;
    private Control dragging;
    private boolean searchFocused;
    private boolean closing;
    private Rect tabBarRect = Rect.EMPTY;
    private Rect contentRect = Rect.EMPTY;
    private Rect detailsRect = Rect.EMPTY;
    private Theme theme = Theme.VANILLA;

    public ConfigScreen(SoloConfig config, @Nullable Screen parent) {
        super(config.title());
        this.config = config;
        this.parent = parent;
        this.open = config.categories().getFirst();
        // an unsaved edit left by another screen of the same config is dropped
        for (AbstractOption<?, ?> option : config.options()) option.beginEdit(false);
        config.setSession(session);
        search.onChange(text -> list.resetScroll());
    }

    private Control control(Entry<?> entry) {
        return controls.computeIfAbsent(entry, e -> e.createControl(this));
    }

    @Override
    protected void init() {
        // a dropdown hangs on a control that just moved
        if (popup != null && !popup.modal()) closePopup(popup);
    }

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor g) {
        if (theme.texturedPanels()) super.extractMenuBackground(g);
        else g.fill(0, 0, width, height, theme.backdrop());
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
        theme = config.theme();
        Draw d = new Draw(g, font, theme);
        layout();
        int mx = popup == null ? mouseX : OFFSCREEN;
        int my = popup == null ? mouseY : OFFSCREEN;

        String query = search.text().strip().toLowerCase(Locale.ROOT);
        boolean searching = !query.isEmpty();
        List<EntryList.Section> sections = sections(query);

        // a lone tab shows the config's name, with more tabs the name moves above the details
        boolean single = config.categories().size() == 1;
        List<Component> names = single ? List.of(config.title()) : config.categories().stream().map(Category::name).toList();
        tabs.layout(d, tabBarRect, config.categories(), names, searching ? null : open);
        d.panel(contentRect, theme.mainPanel(), tabs.openFrom(), tabs.openTo());
        d.panel(detailsRect, theme.sidePanel());
        tabs.render(d, searching ? matchingCategories(sections) : null, mx, my);

        double progress = pageIn.approach(1, 20);
        Rect view = contentRect.inset(2);
        list.layout(sections, view, (int) Math.round((1 - progress) * 6));
        if (!single) {
            Rect title = new Rect(detailsRect.x(), tabBarRect.y() + 3, detailsRect.width(), TabBar.HEIGHT - 2);
            d.centeredText(config.title(), title, theme.heading(), true);
        }
        list.render(d, mx, my, popup == null);
        if (sections.isEmpty()) {
            Component none = searching ? Component.translatable("soloconfiglib.screen.noMatches", search.text().strip())
                    : Component.translatable("soloconfiglib.screen.empty");
            d.text(none, view.x() + 8, view.y() + 8, view.width() - 16, theme.faint(), true);
        }
        if (progress < 1) {
            // the new page fades in under a veil in the panel's own color
            d.fill(view, Colors.fade(theme.mainPanel() | 0xFF000000, (1 - progress) * 0.9));
        }

        Widget cardDetails = config.cardDetails();
        if (cardDetails != null && details.cardAt(mx, my)) details.showWidget(cardDetails);
        else details.show(list.hovered() != null ? list.hovered() : list.selected());
        details.render(d, config.card(), open, canResetTab(), unsavedCount() > 0, session.canUndo(), mx, my);
        renderSearch(d, details.searchRect(), mx, my);

        double opened = (System.nanoTime() - openedAt) / 150e6;
        if (opened < 1 && !LibSettings.reducedMotion()) g.fill(0, 0, width, height, Colors.fade(0xA0000000, 1 - Colors.easeOut(opened)));

        if (popup != null) {
            // a new stratum so the popup covers text drawn before it
            g.nextStratum();
            double shown = LibSettings.reducedMotion() ? 1 : Colors.easeOut((System.nanoTime() - popupOpenedAt) / (popup.modal() ? 150e6 : 120e6));
            if (popup.modal()) g.fill(0, 0, width, height, Colors.fade(0x80000000, shown));
            g.pose().pushMatrix();
            g.pose().translate(0, (float) ((1 - shown) * (popup.modal() ? 4 : -3)));
            popup.render(d, mouseX, mouseY);
            g.pose().popMatrix();
        }
    }

    private void renderSearch(Draw d, Rect r, int mouseX, int mouseY) {
        boolean over = r.contains(mouseX, mouseY);
        d.textField(r, searchFocused, searchHover.approach(over && !searchFocused ? 1 : 0, 30), false);
        // vanilla's own search icon, the one from the social interactions screen
        d.sprite(SEARCH_ICON, r.x() + 2, r.y() + (r.height() - 12) / 2, 12, 12);
        search.render(d, r.x() + SEARCH_TEXT_X, r.y() + (r.height() - 8) / 2, r.width() - SEARCH_TEXT_X - 4, searchFocused,
                Component.translatable("soloconfiglib.screen.search"), theme.text(), theme.faint());
    }

    private void layout() {
        int top = TOP + TabBar.HEIGHT;
        int body = height - top - MARGIN;
        int detailsWidth = Math.clamp(width / 4, 110, 160);
        detailsRect = new Rect(width - MARGIN - detailsWidth, top, detailsWidth, body);
        details.layout(detailsRect, config.card());
        contentRect = new Rect(MARGIN, top, detailsRect.x() - GAP - MARGIN, body);
        tabBarRect = new Rect(contentRect.x(), TOP, contentRect.width(), TabBar.HEIGHT);
    }

    private List<EntryList.Section> sections(String query) {
        List<EntryList.Section> sections = new ArrayList<>();
        if (query.isEmpty()) {
            for (Group group : open.groups()) {
                if (group.entries().isEmpty()) continue;
                sections.add(new EntryList.Section(group, group.isUntitled() ? null : group.name(), group.entries(), !group.isUntitled()));
            }
            return sections;
        }
        for (Category category : config.categories()) {
            for (Group group : category.groups()) {
                boolean groupMatches = !group.isUntitled() && matches(group.name(), query);
                List<Entry<?>> entries = group.entries().stream()
                        .filter(entry -> entry.isVisible() && (groupMatches || matches(entry, query))).toList();
                if (entries.isEmpty()) continue;
                Component title = group.isUntitled() ? category.name() : group.name();
                sections.add(new EntryList.Section(group, title, entries, false));
            }
        }
        return sections;
    }

    private static boolean matches(Entry<?> entry, String query) {
        if (matches(entry.name(), query)) return true;
        Component description = entry.description();
        if (description != null && matches(description, query)) return true;
        return entry.keywords().stream().anyMatch(keyword -> keyword.toLowerCase(Locale.ROOT).contains(query));
    }

    private static boolean matches(Component text, String query) {
        return text.getString().toLowerCase(Locale.ROOT).contains(query);
    }

    /** Reset is offered while the open tab has something to reset and no search is running. */
    private boolean canResetTab() {
        return search.text().isBlank() && open.entries()
                .anyMatch(entry -> entry instanceof AbstractOption<?, ?> option && entry.isEnabled() && !option.isDefault());
    }

    private Set<Category> matchingCategories(List<EntryList.Section> sections) {
        Set<Category> result = new HashSet<>();
        for (EntryList.Section section : sections) result.add(section.group().category());
        return result;
    }

    private void openTab(Category category, boolean animate) {
        if (category == open) return;
        open = category;
        list.resetScroll();
        list.select(null);
        details.clear();
        pageIn.set(animate ? 0 : 1);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (popup != null) {
            Popup current = popup;
            if (current.bounds().contains(mx, my) || current.modal()) {
                current.mouseClicked(event, doubleClick);
            } else {
                closePopup(current);
            }
            return true;
        }
        if (focused != null && !focused.area().contains(mx, my)) focus(null);
        // other buttons are only for controls, like going back through choices
        if (!Keys.isLeftClick(event)) {
            EntryList.Row row = list.rowAt(mx, my);
            return row != null && row.enabled() && row.controlRect().contains(mx, my) && row.control().mouseClicked(event, doubleClick);
        }

        Rect searchRect = details.searchRect();
        if (searchRect.contains(mx, my)) {
            focus(null);
            searchFocused = true;
            search.click(font, mx, searchRect.x() + SEARCH_TEXT_X, false);
            if (doubleClick) search.selectAll();
            selectingSearch = !doubleClick;
            return true;
        }
        searchFocused = false;

        switch (details.actionAt(mx, my)) {
            case DONE -> {
                Sounds.click();
                requestClose();
                return true;
            }
            case UNDO -> {
                Sounds.click();
                undo();
                return true;
            }
            case SAVE -> {
                save();
                return true;
            }
            case RESET -> {
                Sounds.reset();
                // picked first, resetting one option can gray out others
                List<Entry<?>> enabled = open.entries().filter(Entry::isEnabled).toList();
                session.batch(() -> enabled.forEach(entry -> {
                    if (entry instanceof AbstractOption<?, ?> option) option.resetPending();
                }));
                return true;
            }
            case NONE -> {
            }
        }

        if (tabs.arrowAt(mx, my)) {
            Sounds.click();
            return true;
        }
        Category tab = tabs.tabAt(mx, my);
        if (tab != null) {
            if (!search.text().isBlank()) {
                // the results span all tabs, so a tab jumps to its first result
                Set<Category> matching = matchingCategories(sections(search.text().strip().toLowerCase(Locale.ROOT)));
                if (!matching.contains(tab)) return true;
                Sounds.click();
                sections(search.text().strip().toLowerCase(Locale.ROOT)).stream()
                        .filter(section -> section.group().category() == tab).findFirst()
                        .ifPresent(section -> list.scrollTo(section.group()));
            } else if (tab != open) {
                Sounds.page();
                openTab(tab, true);
                tabs.reveal(tab);
            }
            return true;
        }

        if (list.startScrollbar(mx, my)) return true;
        if (list.toggleHeadingAt(mx, my)) {
            Sounds.click();
            return true;
        }

        EntryList.Row row = list.rowAt(mx, my);
        if (row != null) {
            list.select(null);
            if (!row.enabled()) {
                Sounds.denied();
                return true;
            }
            if (row.reset().contains(mx, my) && row.entry() instanceof AbstractOption<?, ?> option) {
                option.resetPending();
                Sounds.reset();
                return true;
            }
            if (row.controlRect().contains(mx, my)) {
                if (row.control().mouseClicked(event, doubleClick)) dragging = row.control();
                return true;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (popup != null) popup.mouseDragged(event);
        else if (dragging != null) dragging.mouseDragged(event);
        else if (selectingSearch) search.drag(font, event.x(), details.searchRect().x() + SEARCH_TEXT_X);
        else list.dragScrollbar(event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (popup != null) popup.mouseReleased(event);
        if (dragging != null) {
            dragging.mouseReleased(event);
            dragging = null;
        }
        selectingSearch = false;
        list.stopScrollbar();
        session.seal();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (popup != null) {
            if (popup.bounds().contains(mouseX, mouseY)) popup.mouseScrolled(mouseX, mouseY, vertical);
            return true;
        }
        if (tabs.scroll(mouseX, mouseY, vertical != 0 ? vertical : -horizontal)) return true;
        if (contentRect.contains(mouseX, mouseY)) list.scrollBy(vertical);
        else details.scroll(mouseX, mouseY, vertical);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (popup != null) {
            if (event.isEscape()) closePopup(popup);
            else popup.keyPressed(event);
            return true;
        }
        if (focused != null) {
            if (focused.keyPressed(event)) return true;
            boolean shortcut = Keys.isShortcut(event, 's') || Keys.isShortcut(event, 'z') || Keys.isShortcut(event, 'y');
            if (shortcut || event.isEscape() || event.key() == Keys.TAB) focus(null);
            if (!shortcut) return true;
        }
        if (searchFocused) {
            if (event.isEscape()) {
                if (search.text().isEmpty()) searchFocused = false;
                search.setText("");
                list.resetScroll();
                return true;
            }
            if (Keys.isEnter(event) || event.key() == Keys.DOWN) {
                searchFocused = false;
                moveSelection(1);
                return true;
            }
            if (search.keyPressed(event)) return true;
            // it's a letter here, not a press of the selected setting
            if (event.key() == Keys.SPACE) return true;
        }
        if (Keys.isShortcut(event, 's')) {
            save();
            return true;
        }
        if (Keys.isShortcut(event, 'z')) {
            if (event.hasShiftDown()) redo();
            else undo();
            return true;
        }
        if (Keys.isShortcut(event, 'y')) {
            redo();
            return true;
        }
        if (Keys.isShortcut(event, 'f')) {
            searchFocused = true;
            search.selectAll();
            return true;
        }
        switch (event.key()) {
            case Keys.UP -> {
                moveSelection(-1);
                return true;
            }
            case Keys.DOWN -> {
                moveSelection(1);
                return true;
            }
            case Keys.LEFT, Keys.RIGHT -> {
                Entry<?> selected = list.selected();
                if (selected != null && selected.isEnabled()) {
                    control(selected).adjust(event.key() == Keys.LEFT ? -1 : 1);
                    session.seal();
                }
                return true;
            }
            case Keys.ENTER, Keys.NUMPAD_ENTER, Keys.SPACE -> {
                Entry<?> selected = list.selected();
                if (selected != null && selected.isEnabled()) control(selected).activate();
                return true;
            }
            case Keys.PAGE_UP -> {
                list.page(-1);
                return true;
            }
            case Keys.PAGE_DOWN -> {
                list.page(1);
                return true;
            }
            case Keys.TAB -> {
                if (search.text().isBlank()) {
                    List<Category> all = config.categories();
                    int next = Math.floorMod(all.indexOf(open) + (event.hasShiftDown() ? -1 : 1), all.size());
                    openTab(all.get(next), false);
                    tabs.reveal(all.get(next));
                    Sounds.page();
                }
                return true;
            }
            default -> {
            }
        }
        if (event.isEscape()) {
            if (!search.text().isEmpty()) {
                search.setText("");
                list.resetScroll();
            } else if (list.selected() != null) {
                list.select(null);
            } else {
                requestClose();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (popup != null) return popup.charTyped(event);
        if (focused != null) return focused.charTyped(event);
        // typing with nothing focused starts a search, like in most settings apps
        if (!searchFocused && LibSettings.typeToSearch() && Character.isLetterOrDigit(event.codepoint())) {
            searchFocused = true;
            search.setText("");
        }
        return searchFocused && search.charTyped(event);
    }

    private void moveSelection(int direction) {
        List<Entry<?>> entries = list.navigable();
        if (entries.isEmpty()) return;
        int index = entries.indexOf(list.selected());
        int next = index < 0 ? (direction > 0 ? 0 : entries.size() - 1) : Math.clamp(index + direction, 0, entries.size() - 1);
        list.select(entries.get(next));
        details.show(entries.get(next));
    }

    private void undo() {
        session.undo();
    }

    private void redo() {
        session.redo();
    }

    private int unsavedCount() {
        int count = 0;
        for (AbstractOption<?, ?> option : config.options()) {
            if (option.isUnsaved()) count++;
        }
        return count;
    }

    private void save() {
        focus(null);
        List<Runnable> listeners = new ArrayList<>();
        boolean restart = false;
        for (AbstractOption<?, ?> option : config.options()) {
            Runnable call = option.commit();
            if (call == null) continue;
            listeners.add(call);
            restart |= option.isRestartRequired();
        }
        if (listeners.isEmpty()) return;
        config.save();
        listeners.forEach(Runnable::run);
        Sounds.saved();
        details.saved();
        if (restart) toast(Component.translatable("soloconfiglib.toast.restart"));
    }

    @Override
    public void onClose() {
        requestClose();
    }

    private void requestClose() {
        focus(null);
        int unsaved = unsavedCount();
        if (unsaved == 0 || !LibSettings.askBeforeDiscard()) {
            close();
            return;
        }
        openPopup(new ConfirmPopup(font, Component.translatable("soloconfiglib.screen.unsavedTitle"),
                unsaved == 1 ? Component.translatable("soloconfiglib.screen.unsavedMessage.one")
                        : Component.translatable("soloconfiglib.screen.unsavedMessage", unsaved), List.of(
                new ConfirmPopup.Choice(Component.translatable("gui.cancel"), () -> {
                }),
                new ConfirmPopup.Choice(Component.translatable("soloconfiglib.screen.discard"), this::close),
                new ConfirmPopup.Choice(Component.translatable("soloconfiglib.screen.saveAndClose"), () -> {
                    save();
                    close();
                })), width));
    }

    private void close() {
        closing = true;
        popup = null;
        minecraft.gui.setScreen(parent);
    }

    /**
     * Unsaved values never leak out of the screen, however it was closed. If a button only opened
     * another screen on top they're kept for when the player comes back.
     */
    @Override
    public void removed() {
        if (popup != null) popup.onClosed();
        popup = null;
        focus(null);
        for (AbstractOption<?, ?> option : config.options()) {
            if (!closing && option.isUnsaved()) draft.put(option, option.pending());
            option.discardPending();
        }
        if (config.session() == session) config.setSession(null);
        if (closing) session.clear();
    }

    @Override
    public void added() {
        // coming back from a screen a button opened
        if (config.session() != session) {
            for (AbstractOption<?, ?> option : config.options()) option.beginEdit(false);
            draft.forEach(AbstractOption::restorePending);
            draft.clear();
            config.setSession(session);
        }
    }

    @Override
    public SoloConfig config() {
        return config;
    }

    @Override
    public Theme theme() {
        return theme;
    }

    @Override
    public Font font() {
        return font;
    }

    @Override
    public int screenWidth() {
        return width;
    }

    @Override
    public int screenHeight() {
        return height;
    }

    @Override
    public void openPopup(Popup popup) {
        if (closing) return;
        if (this.popup != null) this.popup.onClosed();
        focus(null);
        searchFocused = false;
        popup.attach(this);
        this.popup = popup;
        popupOpenedAt = System.nanoTime();
    }

    @Override
    public void closePopup(Popup popup) {
        if (this.popup != popup) return;
        this.popup = null;
        popup.onClosed();
        session.seal();
    }

    @Override
    public void dropdown(Rect anchor, List<Component> choices, List<Icon> icons, int selected, IntConsumer onPick) {
        int textWidth = choices.stream().mapToInt(font::width).max().orElse(0);
        openPopup(new DropdownPopup(anchor, choices, icons, selected, onPick, width, height, textWidth));
    }

    @Override
    public void pickColor(Rect anchor, Component title, int argb, boolean alpha, List<Integer> presets, IntConsumer onChange) {
        openPopup(new ColorPickerPopup(anchor, title, argb, alpha, presets, onChange, width, height));
    }

    @Override
    public void confirm(Component title, Component message, Component confirmLabel, Runnable onConfirm) {
        openPopup(new ConfirmPopup(font, title, message, List.of(
                new ConfirmPopup.Choice(Component.translatable("gui.cancel"), () -> {
                }),
                new ConfirmPopup.Choice(confirmLabel, onConfirm)), width));
    }

    @Override
    public void prompt(Component title, String initial, Function<String, @Nullable Component> problem, Consumer<String> onDone) {
        openPopup(new PromptPopup(title, initial, problem, onDone, width));
    }

    @Override
    public void focus(@Nullable Control control) {
        if (control == focused) return;
        Control old = focused;
        focused = control;
        if (old != null) old.focusChanged(false);
        if (control != null) {
            searchFocused = false;
            control.focusChanged(true);
        }
        session.seal();
    }

    @Override
    public boolean isFocused(Control control) {
        return focused == control;
    }

    @Override
    public void toast(Component message) {
        SystemToast.add(minecraft.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, config.title(), message);
    }

    @Override
    public void batch(Runnable edits) {
        session.batch(edits);
    }

    @Override
    public Component getNarrationMessage() {
        Entry<?> selected = list.selected();
        if (selected == null) return super.getNarrationMessage();
        return Component.empty().append(selected.name()).append(", ").append(control(selected).narration());
    }
}
