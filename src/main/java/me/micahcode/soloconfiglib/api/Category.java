package me.micahcode.soloconfiglib.api;

import me.micahcode.soloconfiglib.impl.Lang;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * A tab in the bar at the top. The name comes from {@code <modid>.config.category.<id>}, entries added
 * to the category directly go into an untitled group at the top.
 */
public final class Category implements EntryContainer {
    private final String id;
    private final SoloConfig config;
    private final List<Group> groups = new ArrayList<>();
    private Component name;

    Category(String id, SoloConfig config) {
        this.id = id;
        this.config = config;
    }

    /** Creates the group on first call. */
    public Group group(String id) {
        for (Group group : groups) {
            if (!group.isUntitled() && group.id().equals(id)) return group;
        }
        config.checkOpen(null);
        Group group = new Group(id, this, false);
        groups.add(group);
        return group;
    }

    @Override
    public <E extends Entry<?>> E add(E entry) {
        return untitled().add(entry);
    }

    public Category name(String name) {
        this.name = Component.literal(name);
        return this;
    }

    public Category name(Component name) {
        this.name = name;
        return this;
    }

    public String id() {
        return id;
    }

    public SoloConfig config() {
        return config;
    }

    public Component name() {
        if (name != null) return name;
        return Lang.text(config.id() + ".config.category." + id, Lang.humanize(id));
    }

    public List<Group> groups() {
        return Collections.unmodifiableList(groups);
    }

    public Stream<Entry<?>> entries() {
        return groups.stream().flatMap(group -> group.entries().stream());
    }

    private Group untitled() {
        if (!groups.isEmpty() && groups.getFirst().isUntitled()) return groups.getFirst();
        config.checkOpen(null);
        Group group = new Group("general", this, true);
        groups.addFirst(group);
        return group;
    }
}
