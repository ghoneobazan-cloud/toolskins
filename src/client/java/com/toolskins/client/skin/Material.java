// src/client/java/com/toolskins/client/skin/Material.java
package com.toolskins.client.skin;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

/** Материал инструмента. ALL = привязка «для всех тиров». */
public enum Material {
    ALL("all", null),
    WOODEN("wooden", Items.OAK_PLANKS),
    STONE("stone", Items.COBBLESTONE),
    COPPER("copper", Items.COPPER_INGOT),
    IRON("iron", Items.IRON_INGOT),
    GOLDEN("golden", Items.GOLD_INGOT),
    DIAMOND("diamond", Items.DIAMOND),
    NETHERITE("netherite", Items.NETHERITE_INGOT);

    public static final Material[] VALUES = values();

    private final String id;
    private final Item icon;

    Material(String id, Item icon) {
        this.id = id;
        this.icon = icon;
    }

    public String id() {
        return id;
    }

    /** null для ALL. */
    public Item icon() {
        return icon;
    }
}
