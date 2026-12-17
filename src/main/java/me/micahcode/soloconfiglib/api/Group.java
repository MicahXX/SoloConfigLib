package me.micahcode.soloconfiglib.api;

import me.micahcode.soloconfiglib.impl.Lang;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Titled block of rows in a category, also listed in the sidebar.
 * The name comes from {@code <modid>.config.group.<id>}.
 */
public final class Group implements EntryContainer {
    private final String id;
    private final Category category;
    private final boolean untitled;
    private final List<Entry<?>> entries = new ArrayList<>();
    private Component name;
    private boolean collapsed;

    Group(String id, Category category, boolean untitled) {
        this.id = id;
        this.category = category;
        this.untitled = untitled;
    }

    @Override
    public <E extends Entry<?>> E add(E entry) {
        category.config().checkOpen(entry);
        ((Entry<?>) entry).attach(category.config(), category, this);
        entries.add(entry);
        return entry;
    }

    public Group name(String name) {
        this.name = Component.literal(name);
        return this;
    }

    public Group name(Component name) {
        this.name = name;
        return this;
    }

    public Group collapsed() {
        this.collapsed = true;
        return this;
    }

    public String id() {
        return id;
    }

    public Category category() {
        return category;
    }

    public Component name() {
        if (name != null) return name;
        return Lang.text(category.config().id() + ".config.group." + id, Lang.humanize(id));
    }

    public boolean isUntitled() {
        return untitled;
    }

    public boolean isCollapsedByDefault() {
        return collapsed;
    }

    public List<Entry<?>> entries() {
        return Collections.unmodifiableList(entries);
    }
}
