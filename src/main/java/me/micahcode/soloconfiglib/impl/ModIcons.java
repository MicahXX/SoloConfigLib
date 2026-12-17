package me.micahcode.soloconfiglib.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Mod icons under {@code assets/} are already game resources, others aren't shown. */
@ApiStatus.Internal
public final class ModIcons {
    private static final Map<String, Optional<Identifier>> CACHE = new HashMap<>();

    private ModIcons() {
    }

    public static @Nullable Identifier icon(String modId) {
        return CACHE.computeIfAbsent(modId, ModIcons::find).orElse(null);
    }

    private static Optional<Identifier> find(String modId) {
        Optional<String> path = Platform.modIconPath(modId);
        if (path.isEmpty()) return Optional.empty();
        String file = path.get().replace('\\', '/');
        while (file.startsWith("/")) file = file.substring(1);
        if (!file.startsWith("assets/")) return Optional.empty();
        int slash = file.indexOf('/', "assets/".length());
        if (slash < 0) return Optional.empty();
        Identifier id = Identifier.tryBuild(file.substring("assets/".length(), slash), file.substring(slash + 1));
        if (id == null) return Optional.empty();
        try {
            return Minecraft.getInstance().getResourceManager().getResource(id).map(resource -> id);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
