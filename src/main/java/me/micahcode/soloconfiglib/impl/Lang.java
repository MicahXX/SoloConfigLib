package me.micahcode.soloconfiglib.impl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.micahcode.soloconfiglib.api.SoloConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Missing keys fall back to the id in words. In dev the missing keys get logged as en_us.json lines. */
@ApiStatus.Internal
public final class Lang {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final boolean DEV = FabricLoader.getInstance().isDevelopmentEnvironment();
    private static final Map<String, String> MISSING = new LinkedHashMap<>();
    private static int reported;

    private Lang() {
    }

    public static Component text(String key, String fallback) {
        if (DEV && !Language.getInstance().has(key)) {
            synchronized (MISSING) {
                MISSING.putIfAbsent(key, fallback);
            }
        }
        return Component.translatableWithFallback(key, fallback);
    }

    public static Component optional(String key) {
        return Language.getInstance().has(key) ? Component.translatable(key) : null;
    }

    public static void reportMissing() {
        if (!DEV) return;
        Map<String, String> fresh = new LinkedHashMap<>();
        synchronized (MISSING) {
            int index = 0;
            for (Map.Entry<String, String> entry : MISSING.entrySet()) {
                if (index++ >= reported) fresh.put(entry.getKey(), entry.getValue());
            }
            reported = MISSING.size();
        }
        if (fresh.isEmpty()) return;
        String json = GSON.toJson(fresh);
        SoloConfig.LOGGER.info("[SoloConfigLib] {} config texts have no translation yet; they use these fallbacks. "
                + "Paste into assets/<modid>/lang/en_us.json to change them:\n{}", fresh.size(), json.substring(1, json.length() - 1).stripTrailing());
    }

    /**
     * showInChat, show_in_chat and SHOW-IN-CHAT all become "Show in chat". Capital runs like HUD
     * stay together.
     */
    public static String humanize(String id) {
        StringBuilder words = new StringBuilder();
        int length = id.length();
        for (int i = 0; i < length; i++) {
            char c = id.charAt(i);
            if (c == '_' || c == '-' || c == '.' || c == ' ') {
                if (!words.isEmpty() && words.charAt(words.length() - 1) != ' ') words.append(' ');
                continue;
            }
            boolean upper = Character.isUpperCase(c);
            if (upper && i > 0 && !words.isEmpty() && words.charAt(words.length() - 1) != ' ') {
                char before = id.charAt(i - 1);
                boolean nextLower = i + 1 < length && Character.isLowerCase(id.charAt(i + 1));
                if (Character.isLowerCase(before) || Character.isDigit(before) || (Character.isUpperCase(before) && nextLower)) {
                    words.append(' ');
                }
            }
            words.append(c);
        }
        String[] parts = words.toString().strip().split(" ");
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;
            boolean acronym = part.length() > 1 && part.length() <= 4 && part.equals(part.toUpperCase(Locale.ROOT))
                    && !id.equals(id.toUpperCase(Locale.ROOT));
            String word = acronym ? part : part.toLowerCase(Locale.ROOT);
            if (!result.isEmpty()) result.append(' ');
            result.append(result.isEmpty() ? Character.toUpperCase(word.charAt(0)) + word.substring(1) : word);
        }
        return result.toString();
    }
}
