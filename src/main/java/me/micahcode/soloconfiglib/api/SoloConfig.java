package me.micahcode.soloconfiglib.api;

import com.google.gson.JsonObject;
import me.micahcode.soloconfiglib.api.gui.Widget;
import me.micahcode.soloconfiglib.impl.ConfigFile;
import me.micahcode.soloconfiglib.impl.EditSession;
import me.micahcode.soloconfiglib.impl.Lang;
import me.micahcode.soloconfiglib.impl.Platform;
import me.micahcode.soloconfiglib.impl.LibSettings;
import me.micahcode.soloconfiglib.impl.Registry;
import me.micahcode.soloconfiglib.impl.screen.ConfigScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A mod's config: the options, the file ({@code config/<id>.json5}) and the screen.
 * <pre>{@code
 * public final class MyConfig {
 *     public static final SoloConfig CONFIG = SoloConfig.of("mymod");
 *     public static final BooleanOption ENABLED = CONFIG.toggle("enabled", true);
 *     public static final NumberOption<Integer> RANGE = CONFIG.slider("range", 8, 1, 64);
 *     public static final ChoiceOption<Mode> MODE = CONFIG.choice("mode", Mode.FANCY);
 * }
 *
 * if (MyConfig.ENABLED.get()) { ... }
 * }</pre>
 * Tabs and groups:
 * <pre>{@code
 * static final Group TEXT = CONFIG.category("display").group("text");
 * public static final NumberOption<Integer> SCALE = TEXT.slider("scale", 100, 50, 200);
 * }</pre>
 * Option ids are unique per config and are the keys in the file, so moving an option to another
 * tab keeps its value. With Mod Menu installed the config gets a button there automatically.
 */
public final class SoloConfig implements EntryContainer {
    @ApiStatus.Internal
    public static final Logger LOGGER = LoggerFactory.getLogger("SoloConfigLib");
    private static final String DEFAULT_CATEGORY = "general";

    private final String id;
    private final List<Category> categories = new ArrayList<>();
    private final Map<Integer, Consumer<JsonObject>> migrations = new TreeMap<>();
    private final List<Runnable> saveListeners = new ArrayList<>();
    private final List<Runnable> loadListeners = new ArrayList<>();
    private String fileName;
    private String legacyFile;
    private int version = 1;
    private Component title;
    private Supplier<Theme> theme = () -> Theme.VANILLA;
    private Runnable saver;
    private Widget card;
    private Widget cardDetails;
    private volatile boolean loaded;
    private boolean loading;
    private boolean dirty;
    private EditSession session;

    private SoloConfig(String id) {
        this.id = Objects.requireNonNull(id);
        this.fileName = id + ".json5";
    }

    /** The id is used for the file name, the lang keys and Mod Menu. */
    public static SoloConfig of(String modId) {
        SoloConfig config = new SoloConfig(modId);
        Registry.register(config);
        return config;
    }

    public SoloConfig title(Component title) {
        this.title = title;
        return this;
    }

    public SoloConfig title(String title) {
        return title(Component.literal(title));
    }

    /** Players can still override this in the SoloConfigLib settings. */
    public SoloConfig theme(Theme theme) {
        Objects.requireNonNull(theme);
        this.theme = () -> theme;
        return this;
    }

    /** Read every frame, so it can follow an option of this config. */
    public SoloConfig theme(Supplier<Theme> theme) {
        this.theme = Objects.requireNonNull(theme);
        return this;
    }

    public SoloConfig fileName(String fileName) {
        checkOpen(null);
        this.fileName = fileName;
        return this;
    }

    /**
     * Old file to import once when the config file doesn't exist yet. Use migrate() from version 0
     * to rename keys.
     */
    public SoloConfig importFrom(String oldFileName) {
        checkOpen(null);
        this.legacyFile = oldFileName;
        return this;
    }

    /** Bump this when you rename or move values, and add a migrate() step for the old version. */
    public SoloConfig version(int version) {
        checkOpen(null);
        if (version < 1) throw new IllegalArgumentException("Config versions start at 1");
        this.version = version;
        return this;
    }

    /**
     * Edits the raw JSON of files saved with fromVersion, before anything is read.
     * The old file is backed up first.
     * <pre>{@code CONFIG.version(2).migrate(1, json -> json.add("hudScale", json.remove("scale"))); }</pre>
     */
    public SoloConfig migrate(int fromVersion, Consumer<JsonObject> step) {
        checkOpen(null);
        migrations.put(fromVersion, step);
        return this;
    }

    /**
     * For mods with their own storage: options go through their bind() getter/setter and saver runs
     * on save. Nothing is read from a file.
     */
    public SoloConfig saveWith(Runnable saver) {
        this.saver = Objects.requireNonNull(saver);
        return this;
    }

    public SoloConfig onSave(Runnable listener) {
        saveListeners.add(Objects.requireNonNull(listener));
        return this;
    }

    public SoloConfig onLoad(Runnable listener) {
        loadListeners.add(Objects.requireNonNull(listener));
        return this;
    }

    /**
     * Card in the right panel above the search, like a profile. While it's hovered, details is shown
     * in place of the description.
     */
    public SoloConfig card(Widget card, @Nullable Widget details) {
        this.card = card;
        this.cardDetails = details;
        return this;
    }

    /** Creates the tab on first call. */
    public Category category(String id) {
        for (Category category : categories) {
            if (category.id().equals(id)) return category;
        }
        checkOpen(null);
        Category category = new Category(id, this);
        categories.add(category);
        return category;
    }

    /** Adds to the first tab, for small configs without tabs. */
    @Override
    public <E extends Entry<?>> E add(E entry) {
        Category general = categories.stream().filter(c -> c.id().equals(DEFAULT_CATEGORY)).findFirst()
                .orElseGet(() -> {
                    checkOpen(entry);
                    Category created = new Category(DEFAULT_CATEGORY, this);
                    categories.addFirst(created);
                    return created;
                });
        return general.add(entry);
    }

    public String id() {
        return id;
    }

    public Component title() {
        if (title != null) return title;
        String fallback = Platform.modName(id).orElse(Lang.humanize(id));
        return Lang.text(id + ".config.title", fallback);
    }

    public Theme theme() {
        return LibSettings.themeFor(theme.get());
    }

    public List<Category> categories() {
        return Collections.unmodifiableList(categories);
    }

    public List<Entry<?>> entries() {
        return categories.stream().flatMap(Category::entries).toList();
    }

    public List<AbstractOption<?, ?>> options() {
        List<AbstractOption<?, ?>> options = new ArrayList<>();
        for (Entry<?> entry : entries()) {
            if (entry instanceof AbstractOption<?, ?> option) options.add(option);
        }
        return options;
    }

    public @Nullable AbstractOption<?, ?> option(String id) {
        for (AbstractOption<?, ?> option : options()) {
            if (option.id().equals(id)) return option;
        }
        return null;
    }

    public @Nullable Path file() {
        return saver != null ? null : Platform.configDir().resolve(fileName);
    }

    public @Nullable Widget card() {
        return card;
    }

    public @Nullable Widget cardDetails() {
        return cardDetails;
    }

    /** Only needed to load at a specific time, values load on first use anyway. */
    public SoloConfig load() {
        ensureLoaded();
        return this;
    }

    /**
     * Re-reads the file, for example after it was edited by hand. Changed values run their
     * listeners.
     */
    public void reload() {
        synchronized (this) {
            if (!loaded) {
                ensureLoaded();
                return;
            }
        }
        ConfigFile.reload(this);
        runAll(loadListeners);
    }

    /** Usually not needed, saving happens on its own. */
    public void save() {
        ensureLoaded();
        dirty = false;
        if (saver != null) {
            runAll(List.of(saver));
        } else {
            ConfigFile.write(this);
        }
        runAll(saveListeners);
    }

    private void runAll(List<Runnable> listeners) {
        for (Runnable listener : listeners) {
            try {
                listener.run();
            } catch (RuntimeException e) {
                LOGGER.error("A load or save listener of config '{}' failed", id, e);
            }
        }
    }

    public void open() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(screen(minecraft.gui.screen()));
    }

    public Screen screen(@Nullable Screen parent) {
        ensureLoaded();
        return new ConfigScreen(this, parent);
    }

    @ApiStatus.Internal
    public void ensureLoaded() {
        if (loaded) return;
        synchronized (this) {
            // a setter binding can read values while we're loading, don't load twice
            if (loaded || loading) return;
            Registry.checkFile(this);
            loading = true;
            try {
                if (categories.isEmpty()) categories.add(new Category(DEFAULT_CATEGORY, this));
                if (saver == null) ConfigFile.read(this);
            } finally {
                loading = false;
                loaded = true;
            }
        }
        runAll(loadListeners);
    }

    @ApiStatus.Internal
    public boolean isLoaded() {
        return loaded;
    }

    void checkOpen(@Nullable Entry<?> entry) {
        if (loaded && !loading) {
            String what = entry == null ? "Tabs and groups" : "Entry '" + entry.id() + "'";
            throw new IllegalStateException(what + " must be created before config '" + id + "' is first used. "
                    + "Declare all options before reading any value, e.g. as static fields of one class.");
        }
        if (entry != null) {
            for (Entry<?> existing : entries()) {
                if (existing.id().equals(entry.id())) {
                    throw new IllegalStateException("Config '" + id + "' already has an entry with id '" + entry.id() + "'");
                }
            }
            if (entry.id().equals(ConfigFile.VERSION_KEY)) {
                throw new IllegalArgumentException("'" + ConfigFile.VERSION_KEY + "' is reserved for the file format version");
            }
        }
    }

    /** Writes at the end of the tick so lots of changes only write once. */
    void markDirty() {
        if (dirty) return;
        dirty = true;
        Registry.scheduleSave(this);
    }

    @ApiStatus.Internal
    public boolean isDirty() {
        return dirty;
    }

    void recordEdit(AbstractOption<?, ?> option, Object oldValue, Object newValue) {
        if (session != null) session.record(option, oldValue, newValue);
    }

    @ApiStatus.Internal
    public String fileName() {
        return fileName;
    }

    @ApiStatus.Internal
    public @Nullable String legacyFileName() {
        return legacyFile;
    }

    @ApiStatus.Internal
    public int version() {
        return version;
    }

    @ApiStatus.Internal
    public Map<Integer, Consumer<JsonObject>> migrations() {
        return Collections.unmodifiableMap(migrations);
    }

    @ApiStatus.Internal
    public boolean usesOwnStorage() {
        return saver != null;
    }

    @ApiStatus.Internal
    public @Nullable EditSession session() {
        return session;
    }

    @ApiStatus.Internal
    public void setSession(@Nullable EditSession session) {
        this.session = session;
    }

    @Override
    public String toString() {
        return "SoloConfig[" + id + "]";
    }
}
