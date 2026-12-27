package com.toolskins.client.skin;

import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.HandAnimator.InspectAnim;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.GlintMode;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.Identifier;

/** glint == AUTO означает «без перелива, ванильное поведение». */
public record Skin(int number, Identifier model, SwingStyle swing, float strength, ParticleEffect particle,
		Rarity rarity, AttackAnim attack, MineAnim mine, InspectAnim inspect, GlintMode glint, boolean flat) {
}
