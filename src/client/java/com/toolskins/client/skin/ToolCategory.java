// src/client/java/com/toolskins/client/skin/ToolCategory.java
package com.toolskins.client.skin;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/** Порядок констант = порядок вкладок в меню. */
public enum ToolCategory {
    PICKAXE("pickaxe", Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE),
    SWORD("sword", Items.DIAMOND_SWORD, Items.NETHERITE_SWORD),
    AXE("axe", Items.DIAMOND_AXE, Items.NETHERITE_AXE),
    SHOVEL("shovel", Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL),
    HOE("hoe", Items.DIAMOND_HOE, Items.NETHERITE_HOE);

    /** Кэш: values() при каждом вызове создаёт новый массив. */
    public static final ToolCategory[] VALUES = values();

    private static final Map<Item, ToolCategory> BY_ITEM = new IdentityHashMap<>();

    static {
        for (ToolCategory category : VALUES) {
            BY_ITEM.put(category.diamond, category);
            BY_ITEM.put(category.netherite, category);
        }
    }

    private final String id;
    private final Item diamond;
    private final Item netherite;

    ToolCategory(String id, Item diamond, Item netherite) {
        this.id = id;
        this.diamond = diamond;
        this.netherite = netherite;
    }

    public String id() {
        return id;
    }

    public Item previewItem() {
        return diamond;
    }

    /** O(1), без аллокаций. null = не наш инструмент. */
    public static ToolCategory of(Item item) {
        return BY_ITEM.get(item);
    }
}
