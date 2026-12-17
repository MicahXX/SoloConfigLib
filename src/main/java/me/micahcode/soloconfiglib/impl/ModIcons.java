package me.micahcode.soloconfiglib.impl;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Mod icons under {@code assets/} are already game resources, others aren't shown. Big ones are
 * shrunk once, since the GUI draws them without smoothing.
 */
@ApiStatus.Internal
public final class ModIcons {
    private static final Map<String, Optional<Identifier>> CACHE = new HashMap<>();
    private static final int MAX_SIZE = 64;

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
            if (Minecraft.getInstance().getResourceManager().getResource(id).isEmpty()) return Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.of(shrunk(modId, id));
    }

    private static Identifier shrunk(String modId, Identifier id) {
        Identifier target = Identifier.tryBuild("soloconfiglib", "mod_icon/" + modId);
        if (target == null) return id;
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(id); NativeImage source = NativeImage.read(in)) {
            int size = Math.max(source.getWidth(), source.getHeight());
            if (size <= MAX_SIZE) return id;
            NativeImage small = shrink(source, Math.max(1, source.getWidth() * MAX_SIZE / size),
                    Math.max(1, source.getHeight() * MAX_SIZE / size));
            var textures = Minecraft.getInstance().getTextureManager();
            //? if >=26.4 {
            textures.registerProvider(target, new net.minecraft.client.renderer.texture.ExternalTextureProvider(
                    net.minecraft.client.renderer.texture.TextureResources.from2dImage(target::toString, small)));
            //?} else {
            /*textures.register(target, new net.minecraft.client.renderer.texture.DynamicTexture(target::toString, small));
            *///?}
            return target;
        } catch (IOException | RuntimeException e) {
            return id;
        }
    }

    /** Averages each block of pixels, weighted by alpha so transparent pixels don't darken edges. */
    private static NativeImage shrink(NativeImage source, int width, int height) {
        NativeImage out = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            int y0 = y * source.getHeight() / height;
            int y1 = Math.max(y0 + 1, (y + 1) * source.getHeight() / height);
            for (int x = 0; x < width; x++) {
                int x0 = x * source.getWidth() / width;
                int x1 = Math.max(x0 + 1, (x + 1) * source.getWidth() / width);
                long alpha = 0, c0 = 0, c1 = 0, c2 = 0;
                for (int sy = y0; sy < y1; sy++) {
                    for (int sx = x0; sx < x1; sx++) {
                        int pixel = source.getPixel(sx, sy);
                        int a = pixel >>> 24;
                        alpha += a;
                        c0 += (long) ((pixel >> 16) & 0xFF) * a;
                        c1 += (long) ((pixel >> 8) & 0xFF) * a;
                        c2 += (long) (pixel & 0xFF) * a;
                    }
                }
                int count = (x1 - x0) * (y1 - y0);
                int pixel = alpha == 0 ? 0 : (int) (alpha / count) << 24
                        | (int) (c0 / alpha) << 16 | (int) (c1 / alpha) << 8 | (int) (c2 / alpha);
                out.setPixel(x, y, pixel);
            }
        }
        return out;
    }
}
