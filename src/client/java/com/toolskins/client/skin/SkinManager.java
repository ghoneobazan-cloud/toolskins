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

    /** Все Identifier создаются один раз: [категория][номер - 1]. */
    private static final Identifier[][] MODELS = new Identifier[ToolCategory.VALUES.length][SKIN_COUNT];

    /** Выбранные модели. Нет ключа = стандартный вид. */
    private static final EnumMap<ToolCategory, Identifier> SELECTED = new EnumMap<>(ToolCategory.class);

    static {
        for (ToolCategory category : ToolCategory.VALUES) {
            for (int i = 0; i < SKIN_COUNT; i++) {
                String number = (i < 9 ? "0" : "") + (i + 1);
                MODELS[category.ordinal()][i] =
                        Identifier.of(ToolSkinsClient.MOD_ID, category.id() + "_" + number);
            }
        }
    }

    private SkinManager() {
    }

    /** number: 1..25 */
    public static Identifier model(ToolCategory category, int number) {
        return MODELS[category.ordinal()][number - 1];
    }

    public static Identifier selected(ToolCategory category) {
        return SELECTED.get(category);
    }

    /** 0 = стандартный вид. */
    public static int selectedNumber(ToolCategory category) {
        Identifier current = SELECTED.get(category);
        if (current == null) {
            return 0;
        }
        for (int i = 0; i < SKIN_COUNT; i++) {
            if (MODELS[category.ordinal()][i] == current) {
                return i + 1;
            }
        }
        return 0;
    }

    public static void select(ToolCategory category, int number) {
        if (number < 1 || number > SKIN_COUNT) {
            SELECTED.remove(category);
        } else {
            SELECTED.put(category, model(category, number));
        }
    }

    /**
     * Горячий путь рендера (вызывается из миксина). Ни одной аллокации.
     * Сам ItemStack не меняется, поэтому на сервер ничего не уходит.
     */
    public static Identifier resolve(ItemStack stack, Identifier original) {
        if (original == null) {
            return null;
        }
        Item item = stack.getItem();
        ToolCategory category = ToolCategory.of(item);
        if (category == null) {
            return original;
        }
        Identifier skin = SELECTED.get(category);
        if (skin == null) {
            return original;
        }
        // Кастомные предметы серверов (свой item_model / custom_model_data) не трогаем.
        // Это же условие защищает превью в меню: у них уже своя модель.
        if (!original.equals(item.getComponents().get(DataComponentTypes.ITEM_MODEL))
                || stack.contains(DataComponentTypes.CUSTOM_MODEL_DATA)) {
            return original;
        }
        return skin;
    }
}
