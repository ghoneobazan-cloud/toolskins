// src/client/java/com/toolskins/client/skin/Rarity.java
package com.toolskins.client.skin;

/** Чисто декоративная редкость: рамки в меню и эффекты доставания. */
public enum Rarity {
    COMMON('C', 0xFFB4B4B4),
    RARE('R', 0xFF4A90FF),
    EPIC('E', 0xFFB45CFF),
    LEGENDARY('L', 0xFFFFAA2A),
    MYTHIC('M', 0xFFFF4466);

    private final char code;
    private final int color;

    Rarity(char code, int color) {
        this.code = code;
        this.color = color;
    }

    public int color() {
        return color;
    }

    /** По букве на скин, в порядке номеров 1..25. Можно менять руками. */
    static Rarity of(ToolCategory category, int number) {
        String table = switch (category) {
            case PICKAXE -> "REELCCRCCCMRCLCRLRLREEMCE";
            case SWORD -> "MLLEMRCCEERLRECRLCCCRECRC";
            case AXE -> "MCRCECLCLCRRELCCMRREECRLE";
            case SHOVEL -> "MCRRLMCELCERELCECRCELRRCC";
            case HOE -> "MLELRRMLREECCECCCRCCRLERC";
        };
        char letter = table.charAt(number - 1);
        for (Rarity rarity : values()) {
            if (rarity.code == letter) {
                return rarity;
            }
        }
        return COMMON;
    }
}
