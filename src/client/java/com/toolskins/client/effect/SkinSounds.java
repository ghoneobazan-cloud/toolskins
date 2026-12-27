package com.toolskins.client.effect;

import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.HandAnimator.InspectAnim;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class SkinSounds {
	/** Минимум тиков между звуками копания и взмахов. */
	private static final int MIN_COOLDOWN = 7;

	private static int soundCooldownTicks;
	private static int breakCooldownTicks;
	private static SoundInstance miningSound;

	private SkinSounds() {
	}

	/** Раз в тик. Отпустили ЛКМ или блок сломан — звук копания обрывается сразу. */
	static void tick(MinecraftClient client, boolean breaking) {
		if (soundCooldownTicks > 0) soundCooldownTicks--;
		if (breakCooldownTicks > 0) breakCooldownTicks--;
		if (!breaking && miningSound != null) {
			client.getSoundManager().stop(miningSound);
			miningSound = null;
		}
	}

	/** Свист взмаха по воздуху или мобу, не чаще отката. */
	static void swingOnce(Skin skin) {
		if (soundCooldownTicks > 0) return;
		soundCooldownTicks = MIN_COOLDOWN;
		if (skin.attack() == AttackAnim.DEFAULT) swing(skin);
		else attack(skin.attack());
	}

	/** Звук копания. Вызывается только пока isBreakingBlock() == true. */
	static void mining(MinecraftClient client, MineAnim anim, int tick) {
		if (soundCooldownTicks > 0 || !SkinConfig.sounds || client.player == null || client.world == null) return;
		// тяжёлая кирка звучит в момент удара (цикл 15 тиков)
		if (anim == MineAnim.HEAVY_PICK && tick % 15 != 10) return;
		soundCooldownTicks = anim == MineAnim.JACKHAMMER ? 6 : 8;
		miningSound = new PositionedSoundInstance(mineSound(anim), SoundCategory.PLAYERS,
				mineVolume(anim), minePitch(anim, tick), client.world.getRandom(), client.player.getBlockPos());
		client.getSoundManager().play(miningSound);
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

	/** Только для теста в меню: у него свой счётчик тиков. */
	public static void mine(MineAnim anim, int tick) {
		boolean now = anim == MineAnim.HEAVY_PICK ? tick % 15 == 10 : tick % (anim == MineAnim.JACKHAMMER ? 6 : 8) == 0;
		if (now) play(mineSound(anim), minePitch(anim, tick), mineVolume(anim));
	}

	private static SoundEvent mineSound(MineAnim anim) {
		return switch (anim) {
			case LASER_CUT, CHAINSAW_SAW -> SoundEvents.BLOCK_GRINDSTONE_USE;
			default -> SoundEvents.BLOCK_PISTON_EXTEND;
		};
	}

	private static float minePitch(MineAnim anim, int tick) {
		float base = switch (anim) {
			case JACKHAMMER -> 1.35f;
			case LASER_CUT -> 1.8f;
			case CHAINSAW_SAW -> 1.2f;
			case HEAVY_PICK -> 0.7f;
			default -> 0.9f;
		};
		return base + 0.08f * (float) Math.sin(tick * 0.25f); // тон плавно «дышит»
	}

	private static float mineVolume(MineAnim anim) {
		return anim == MineAnim.HEAVY_PICK ? 0.4f : 0.25f;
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
		if (breakCooldownTicks > 0) return; // мгновенно ломаемые блоки не «пулемётят»
		breakCooldownTicks = MIN_COOLDOWN;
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
