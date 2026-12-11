package com.fzbetools.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;
import java.util.regex.Pattern;

/** Loads the user-editable ammunition recognition database from config/fzbetools/ammo. */
public final class AmmoConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = FMLPaths.CONFIGDIR.get().resolve("fzbetools").resolve("ammo");
    private static volatile boolean loaded;
    private static boolean autoNumericCalibers = true;
    // Matches a complete normalized caliber such as 127x55, 545x39 or 9x19.
    private static final Pattern NUMERIC_CALIBER = Pattern.compile("[0-9]{1,3}x[0-9]{2,3}");
    private static List<CaliberRule> calibers = List.of();
    private static List<String> removablePrefixes = List.of("ammo", "bullet", "cartridge");
    private static Map<String, String> bulletTypeAliases = defaultBulletTypes();

    private AmmoConfigManager() {}

    public record CaliberRule(String id, Set<String> aliases) {}
    public record Match(String caliberId, String bulletType) {}

    private static Map<String, String> defaultBulletTypes() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("ap", "ap");
        map.put("armor_piercing", "ap");
        map.put("fmj", "fmj");
        map.put("hp", "hp");
        map.put("hollow_point", "hp");
        map.put("tracer", "tracer");
        map.put("incendiary", "incendiary");
        return map;
    }

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        try {
            Files.createDirectories(ROOT.resolve("calibers"));
            createExampleFiles();
            loadRecognition();
            loadCalibers();
            loaded = true;
        } catch (Exception e) {
            System.err.println("[FzbeTools] Failed to load ammo configs: " + e.getMessage());
            e.printStackTrace();
            // Fail closed: no heuristic fallback and no accidental conversions.
            calibers = List.of();
            loaded = true;
        }
    }

    private static void createExampleFiles() throws Exception {
        Path recognition = ROOT.resolve("recognition.json");
        if (!Files.exists(recognition)) {
            JsonObject json = new JsonObject();
            json.add("removable_prefixes", GSON.toJsonTree(List.of("ammo", "bullet", "cartridge")));
            JsonObject types = new JsonObject();
            types.add("ap", GSON.toJsonTree(List.of("ap", "armor_piercing")));
            types.add("fmj", GSON.toJsonTree(List.of("fmj")));
            types.add("hp", GSON.toJsonTree(List.of("hp", "hollow_point")));
            types.add("tracer", GSON.toJsonTree(List.of("tracer")));
            types.add("incendiary", GSON.toJsonTree(List.of("incendiary")));
            json.add("bullet_types", types);
            json.addProperty("auto_numeric_calibers", true);
            writeJson(recognition, json);
        }
        createCaliberExample("9x19", List.of("9x19", "9mm", "9mmparabellum", "9mmpara"));
        createCaliberExample("545x39", List.of("545x39", "54539", "5.45x39", "5_45x39", "5-45x39"));
        // 12.7x55: normalize punctuation variants to the same explicit caliber rule.
        createCaliberExample("127x55", List.of("127x55", "12.7x55", "12_7x55", "12-7x55", "12755"));
    }

    private static void createCaliberExample(String id, List<String> aliases) throws Exception {
        Path example = ROOT.resolve("calibers").resolve(id + ".json");
        if (Files.exists(example)) return;
        JsonObject json = new JsonObject();
        json.addProperty("caliber", id);
        json.add("aliases", GSON.toJsonTree(aliases));
        writeJson(example, json);
    }

    private static void loadRecognition() throws Exception {
        Path file = ROOT.resolve("recognition.json");
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (json.has("auto_numeric_calibers")) {
                autoNumericCalibers = json.get("auto_numeric_calibers").getAsBoolean();
            }
            if (json.has("removable_prefixes")) {
                List<String> prefixes = new ArrayList<>();
                json.getAsJsonArray("removable_prefixes").forEach(v -> prefixes.add(normalize(v.getAsString())));
                removablePrefixes = prefixes.stream().filter(s -> !s.isEmpty()).distinct()
                        .sorted(Comparator.comparingInt(String::length).reversed()).toList();
            }
            if (json.has("bullet_types")) {
                Map<String, String> aliases = new LinkedHashMap<>();
                for (var entry : json.getAsJsonObject("bullet_types").entrySet()) {
                    String canonical = normalize(entry.getKey());
                    if (canonical.isEmpty()) continue;
                    for (var alias : entry.getValue().getAsJsonArray()) {
                        String normalized = normalize(alias.getAsString());
                        if (!normalized.isEmpty()) aliases.put(normalized, canonical);
                    }
                }
                bulletTypeAliases = aliases;
            }
        }
    }

    private static void loadCalibers() throws Exception {
        List<CaliberRule> loadedRules = new ArrayList<>();
        Path directory = ROOT.resolve("calibers");
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    String id = normalize(json.get("caliber").getAsString());
                    if (id.isEmpty() || !json.has("aliases")) throw new IllegalArgumentException("missing caliber/aliases");
                    Set<String> aliases = new LinkedHashSet<>();
                    aliases.add(id);
                    json.getAsJsonArray("aliases").forEach(v -> {
                        String alias = normalize(v.getAsString());
                        if (!alias.isEmpty()) aliases.add(alias);
                    });
                    loadedRules.add(new CaliberRule(id, Collections.unmodifiableSet(aliases)));
                } catch (Exception e) {
                    System.err.println("[FzbeTools] Ignoring invalid ammo config " + file.getFileName() + ": " + e.getMessage());
                }
            }
        }
        // Ambiguous aliases are removed from every rule instead of choosing one arbitrarily.
        Map<String, Integer> counts = new HashMap<>();
        for (CaliberRule rule : loadedRules) for (String alias : rule.aliases()) counts.merge(alias, 1, Integer::sum);
        List<CaliberRule> safe = new ArrayList<>();
        for (CaliberRule rule : loadedRules) {
            Set<String> aliases = new LinkedHashSet<>(rule.aliases());
            aliases.removeIf(a -> counts.getOrDefault(a, 0) > 1);
            if (!aliases.isEmpty()) safe.add(new CaliberRule(rule.id(), Collections.unmodifiableSet(aliases)));
        }
        calibers = List.copyOf(safe);
    }

    public static boolean isAutoNumericCalibers() {
        ensureLoaded();
        return autoNumericCalibers;
    }

    /** Updates the GUI-controlled option and reloads the JSON-backed rules. */
    public static synchronized void setAutoNumericCalibers(boolean enabled) {
        ensureLoaded();
        Path file = ROOT.resolve("recognition.json");
        try {
            JsonObject json;
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    json = JsonParser.parseReader(reader).getAsJsonObject();
                }
            } else {
                json = new JsonObject();
            }
            json.addProperty("auto_numeric_calibers", enabled);
            writeJson(file, json);
            loaded = false;
            ensureLoaded();
        } catch (Exception e) {
            System.err.println("[FzbeTools] Failed to save ammo configuration: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static Match recognize(ResourceLocation ammoId) {
        ensureLoaded();
        if (ammoId == null) return null;
        String path = normalize(ammoId.getPath());
        for (String prefix : removablePrefixes) {
            if (path.startsWith(prefix) && path.length() > prefix.length()) {
                path = path.substring(prefix.length());
                break;
            }
        }

        String bulletType = "default";
        String matchedType = null;
        for (String alias : bulletTypeAliases.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
            if (path.endsWith(alias) && path.length() > alias.length()) {
                matchedType = alias;
                break;
            }
        }
        if (matchedType != null) {
            bulletType = bulletTypeAliases.get(matchedType);
            path = path.substring(0, path.length() - matchedType.length());
        }

        // Explicit JSON aliases take priority (for example, the ambiguous "9mm").
        for (CaliberRule rule : calibers) {
            if (rule.aliases().contains(path)) return new Match(rule.id(), bulletType);
        }

        // Automatically recognize conventional numeric caliber notation. The entire
        // remaining path must match; arbitrary prefixes/suffixes are never guessed away.
        if (autoNumericCalibers && NUMERIC_CALIBER.matcher(path).matches()) {
            return new Match(path, bulletType);
        }
        return null; // Strict mode: unknown prefix/suffix/extra text is not stripped.
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static void writeJson(Path path, JsonObject json) throws Exception {
        try (Writer writer = Files.newBufferedWriter(path)) { GSON.toJson(json, writer); }
    }
}
