// src/client/java/com/toolskins/client/config/SkinConfig.java
package com.toolskins.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.toolskins.client.skin.Material;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** config/toolskins.json: профили, переключатели и положение рук. */
public final class SkinConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("toolskins");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("toolskins.json");

    public static boolean animations = true;
    public static boolean particles = true;
    public static boolean sounds = true;
    public static GlintMode glint = GlintMode.AUTO;
    public static final HandTransform MAIN_HAND = new HandTransform();
    public static final HandTransform OFF_HAND = new HandTransform();

    private static final Map<String, SoundMode> SKIN_SOUNDS = new HashMap<>();
    private static final Map<String, ParticleMode> SKIN_PARTICLES = new HashMap<>();

    private SkinConfig() {
    }

    public static SoundMode soundMode(String id) {
        SoundMode mode = SKIN_SOUNDS.get(id);
        return mode == null ? SoundMode.AUTO : mode;
    }

    public static ParticleMode particleMode(String id) {
        ParticleMode mode = SKIN_PARTICLES.get(id);
        return mode == null ? ParticleMode.AUTO : mode;
    }

    public static void cycleSound(String id) {
        SKIN_SOUNDS.put(id, soundMode(id).next());
    }

    public static void cycleParticle(String id) {
        SKIN_PARTICLES.put(id, particleMode(id).next());
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root != null) {
                read(root);
            }
        } catch (IOException | JsonParseException | IllegalStateException | NumberFormatException e) {
            LOGGER.warn("Не удалось прочитать {}, использую настройки по умолчанию", PATH, e);
        }
    }

    private static void read(JsonObject root) {
        if (root.has("stats")) Stats.read(root.getAsJsonObject("stats"));
        animations = flag(root, "animations");
        particles = flag(root, "particles");
        sounds = flag(root, "sounds");
        if (root.has("glint")) {
            for (GlintMode mode : GlintMode.values()) {
                if (mode.name().equalsIgnoreCase(root.get("glint").getAsString())) {
                    glint = mode;
                }
            }
        }

        readModes(root, "skinSounds", SoundMode.class, SKIN_SOUNDS);
        readModes(root, "skinParticles", ParticleMode.class, SKIN_PARTICLES);

        if (!root.has("profiles")) {
            // Конфиг 1.0 / 2.0: {"pickaxe": 3, ...} -> профиль 1, все тиры.
            for (ToolCategory category : ToolCategory.VALUES) {
                if (root.has(category.id())) {
                    SkinManager.bind(0, category, Material.ALL, root.get(category.id()).getAsInt());
                }
            }
            return;
        }

        int profile = 0;
        for (JsonElement element : root.getAsJsonArray("profiles")) {
            if (profile >= SkinManager.PROFILE_COUNT) {
                break;
            }
            JsonObject categories = element.getAsJsonObject();
            for (ToolCategory category : ToolCategory.VALUES) {
                if (!categories.has(category.id())) {
                    continue;
                }
                JsonObject materials = categories.getAsJsonObject(category.id());
                for (Material material : Material.VALUES) {
                    if (materials.has(material.id())) {
                        SkinManager.bind(profile, category, material, materials.get(material.id()).getAsInt());
                    }
                }
            }
            profile++;
        }
        if (root.has("activeProfile")) {
            SkinManager.setActiveProfile(root.get("activeProfile").getAsInt());
        }
        if (root.has("hands")) {
            JsonObject hands = root.getAsJsonObject("hands");
            readHand(hands, "main", MAIN_HAND);
            readHand(hands, "off", OFF_HAND);
        }
    }

    private static <E extends Enum<E>> void readModes(JsonObject root, String key, Class<E> type, Map<String, E> out) {
        if (!root.has(key)) return;
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject(key).entrySet()) {
            for (E mode : type.getEnumConstants()) {
                if (mode.name().equalsIgnoreCase(e.getValue().getAsString())) out.put(e.getKey(), mode);
            }
        }
    }

    private static <E extends Enum<E>> JsonObject writeModes(Map<String, E> modes) {
        JsonObject json = new JsonObject();
        for (Map.Entry<String, E> e : modes.entrySet()) json.addProperty(e.getKey(), e.getValue().name());
        return json;
    }

    private static boolean flag(JsonObject root, String key) {
        return !root.has(key) || root.get(key).getAsBoolean();
    }

    private static void readHand(JsonObject hands, String key, HandTransform hand) {
        if (!hands.has(key)) {
            return;
        }
        JsonObject json = hands.getAsJsonObject(key);
        hand.set(number(json, "scale", 1), number(json, "x", 0), number(json, "y", 0),
                number(json, "z", 0), number(json, "rotation", 0));
    }

    private static float number(JsonObject json, String key, float fallback) {
        return json.has(key) ? json.get(key).getAsFloat() : fallback;
    }

    private static JsonObject writeHand(HandTransform hand) {
        JsonObject json = new JsonObject();
        json.addProperty("scale", hand.scale);
        json.addProperty("x", hand.x);
        json.addProperty("y", hand.y);
        json.addProperty("z", hand.z);
        json.addProperty("rotation", hand.rotation);
        return json;
    }

    public static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 3);
        root.addProperty("activeProfile", SkinManager.activeProfile());
        JsonArray profiles = new JsonArray();
        for (int profile = 0; profile < SkinManager.PROFILE_COUNT; profile++) {
            JsonObject categories = new JsonObject();
            for (ToolCategory category : ToolCategory.VALUES) {
                JsonObject materials = new JsonObject();
                for (Material material : Material.VALUES) {
                    int value = SkinManager.binding(profile, category, material);
                    if (value != SkinManager.INHERIT) {
                        materials.addProperty(material.id(), value);
                    }
                }
                categories.add(category.id(), materials);
            }
            profiles.add(categories);
        }
        root.add("profiles", profiles);
        root.addProperty("animations", animations);
        root.addProperty("particles", particles);
        root.addProperty("sounds", sounds);
        root.addProperty("glint", glint.name().toLowerCase(java.util.Locale.ROOT));
        JsonObject hands = new JsonObject();
        hands.add("main", writeHand(MAIN_HAND));
        hands.add("off", writeHand(OFF_HAND));
        root.add("hands", hands);
        root.add("skinSounds", writeModes(SKIN_SOUNDS));
        root.add("skinParticles", writeModes(SKIN_PARTICLES));
        root.add("stats", Stats.write());

        try {
            Files.createDirectories(PATH.getParent());
            Path temp = PATH.resolveSibling("toolskins.json.tmp");
            Files.writeString(temp, GSON.toJson(root), StandardCharsets.UTF_8);
            Files.move(temp, PATH, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("Не удалось сохранить {}", PATH, e);
        }
    }
}
