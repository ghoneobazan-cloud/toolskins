package com.toolskins.client.effect;

import com.toolskins.client.anim.HandAnimator;
import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.HandAnimator.InspectAnim;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.config.SoundMode;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class SkinSounds {
	/** Минимум тиков между взмахами. */
	private static final int MIN_COOLDOWN = 7;
	private static final int HUM_TICKS = 40;
	private static final int SPARK_TICKS = 24;

	private static int soundCooldownTicks;
	private static int breakCooldownTicks;
	private static int humCooldown;
	private static int sparkCooldown;
	private static SoundInstance strikeSound;
	private static SoundInstance humSound;
	private static SoundInstance sparkSound;

	private SkinSounds() {
	}

	/** Раз в тик. Отпустили ЛКМ: все звуки копания обрываются сразу. */
	static void tick(MinecraftClient client, boolean mining) {
		if (soundCooldownTicks > 0) soundCooldownTicks--;
		if (breakCooldownTicks > 0) breakCooldownTicks--;
		if (humCooldown > 0) humCooldown--;
		if (sparkCooldown > 0) sparkCooldown--;
		if (!mining) {
			stop(client, strikeSound);
			stop(client, humSound);
			stop(client, sparkSound);
			strikeSound = humSound = sparkSound = null;
			humCooldown = sparkCooldown = 0;
		}
	}

	private static void stop(MinecraftClient client, SoundInstance sound) {
		if (sound != null) client.getSoundManager().stop(sound);
	}

	private static boolean muted(Skin skin) {
		return !SkinConfig.sounds || SkinConfig.soundMode(skin.model().getPath()) == SoundMode.OFF;
	}

	/** Выбранный звук скина с учётом AUTO. */
	private static SoundMode resolved(Skin skin) {
		SoundMode mode = SkinConfig.soundMode(skin.model().getPath());
		if (mode != SoundMode.AUTO) return mode;
		return HandAnimator.isDrill(skin) ? SoundMode.HUM : SoundMode.AMETHYST;
	}

	/** Свист взмаха по воздуху или мобу, не чаще отката. */
	static void swingOnce(Skin skin) {
		if (soundCooldownTicks > 0) return;
		soundCooldownTicks = MIN_COOLDOWN;
		attack(skin);
	}

	public static void attack(Skin skin) {
		if (muted(skin)) return;
		if (SkinConfig.soundMode(skin.model().getPath()) == SoundMode.AMETHYST) {
			play(SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 1.2f, 0.25f);
		} else {
			play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, HandAnimator.isDrill(skin) ? 1.6f : 1.1f, 0.25f);
		}
	}

	/** Звук копания: гул бура или один удар за цикл замаха. */
	static void mining(MinecraftClient client, Skin skin, int tick) {
		if (muted(skin) || client.player == null || client.world == null) return;
		SoundMode mode = resolved(skin);
		if (mode == SoundMode.HUM) {
			if (humCooldown == 0) {
				humCooldown = HUM_TICKS;
				humSound = positioned(client, SoundEvents.BLOCK_BEACON_AMBIENT, 1.9f, 0.12f);
			}
			if (sparkCooldown == 0) {
				sparkCooldown = SPARK_TICKS;
				sparkSound = positioned(client, SoundEvents.BLOCK_GRINDSTONE_USE, 1.6f, 0.12f);
			}
		} else if (tick % HandAnimator.STRIKE_TICKS == HandAnimator.IMPACT_TICK) {
			strikeSound = positioned(client, strike(mode), mode == SoundMode.SWEEP ? 1.3f : 1.1f, 0.25f);
		}
	}

	private static SoundEvent strike(SoundMode mode) {
		return mode == SoundMode.SWEEP ? SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP : SoundEvents.BLOCK_AMETHYST_BLOCK_HIT;
	}

	private static SoundInstance positioned(MinecraftClient client, SoundEvent sound, float pitch, float volume) {
		SoundInstance instance = new PositionedSoundInstance(sound, SoundCategory.PLAYERS,
				volume, pitch, client.world.getRandom(), client.player.getBlockPos());
		client.getSoundManager().play(instance);
		return instance;
	}

	/** Мягкий клик меню: страница и тихий низкий звон. */
	public static void ui() {
		play(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.1f, 0.5f);
		play(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, 0.25f);
	}

	/** Только для теста в меню: у него свой счётчик тиков. */
	public static void mine(Skin skin, int tick) {
		if (muted(skin)) return;
		SoundMode mode = resolved(skin);
		if (mode == SoundMode.HUM) {
			if (tick % HUM_TICKS == 0) play(SoundEvents.BLOCK_BEACON_AMBIENT, 1.9f, 0.12f);
			if (tick % SPARK_TICKS == 0) play(SoundEvents.BLOCK_GRINDSTONE_USE, 1.6f, 0.12f);
		} else if (tick % HandAnimator.STRIKE_TICKS == HandAnimator.IMPACT_TICK) {
			play(strike(mode), mode == SoundMode.SWEEP ? 1.3f : 1.1f, 0.25f);
		}
	}

	public static void inspect(Skin skin, int tick) {
		if (!muted(skin)) inspect(skin.inspect(), tick);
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
		if (breakCooldownTicks > 0 || muted(skin)) return; // мгновенно ломаемые блоки не «пулемётят»
		breakCooldownTicks = MIN_COOLDOWN;
		if (skin.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()) {
			play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.5f);
		} else {
			play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f + (skin.number() % 25) * 0.02f, 0.25f);
		}
	}

	static void crit(Skin skin) {
		if (muted(skin)) return;
		play(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.1f, 0.4f);
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		if (!SkinConfig.sounds) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null) client.player.playSound(sound, volume, pitch);
	}
}
