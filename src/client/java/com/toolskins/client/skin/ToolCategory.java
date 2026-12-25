// src/client/java/com/toolskins/client/skin/ToolCategory.java
package com.toolskins.client.skin;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/** Порядок констант = порядок вкладок в меню. */
public enum ToolCategory {
    PICKAXE("pickaxe", Items.DIAMOND_PICKAXE,
            Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE, Items.IRON_PICKAXE,
            Items.GOLDEN_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE),
    SWORD("sword", Items.DIAMOND_SWORD,
            Items.WOODEN_SWORD, Items.STONE_SWORD, Items.COPPER_SWORD, Items.IRON_SWORD,
            Items.GOLDEN_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD),
    AXE("axe", Items.DIAMOND_AXE,
            Items.WOODEN_AXE, Items.STONE_AXE, Items.COPPER_AXE, Items.IRON_AXE,
            Items.GOLDEN_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE),
    SHOVEL("shovel", Items.DIAMOND_SHOVEL,
            Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.COPPER_SHOVEL, Items.IRON_SHOVEL,
            Items.GOLDEN_SHOVEL, Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL),
    HOE("hoe", Items.DIAMOND_HOE,
            Items.WOODEN_HOE, Items.STONE_HOE, Items.COPPER_HOE, Items.IRON_HOE,
            Items.GOLDEN_HOE, Items.DIAMOND_HOE, Items.NETHERITE_HOE);

    /** Кэш: values() при каждом вызове создаёт новый массив. */
    public static final ToolCategory[] VALUES = values();

    private static final Map<Item, ToolCategory> BY_ITEM = new IdentityHashMap<>();
    private static final Map<Item, Material> MATERIALS = new IdentityHashMap<>();

    static {
        for (ToolCategory category : VALUES) {
            // tiers идут в том же порядке, что и Material после ALL
            for (int i = 0; i < category.tiers.length; i++) {
                BY_ITEM.put(category.tiers[i], category);
                MATERIALS.put(category.tiers[i], Material.VALUES[i + 1]);
            }
        }
    }

    private final String id;
    private final Item preview;
    private final Item[] tiers;

    ToolCategory(String id, Item preview, Item... tiers) {
        this.id = id;
        this.preview = preview;
        this.tiers = tiers;
    }

    public String id() {
        return id;
    }

    public Item previewItem() {
        return preview;
    }

    /** Инструмент этой категории из данного материала (ALL = алмазный). */
    public Item item(Material material) {
        return material == Material.ALL ? preview : tiers[material.ordinal() - 1];
    }

    /** Только для предметов, у которых of() != null. */
    public static Material materialOf(Item item) {
        return MATERIALS.get(item);
    }

    /** O(1), без аллокаций. null = не наш инструмент. */
    public static ToolCategory of(Item item) {
        return BY_ITEM.get(item);
    }
}
