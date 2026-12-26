package com.toolskins.client.effect;

import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.HandAnimator.InspectAnim;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class SkinSounds {
	private SkinSounds() {
	}

	static void swing(Skin skin) {
		switch (skin.swing()) {
			case CHOP, SLASH -> play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.25f, 0.3f);
			case THRUST -> play(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.35f, 0.3f);
			case SPIN, WHIRL -> play(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.45f, 0.25f);
			case SLAM -> play(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.7f, 0.4f);
			default -> play(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.85f, 0.35f);
		}
	}

	public static void attack(AttackAnim anim) {
		switch (anim) {
			case THRUST -> play(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.5f, 0.4f);
			case UPPERCUT -> play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.9f, 0.4f);
			case DOUBLE_SLASH -> play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.4f, 0.4f);
			case SPIN_360 -> play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.8f, 0.45f);
			case HEAVY_SLAM -> play(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.6f, 0.55f);
			default -> play(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0f, 0.3f);
		}
	}

	/** tick: номер тика с начала анимации копания. */
	public static void mine(MineAnim anim, int tick) {
		switch (anim) {
			case JACKHAMMER -> {
				if (tick % 3 == 0) play(SoundEvents.BLOCK_PISTON_EXTEND, 1.9f, 0.12f);
			}
			case LASER_CUT -> {
				if (tick % 8 == 0) play(SoundEvents.BLOCK_BEACON_POWER_SELECT, 2.0f, 0.12f);
			}
			case CHAINSAW_SAW -> {
				if (tick % 4 == 0) play(SoundEvents.BLOCK_GRINDSTONE_USE, 1.6f, 0.2f);
			}
			case HEAVY_PICK -> {
				// период 15 тиков, удар на 0.70 цикла
				if (tick % 15 == 10) play(SoundEvents.BLOCK_ANVIL_LAND, 1.7f, 0.12f);
			}
			default -> {
				if (tick % 6 == 0) play(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.85f, 0.25f);
			}
		}
	}

	public static void inspect(InspectAnim anim, int tick) {
		switch (anim) {
			case TWIRL -> {
				if (tick == 6 || tick == 22) play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.7f, 0.25f);
				if (tick == 39) play(SoundEvents.ENTITY_ITEM_PICKUP, 0.8f, 0.3f);
			}
			case CHECK_EDGE -> {
				if (tick == 14 || tick == 32) play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 0.5f);
			}
			case REV_UP -> {
				if (tick >= 4 && tick < 40 && tick % 4 == 0) {
					play(SoundEvents.BLOCK_GRINDSTONE_USE, 0.7f + tick * 0.03f, 0.3f);
				}
			}
			case FLIP_BALANCE -> {
				if (tick == 11) play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.25f);
				if (tick == 35) play(SoundEvents.ENTITY_ITEM_PICKUP, 0.6f, 0.35f);
			}
		}
	}

	static void blockBreak(Skin skin) {
		if (skin.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()) {
			play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.55f);
		} else {
			play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f + (skin.number() % 25) * 0.02f, 0.15f);
		}
	}

	static void crit() {
		play(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.45f);
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		if (!SkinConfig.sounds) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null) client.player.playSound(sound, volume, pitch);
	}
}
