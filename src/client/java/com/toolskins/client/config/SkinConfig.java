// src/client/java/com/toolskins/client/config/SkinConfig.java
package com.toolskins.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** config/toolskins.json, например: {"pickaxe": 3, "sword": 17}. 0 = стандартный. */
public final class SkinConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("toolskins");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("toolskins.json");

    private SkinConfig() {
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null) {
                return;
            }
            for (ToolCategory category : ToolCategory.VALUES) {
                JsonElement value = root.get(category.id());
                if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                    SkinManager.select(category, value.getAsInt());
                }
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Не удалось прочитать {}, использую стандартные скины", PATH, e);
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (ToolCategory category : ToolCategory.VALUES) {
            root.addProperty(category.id(), SkinManager.selectedNumber(category));
        }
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
