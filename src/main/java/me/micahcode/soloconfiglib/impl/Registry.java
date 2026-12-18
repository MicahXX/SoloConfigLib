package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.SoloConfig;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@ApiStatus.Internal
public final class Registry {
    private static final List<SoloConfig> CONFIGS = Collections.synchronizedList(new ArrayList<>());
    private static final Set<SoloConfig> DIRTY = Collections.synchronizedSet(new LinkedHashSet<>());

    private Registry() {
    }

    public static void register(SoloConfig config) {
        CONFIGS.add(config);
        Platform.offerScreen(config);
    }

    /** Checked on load, so a second config has had the chance to pick its own fileName. */
    public static void checkFile(SoloConfig config) {
        if (config.usesOwnStorage()) return;
        for (SoloConfig other : all()) {
            if (other != config && !other.usesOwnStorage() && other.fileName().equals(config.fileName())) {
                throw new IllegalStateException("Two configs save to " + config.fileName() + "; create '" + config.id()
                        + "' once and keep it in a static field, or give the second one its own fileName");
            }
        }
    }

    public static List<SoloConfig> all() {
        synchronized (CONFIGS) {
            return List.copyOf(CONFIGS);
        }
    }

    public static Map<String, SoloConfig> byMod() {
        Map<String, SoloConfig> result = new LinkedHashMap<>();
        for (SoloConfig config : all()) result.putIfAbsent(config.id(), config);
        return result;
    }

    public static void scheduleSave(SoloConfig config) {
        DIRTY.add(config);
    }

    public static void flush() {
        List<SoloConfig> pending;
        synchronized (DIRTY) {
            if (DIRTY.isEmpty()) return;
            pending = List.copyOf(DIRTY);
            DIRTY.clear();
        }
        for (SoloConfig config : pending) {
            if (config.isDirty()) config.save();
        }
    }
}
