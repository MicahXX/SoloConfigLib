package me.micahcode.soloconfiglib.impl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.mojang.serialization.DataResult;
import me.micahcode.soloconfiglib.api.AbstractOption;
import me.micahcode.soloconfiglib.api.Category;
import me.micahcode.soloconfiglib.api.Entry;
import me.micahcode.soloconfiglib.api.Group;
import me.micahcode.soloconfiglib.api.SoloConfig;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * JSON5-ish file with comments above each value. A bad value falls back to its default, an
 * unreadable file is moved to <name>.broken-<time>, and writes go through a temp file.
 */
@ApiStatus.Internal
public final class ConfigFile {
    public static final String VERSION_KEY = "version";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final int COMMENT_WIDTH = 96;

    private ConfigFile() {
    }

    public static void read(SoloConfig config) {
        Path file = Objects.requireNonNull(config.file());
        JsonObject root = null;
        boolean rewrite = false;
        try {
            if (Files.exists(file)) {
                root = parse(Files.readString(file, StandardCharsets.UTF_8));
            } else {
                root = readLegacy(config);
                rewrite = true;
            }
        } catch (IOException | RuntimeException e) {
            keepBroken(config, file, e);
            rewrite = true;
        }
        if (root != null) {
            rewrite |= migrate(config, file, root);
            rewrite |= apply(config, root, false);
        }
        if (rewrite) write(config);
    }

    /** Changed values go through set() so listeners run. */
    public static void reload(SoloConfig config) {
        Path file = config.file();
        if (file == null || !Files.exists(file)) return;
        try {
            JsonObject root = parse(Files.readString(file, StandardCharsets.UTF_8));
            migrate(config, file, root);
            apply(config, root, true);
        } catch (IOException | RuntimeException e) {
            SoloConfig.LOGGER.warn("Could not reload {}, keeping the current settings", file, e);
        }
    }

    public static void write(SoloConfig config) {
        Path file = config.file();
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, render(config), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (FileSystemException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            SoloConfig.LOGGER.error("Could not save {}", file, e);
            Toasts.queue(Component.translatable("soloconfiglib.toast.saveFailed.title", config.title()),
                    Component.translatable("soloconfiglib.toast.saveFailed", file.getFileName().toString()));
        }
    }

    static JsonObject parse(String text) {
        JsonReader reader = new JsonReader(new StringReader(dropTrailingCommas(dropComments(text))));
        reader.setStrictness(Strictness.LENIENT);
        JsonElement element = JsonParser.parseReader(reader);
        if (!element.isJsonObject()) throw new IllegalStateException("The file does not hold a JSON object");
        return element.getAsJsonObject();
    }

    private static JsonObject readLegacy(SoloConfig config) throws IOException {
        String legacy = config.legacyFileName();
        if (legacy == null) return null;
        Path old = Platform.configDir().resolve(legacy);
        if (!Files.exists(old)) return null;
        JsonObject root = parse(Files.readString(old, StandardCharsets.UTF_8));
        // imported files start at version 0
        if (!root.has(VERSION_KEY)) root.addProperty(VERSION_KEY, 0);
        SoloConfig.LOGGER.info("Imported {} settings from {}", config.id(), old);
        return root;
    }

    private static boolean migrate(SoloConfig config, Path file, JsonObject root) {
        int fileVersion = fileVersion(root, config.version());
        if (fileVersion > config.version()) {
            SoloConfig.LOGGER.warn("{} was saved by a newer version of {} (format {} > {}); reading what fits",
                    file.getFileName(), config.id(), fileVersion, config.version());
            backup(file, ".v" + fileVersion + ".bak");
            return false;
        }
        if (fileVersion == config.version()) return false;
        backup(file, ".v" + fileVersion + ".bak");
        for (Map.Entry<Integer, Consumer<JsonObject>> step : config.migrations().entrySet()) {
            if (step.getKey() < fileVersion || step.getKey() >= config.version()) continue;
            try {
                step.getValue().accept(root);
            } catch (RuntimeException e) {
                SoloConfig.LOGGER.error("Migration of {} from version {} failed; values it would change use defaults",
                        config.id(), step.getKey(), e);
            }
        }
        SoloConfig.LOGGER.info("Upgraded {} from format {} to {}", file.getFileName(), fileVersion, config.version());
        return true;
    }

    private static int fileVersion(JsonObject root, int fallback) {
        JsonElement version = root.get(VERSION_KEY);
        if (version == null || !version.isJsonPrimitive()) return fallback;
        try {
            return version.getAsInt();
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Values that don't fit fall back to the default. Returns true if the file should be rewritten. */
    private static boolean apply(SoloConfig config, JsonObject root, boolean asChange) {
        boolean incomplete = false;
        for (AbstractOption<?, ?> option : config.options()) {
            if (!option.isStored()) continue;
            JsonElement json = root.get(option.id());
            for (String alias : option.aliasIds()) {
                if (json == null) json = root.get(alias);
            }
            if (json == null) {
                incomplete = true;
                if (asChange) resetToDefault(option);
                continue;
            }
            incomplete |= !applyOne(config, option, json, asChange);
        }
        return incomplete;
    }

    private static <T> void resetToDefault(AbstractOption<T, ?> option) {
        option.set(option.defaultValue());
    }

    private static <T> boolean applyOne(SoloConfig config, AbstractOption<T, ?> option, JsonElement json, boolean asChange) {
        DataResult<T> result;
        try {
            result = option.decode(json);
        } catch (RuntimeException e) {
            result = DataResult.error(e::toString);
        }
        if (result.result().isEmpty()) {
            String error = result.error().map(e -> e.message()).orElse("unknown");
            SoloConfig.LOGGER.warn("Setting '{}' in {} has an invalid value ({}): {}; using the default",
                    option.id(), config.fileName(), json, error);
            return false;
        }
        T value = result.result().get();
        if (asChange) option.set(value);
        else option.loadValue(value);
        return true;
    }

    /** Keeps the broken file so the player's settings aren't silently lost. */
    private static void keepBroken(SoloConfig config, Path file, Exception error) {
        Path kept = backup(file, ".broken-" + LocalDateTime.now().format(STAMP));
        SoloConfig.LOGGER.error("Could not read {}; using defaults. The old file was kept as {}", file, kept, error);
        if (kept != null) {
            Toasts.queue(Component.translatable("soloconfiglib.toast.broken.title", config.title()),
                    Component.translatable("soloconfiglib.toast.broken", kept.getFileName().toString()));
        }
    }

    private static Path backup(Path file, String suffix) {
        if (!Files.exists(file)) return null;
        Path target = file.resolveSibling(file.getFileName() + suffix);
        try {
            Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException e) {
            SoloConfig.LOGGER.error("Could not back up {}", file, e);
            return null;
        }
    }

    private static String render(SoloConfig config) {
        StringBuilder out = new StringBuilder();
        out.append("// ").append(config.title().getString()).append(" settings, saved by SoloConfigLib.\n");
        out.append("// Lines starting with // are notes. Delete a line to get its default back.\n");
        out.append("{\n");
        out.append("  \"").append(VERSION_KEY).append("\": ").append(config.version());
        String section = null;
        for (Category category : config.categories()) {
            for (Group group : category.groups()) {
                for (Entry<?> entry : group.entries()) {
                    if (!(entry instanceof AbstractOption<?, ?> option) || !option.isStored()) continue;
                    String here = group.isUntitled() ? category.name().getString()
                            : category.name().getString() + " / " + group.name().getString();
                    out.append(",\n");
                    if (!here.equals(section)) {
                        section = here;
                        out.append("\n  // ---- ").append(here).append(" ----\n");
                    }
                    out.append('\n');
                    writeOption(out, option);
                }
            }
        }
        out.append("\n}\n");
        return out.toString();
    }

    private static <T> void writeOption(StringBuilder out, AbstractOption<T, ?> option) {
        List<String> notes = new ArrayList<>();
        Component description = option.description();
        if (description != null) notes.addAll(wrap(description.getString()));
        notes.addAll(option.fileComments());
        notes.add("Default: " + compact(option.encode(option.defaultValue())));
        if (option.isRestartRequired()) notes.add("Takes effect after restarting the game.");
        for (String note : notes) out.append("  // ").append(note).append('\n');
        String value = GSON.toJson(option.encodeSaved()).replace("\n", "\n  ");
        out.append("  ").append(GSON.toJson(new JsonPrimitive(option.id()))).append(": ").append(value);
    }

    private static String compact(JsonElement json) {
        return json.toString();
    }

    private static List<String> wrap(String text) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                if (!line.isEmpty() && line.length() + 1 + word.length() > COMMENT_WIDTH) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
            lines.add(line.toString());
        }
        return lines;
    }

    static String dropComments(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int length = text.length();
        int i = 0;
        while (i < length) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                i = copyString(text, i, out);
            } else if (c == '/' && i + 1 < length && text.charAt(i + 1) == '/') {
                while (i < length && text.charAt(i) != '\n') i++;
            } else if (c == '/' && i + 1 < length && text.charAt(i + 1) == '*') {
                int end = text.indexOf("*/", i + 2);
                i = end < 0 ? length : end + 2;
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    static String dropTrailingCommas(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int length = text.length();
        int i = 0;
        while (i < length) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                i = copyString(text, i, out);
                continue;
            }
            if (c == ',') {
                int next = i + 1;
                while (next < length && Character.isWhitespace(text.charAt(next))) next++;
                if (next < length && (text.charAt(next) == '}' || text.charAt(next) == ']')) {
                    i++;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static int copyString(String text, int start, StringBuilder out) {
        char quote = text.charAt(start);
        out.append(quote);
        int i = start + 1;
        while (i < text.length()) {
            char c = text.charAt(i++);
            out.append(c);
            if (c == '\\' && i < text.length()) {
                out.append(text.charAt(i++));
            } else if (c == quote) {
                break;
            }
        }
        return i;
    }
}
