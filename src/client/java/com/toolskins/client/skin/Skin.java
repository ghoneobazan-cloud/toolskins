// src/client/java/com/toolskins/client/skin/Skin.java
package com.toolskins.client.skin;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.Identifier;

/** Все настройки одного скина. Объекты создаются один раз при запуске. */
public record Skin(int number, Identifier model, SwingStyle swing, float strength, ParticleEffect particle,
                   Rarity rarity, boolean spinsWhileMining) {
}
