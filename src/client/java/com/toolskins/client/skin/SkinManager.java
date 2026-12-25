// src/client/java/com/toolskins/client/skin/SkinManager.java
package com.toolskins.client.skin;

import com.toolskins.client.ToolSkinsClient;
import java.util.Arrays;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public final class SkinManager {
    public static final int SKIN_COUNT = 25;
    public static final int PROFILE_COUNT = 3;
    /** Для конкретного материала: «взять то же, что у всех тиров». */
    public static final int INHERIT = -1;

    /** [категория][номер - 1] */
    private static final Skin[][] SKINS = new Skin[ToolCategory.VALUES.length][SKIN_COUNT];

    /** [профиль][категория][материал] = -1 (как у всех), 0 (обычный) или 1..25 */
    private static final int[][][] BINDINGS =
            new int[PROFILE_COUNT][ToolCategory.VALUES.length][Material.VALUES.length];

    private static int activeProfile;

    static {
        for (ToolCategory category : ToolCategory.VALUES) {
            SkinCatalog.Entry[] entries = SkinCatalog.of(category);
            for (int i = 0; i < SKIN_COUNT; i++) {
                int number = i + 1;
                String id = category.id() + "_" + (number < 10 ? "0" : "") + number;
                SkinCatalog.Entry entry = entries[i];
                SKINS[category.ordinal()][i] = new Skin(number,
                        Identifier.of(ToolSkinsClient.MOD_ID, id),
                        entry.swing(), entry.strength(), entry.particle(),
                        Rarity.of(category, number), spins(category, number));
            }
        }
        for (int[][] profile : BINDINGS) {
            for (int[] materials : profile) {
                Arrays.fill(materials, INHERIT);
                materials[Material.ALL.ordinal()] = 0;
            }
        }
    }

    private SkinManager() {
    }

    /** Буры (кирки 1-4) и бензопилы (топоры 12-13). */
    private static boolean spins(ToolCategory category, int number) {
        return category == ToolCategory.PICKAXE && number <= 4
                || category == ToolCategory.AXE && (number == 12 || number == 13);
    }

    /** number: 1..25 */
    public static Skin skin(ToolCategory category, int number) {
        return SKINS[category.ordinal()][number - 1];
    }

    public static int activeProfile() {
        return activeProfile;
    }

    public static void setActiveProfile(int profile) {
        activeProfile = Math.max(0, Math.min(PROFILE_COUNT - 1, profile));
    }

    public static int binding(int profile, ToolCategory category, Material material) {
        return BINDINGS[profile][category.ordinal()][material.ordinal()];
    }

    public static void bind(int profile, ToolCategory category, Material material, int value) {
        if (value > SKIN_COUNT || value < INHERIT) {
            return;
        }
        if (material == Material.ALL && value == INHERIT) {
            value = 0;
        }
        BINDINGS[profile][category.ordinal()][material.ordinal()] = value;
    }

    public static void bind(ToolCategory category, Material material, int value) {
        bind(activeProfile, category, material, value);
    }

    /** Что реально видно у этого материала: 0..25. */
    public static int effective(ToolCategory category, Material material) {
        int[] materials = BINDINGS[activeProfile][category.ordinal()];
        int value = materials[material.ordinal()];
        return value == INHERIT ? materials[Material.ALL.ordinal()] : value;
    }

    /**
     * Скин, который сейчас виден на этом стеке, или null. Без аллокаций.
     * Сам ItemStack не меняется.
     */
    public static Skin activeSkin(ItemStack stack) {
        Item item = stack.getItem();
        ToolCategory category = ToolCategory.of(item);
        if (category == null) {
            return null;
        }
        int number = effective(category, ToolCategory.materialOf(item));
        if (number <= 0) {
            return null;
        }
        Identifier model = stack.get(DataComponentTypes.ITEM_MODEL);
        // Кастомные предметы серверов (свой item_model / custom_model_data) не трогаем.
        // Это же условие защищает превью в меню: у них уже своя модель.
        if (model == null || !model.equals(item.getComponents().get(DataComponentTypes.ITEM_MODEL))
                || stack.contains(DataComponentTypes.CUSTOM_MODEL_DATA)) {
            return null;
        }
        return skin(category, number);
    }
}
