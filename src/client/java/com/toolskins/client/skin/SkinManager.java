// src/client/java/com/toolskins/client/skin/SkinManager.java
package com.toolskins.client.skin;

import com.toolskins.client.ToolSkinsClient;
import java.util.EnumMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public final class SkinManager {
    public static final int SKIN_COUNT = 25;

    /** [категория][номер - 1] */
    private static final Skin[][] SKINS = new Skin[ToolCategory.VALUES.length][SKIN_COUNT];

    /** Выбранные скины. Нет ключа = стандартный вид. */
    private static final EnumMap<ToolCategory, Skin> SELECTED = new EnumMap<>(ToolCategory.class);

    static {
        for (ToolCategory category : ToolCategory.VALUES) {
            SkinCatalog.Entry[] entries = SkinCatalog.of(category);
            for (int i = 0; i < SKIN_COUNT; i++) {
                String number = (i < 9 ? "0" : "") + (i + 1);
                SkinCatalog.Entry entry = entries[i];
                SKINS[category.ordinal()][i] = new Skin(i + 1,
                        Identifier.of(ToolSkinsClient.MOD_ID, category.id() + "_" + number),
                        entry.swing(), entry.strength(), entry.particle());
            }
        }
    }

    private SkinManager() {
    }

    /** number: 1..25 */
    public static Skin skin(ToolCategory category, int number) {
        return SKINS[category.ordinal()][number - 1];
    }

    public static Skin selected(ToolCategory category) {
        return SELECTED.get(category);
    }

    /** 0 = стандартный вид. */
    public static int selectedNumber(ToolCategory category) {
        Skin current = SELECTED.get(category);
        return current == null ? 0 : current.number();
    }

    public static void select(ToolCategory category, int number) {
        if (number < 1 || number > SKIN_COUNT) {
            SELECTED.remove(category);
        } else {
            SELECTED.put(category, skin(category, number));
        }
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
        Skin skin = SELECTED.get(category);
        if (skin == null) {
            return null;
        }
        Identifier model = stack.get(DataComponentTypes.ITEM_MODEL);
        // Кастомные предметы серверов (свой item_model / custom_model_data) не трогаем.
        // Это же условие защищает превью в меню: у них уже своя модель.
        if (model == null || !model.equals(item.getComponents().get(DataComponentTypes.ITEM_MODEL))
                || stack.contains(DataComponentTypes.CUSTOM_MODEL_DATA)) {
            return null;
        }
        return skin;
    }
}
