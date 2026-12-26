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

	/** Мягкий клик меню: страница и тихий низкий звон. */
	public static void ui() {
		play(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.1f, 0.5f);
		play(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, 0.25f);
	}

	/** Свист клинка и лёгкий металлический призвук. */
	private static void slash(float pitch, float volume) {
		play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, pitch, volume);
		play(SoundEvents.BLOCK_ANVIL_LAND, 1.9f, 0.25f);
	}

	static void swing(Skin skin) {
		switch (skin.swing()) {
			case SLAM -> slash(0.75f, 0.4f);
			case THRUST, SPIN, WHIRL -> slash(1.35f, 0.3f);
			default -> slash(1.1f, 0.3f);
		}
	}

	public static void attack(AttackAnim anim) {
		switch (anim) {
			case THRUST -> slash(1.45f, 0.35f);
			case UPPERCUT -> slash(0.95f, 0.4f);
			case DOUBLE_SLASH -> slash(1.3f, 0.4f);
			case SPIN_360 -> slash(1.6f, 0.4f);
			case HEAVY_SLAM -> slash(0.65f, 0.5f);
			default -> slash(1.1f, 0.3f);
		}
	}

	/** tick: номер тика с начала копания. Тон плавно «дышит». */
	public static void mine(MineAnim anim, int tick) {
		float wave = 0.08f * (float) Math.sin(tick * 0.25f);
		switch (anim) {
			case JACKHAMMER -> {
				if (tick % 4 == 0) play(SoundEvents.BLOCK_PISTON_EXTEND, 1.35f + wave, 0.25f);
			}
			case LASER_CUT -> {
				if (tick % 8 == 0) play(SoundEvents.BLOCK_GRINDSTONE_USE, 1.8f + wave, 0.25f);
			}
			case CHAINSAW_SAW -> {
				if (tick % 5 == 0) play(SoundEvents.BLOCK_GRINDSTONE_USE, 1.2f + wave, 0.25f);
			}
			case HEAVY_PICK -> {
				// период 15 тиков, удар на 0.70 цикла
				if (tick % 15 == 10) play(SoundEvents.BLOCK_PISTON_EXTEND, 0.7f + wave, 0.4f);
			}
			default -> {
				if (tick % 6 == 0) play(SoundEvents.BLOCK_PISTON_EXTEND, 0.9f + wave, 0.25f);
			}
		}
	}

	public static void inspect(InspectAnim anim, int tick) {
		if (tick == 1) play(SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE.value(), 1.0f, 0.4f);
		if (tick == 36) play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 0.25f);
		if (anim == InspectAnim.REV_UP) {
			if (tick >= 8 && tick < 36 && tick % 6 == 0) {
				play(SoundEvents.BLOCK_GRINDSTONE_USE, 0.8f + tick * 0.02f, 0.25f);
			}
		} else if (tick == 14 || tick == 26) {
			play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.25f);
		}
	}

	static void blockBreak(Skin skin) {
		if (skin.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()) {
			play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.5f);
		} else {
			play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f + (skin.number() % 25) * 0.02f, 0.25f);
		}
	}

	static void crit() {
		play(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.1f, 0.4f);
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		if (!SkinConfig.sounds) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null) client.player.playSound(sound, volume, pitch);
	}
}
