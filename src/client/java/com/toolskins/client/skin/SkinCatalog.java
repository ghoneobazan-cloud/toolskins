// src/client/java/com/toolskins/client/skin/SkinCatalog.java
// Сгенерировано tools/import_skins.py. Стиль, силу и частицы можно менять руками.
package com.toolskins.client.skin;

import static com.toolskins.client.skin.SwingStyle.*;
import static net.minecraft.particle.ParticleTypes.*;

import net.minecraft.particle.ParticleEffect;

final class SkinCatalog {
    record Entry(SwingStyle swing, float strength, ParticleEffect particle) {
    }

    private static final Entry[] PICKAXE = {
            e(DRILL, 1.0f, CRIT),
            e(DRILL, 0.75f, FLAME),
            e(DRILL, 1.3f, HAPPY_VILLAGER),
            e(DRILL, 0.6f, ELECTRIC_SPARK),
            e(SLASH, 1.0f, DAMAGE_INDICATOR),
            e(THRUST, 1.0f, SCRAPE),
            e(SLAM, 1.0f, ENCHANT),
            e(SHAKE, 1.0f, LAVA),
            e(THRUST, 0.75f, CRIT),
            e(CHOP, 1.0f, FIREWORK),
            e(WHIRL, 1.0f, END_ROD),
            e(SHAKE, 0.75f, ELECTRIC_SPARK),
            e(CHOP, 0.75f, WITCH),
            e(SLAM, 0.75f, TOTEM_OF_UNDYING),
            e(SHAKE, 1.3f, SMOKE),
            e(UPPERCUT, 1.0f, WAX_OFF),
            e(SLAM, 1.3f, REVERSE_PORTAL),
            e(SPIN, 1.0f, CRIT),
            e(CHOP, 1.3f, GLOW),
            e(SWEEP, 1.0f, SOUL_FIRE_FLAME),
            e(WHIRL, 0.75f, ENCHANT),
            e(SHAKE, 0.6f, SCRAPE),
            e(SLAM, 0.6f, ELECTRIC_SPARK),
            e(SLAM, 1.5f, LAVA),
            e(UPPERCUT, 0.75f, PORTAL),
    };

    private static final Entry[] SWORD = {
            e(SWEEP, 1.0f, PORTAL),
            e(SLASH, 1.0f, REVERSE_PORTAL),
            e(THRUST, 1.0f, WITCH),
            e(THRUST, 0.75f, SCULK_SOUL),
            e(UPPERCUT, 1.0f, END_ROD),
            e(SLASH, 0.75f, FLAME),
            e(THRUST, 1.3f, HEART),
            e(SHAKE, 1.0f, SCRAPE),
            e(SLAM, 1.0f, PORTAL),
            e(SPIN, 1.0f, REVERSE_PORTAL),
            e(CHOP, 1.0f, ENCHANTED_HIT),
            e(SWEEP, 0.75f, WAX_ON),
            e(SLASH, 1.3f, CRIT),
            e(WHIRL, 1.0f, GLOW),
            e(SWEEP, 1.3f, COMPOSTER),
            e(SHAKE, 0.75f, SOUL),
            e(UPPERCUT, 0.75f, PORTAL),
            e(THRUST, 0.6f, CRIT),
            e(SLASH, 0.6f, CHERRY_LEAVES),
            e(SPIN, 0.75f, SMALL_FLAME),
            e(DRILL, 1.0f, SCRAPE),
            e(SHAKE, 1.3f, WITCH),
            e(CHOP, 0.75f, DAMAGE_INDICATOR),
            e(WHIRL, 0.75f, ELECTRIC_SPARK),
            e(SPIN, 1.3f, FIREWORK),
    };

    private static final Entry[] AXE = {
            e(SLAM, 1.0f, SCULK_SOUL),
            e(CHOP, 1.0f, FALLING_HONEY),
            e(SHAKE, 1.0f, DAMAGE_INDICATOR),
            e(SLAM, 0.75f, WITCH),
            e(CHOP, 0.75f, LAVA),
            e(UPPERCUT, 1.0f, COMPOSTER),
            e(WHIRL, 1.0f, END_ROD),
            e(SWEEP, 1.0f, NAUTILUS),
            e(SPIN, 1.0f, PORTAL),
            e(SLAM, 1.3f, SMOKE),
            e(SWEEP, 0.75f, HEART),
            e(SHAKE, 0.75f, SMOKE),
            e(SHAKE, 1.3f, FLAME),
            e(SLASH, 1.0f, SMALL_FLAME),
            e(SLASH, 0.75f, DAMAGE_INDICATOR),
            e(THRUST, 1.0f, SCRAPE),
            e(WHIRL, 0.75f, END_ROD),
            e(UPPERCUT, 0.75f, ELECTRIC_SPARK),
            e(SPIN, 0.75f, NOTE),
            e(WHIRL, 1.3f, NOTE),
            e(SWEEP, 1.3f, NOTE),
            e(CHOP, 1.3f, NOTE),
            e(SPIN, 1.3f, ENCHANTED_HIT),
            e(UPPERCUT, 1.3f, WAX_ON),
            e(SLAM, 0.6f, SNOWFLAKE),
    };

    private static final Entry[] SHOVEL = {
            e(THRUST, 1.0f, SCULK_SOUL),
            e(CHOP, 1.0f, CRIT),
            e(SLASH, 1.0f, DAMAGE_INDICATOR),
            e(THRUST, 0.75f, SCRAPE),
            e(SHAKE, 1.0f, ELECTRIC_SPARK),
            e(WHIRL, 1.0f, END_ROD),
            e(SLAM, 1.0f, SMOKE),
            e(UPPERCUT, 1.0f, WAX_ON),
            e(SWEEP, 1.0f, ENCHANT),
            e(SLASH, 0.75f, HAPPY_VILLAGER),
            e(THRUST, 1.3f, COMPOSTER),
            e(CHOP, 0.75f, WITCH),
            e(UPPERCUT, 0.75f, GLOW),
            e(SPIN, 1.0f, FLAME),
            e(SHAKE, 0.75f, SOUL),
            e(WHIRL, 0.75f, PORTAL),
            e(SWEEP, 0.75f, WAX_OFF),
            e(SLAM, 0.75f, SMOKE),
            e(CHOP, 1.3f, FALLING_HONEY),
            e(SLASH, 1.3f, SNOWFLAKE),
            e(SHAKE, 1.3f, SCULK_SOUL),
            e(UPPERCUT, 1.3f, DAMAGE_INDICATOR),
            e(SWEEP, 1.3f, CHERRY_LEAVES),
            e(CHOP, 0.6f, HAPPY_VILLAGER),
            e(DRILL, 1.0f, COMPOSTER),
    };

    private static final Entry[] HOE = {
            e(SWEEP, 1.0f, SCULK_SOUL),
            e(WHIRL, 1.0f, END_ROD),
            e(SHAKE, 1.0f, ELECTRIC_SPARK),
            e(SLASH, 1.0f, WITCH),
            e(SWEEP, 0.75f, CHERRY_LEAVES),
            e(THRUST, 1.0f, COMPOSTER),
            e(SLAM, 1.0f, WAX_ON),
            e(SWEEP, 1.3f, SNOWFLAKE),
            e(CHOP, 1.0f, WITCH),
            e(UPPERCUT, 1.0f, GLOW),
            e(SPIN, 1.0f, FLAME),
            e(SHAKE, 0.75f, SOUL),
            e(WHIRL, 0.75f, NOTE),
            e(WHIRL, 1.3f, PORTAL),
            e(SWEEP, 0.6f, WAX_OFF),
            e(SLAM, 0.75f, SMOKE),
            e(CHOP, 0.75f, FALLING_HONEY),
            e(SLASH, 0.75f, SNOWFLAKE),
            e(THRUST, 0.75f, NAUTILUS),
            e(DRILL, 1.0f, HAPPY_VILLAGER),
            e(UPPERCUT, 0.75f, DAMAGE_INDICATOR),
            e(SHAKE, 1.3f, SCULK_SOUL),
            e(SPIN, 0.75f, SOUL_FIRE_FLAME),
            e(SWEEP, 1.5f, CHERRY_LEAVES),
            e(CHOP, 1.3f, HAPPY_VILLAGER),
    };

    static Entry[] of(ToolCategory category) {
        return switch (category) {
            case PICKAXE -> PICKAXE;
            case SWORD -> SWORD;
            case AXE -> AXE;
            case SHOVEL -> SHOVEL;
            case HOE -> HOE;
        };
    }

    private static Entry e(SwingStyle swing, float strength, ParticleEffect particle) {
        return new Entry(swing, strength, particle);
    }

    private SkinCatalog() {
    }
}
