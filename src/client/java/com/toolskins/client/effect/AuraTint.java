package com.toolskins.client.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.mixin.TintSourceTypesAccessor;
import net.minecraft.client.render.item.tint.TintSource;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.Locale;

/**
 * Перелив через обычный цвет вершин (tint), без шейдеров и FBO.
 * Время квантуется на {@link #STEPS} шагов, чтобы GUI-атлас предметов не рос бесконечно.
 */
public record AuraTint(String mode) implements TintSource {
	public static final MapCodec<AuraTint> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.optionalFieldOf("mode", "auto").forGetter(AuraTint::mode)
	).apply(i, AuraTint::new));

	private static final int STEPS = 24;
	private static final GlintMode[] MODES = GlintMode.values();

	public static void register() {
		TintSourceTypesAccessor.toolskins$mapper().put(Identifier.of("toolskins", "aura"), CODEC);
	}

	public static GlintMode parse(String name) {
		String upper = name.toUpperCase(Locale.ROOT);
		for (int i = 0; i < MODES.length; i++) {
			if (MODES[i].name().equals(upper)) return MODES[i];
		}
		return GlintMode.AUTO;
	}

	@Override
	public int getTint(ItemStack stack, ClientWorld world, LivingEntity user) {
		GlintMode active = SkinConfig.glint;
		if (active == GlintMode.AUTO) active = parse(mode);
		if (!active.isAura()) return 0xFFFFFFFF;
		double seconds = System.nanoTime() * 1e-9;
		float phase = 0.25f;
		if (user != null) {
			double speed = switch (active) {
				case RAINBOW_FLOW -> 0.25;
				case FIRE_EMBER -> 0.9;
				case FROST_SHIMMER -> 0.45;
				default -> 0.6;
			};
			double cycle = seconds * speed;
			phase = (int) ((cycle - Math.floor(cycle)) * STEPS) / (float) STEPS;
		}
		return color(active, phase);
	}

	public static int color(GlintMode mode, float phase) {
		float wave = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2.0);
		return switch (mode) {
			case PULSE -> mix(0xFFFFFF, 0xA866FF, wave);
			case RAINBOW_FLOW -> hue(phase);
			case FIRE_EMBER -> mix(0xFFC266, 0xFF4A24,
					0.5f + 0.5f * (float) (Math.sin(phase * Math.PI * 4.0) * Math.cos(phase * Math.PI * 6.0)));
			case FROST_SHIMMER -> mix(0x86D4FF, 0xF4FDFF, wave * wave * wave);
			default -> 0xFFFFFFFF;
		};
	}

	private static int mix(int a, int b, float t) {
		int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
		int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
		int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	/** HSV -> RGB с насыщенностью 0.5, чтобы текстура оставалась читаемой. */
	private static int hue(float h) {
		return 0xFF000000 | channel(h + 0f) << 16 | channel(h + 0.6667f) << 8 | channel(h + 0.3333f);
	}

	private static int channel(float h) {
		float k = Math.abs((h - (float) Math.floor(h)) * 6f - 3f) - 1f;
		k = Math.max(0f, Math.min(1f, k));
		return (int) (255f * (0.5f + 0.5f * k));
	}

	@Override
	public MapCodec<AuraTint> getCodec() {
		return CODEC;
	}
}
