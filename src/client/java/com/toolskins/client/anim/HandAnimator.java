package com.toolskins.client.anim;

import com.toolskins.client.config.HandTransform;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.effect.SkinSounds;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;

public final class HandAnimator {
	public enum AttackAnim {
		DEFAULT(0f), THRUST(0.30f), UPPERCUT(0.36f), DOUBLE_SLASH(0.28f), SPIN_360(0.50f), HEAVY_SLAM(0.60f);

		public final float seconds;

		AttackAnim(float seconds) {
			this.seconds = seconds;
		}
	}

	public enum MineAnim { DEFAULT, JACKHAMMER, LASER_CUT, CHAINSAW_SAW, HEAVY_PICK }

	public enum InspectAnim { TWIRL, CHECK_EDGE, REV_UP, FLIP_BALANCE }

	public static final float INSPECT_SECONDS = 2.4f;
	/** Период тяжёлого удара киркой; удар приходится на 0.70 цикла. */
	public static final float HEAVY_PICK_PERIOD = 0.75f;

	private static final long EQUIP_NANOS = 380_000_000L;
	private static final float RAD = 0.017453292f;
	private static final float PI = 3.1415927f;

	private static final Quaternionf ROTATION = new Quaternionf();
	private static final Pose POSE = new Pose();
	private static final Item[] lastItem = new Item[2];
	private static final long[] equipStart = new long[2];

	private static boolean slotChanged;
	private static int lastSlot = -1;

	private static long inspectStart;
	private static boolean inspecting;

	private static int mineTicks;
	private static float mineWeight;
	private static float prevMineWeight;

	private static AttackAnim attack = AttackAnim.DEFAULT;
	private static long attackStart;
	private static long lastAttack;
	private static int combo;
	private static boolean attackCrit;

	/** Заполняются миксином в начале renderFirstPersonItem. */
	private static float tickDelta;
	private static float vanillaSwing;

	private HandAnimator() {
	}

	public static void tick(MinecraftClient client) {
		if (client.player == null || client.interactionManager == null) {
			lastSlot = -1;
			inspecting = false;
			attack = AttackAnim.DEFAULT;
			mineWeight = prevMineWeight = 0f;
			return;
		}
		int slot = client.player.getInventory().getSelectedSlot();
		if (slot != lastSlot) {
			lastSlot = slot;
			slotChanged = true;
			inspecting = false;
			attack = AttackAnim.DEFAULT;
			combo = 0;
		}
		boolean breaking = client.interactionManager.isBreakingBlock();
		prevMineWeight = mineWeight;
		if (breaking) {
			mineTicks++;
			mineWeight = Math.min(1f, mineWeight + 0.4f);
			inspecting = false;
		} else {
			mineWeight = Math.max(0f, mineWeight - 0.34f);
			if (mineWeight > 0f) mineTicks++;
			else mineTicks = 0;
		}
		// Взмах по воздуху. Удары по мобам приходят из AttackEntityCallback.
		if (!breaking && client.currentScreen == null && client.options.attackKey.isPressed()
				&& client.player.handSwinging && client.player.handSwingTicks == 0) {
			Skin skin = SkinManager.activeSkin(client.player.getMainHandStack());
			if (skin != null) startAttack(skin, false);
		}
		if (inspecting && breaking) inspecting = false;
	}

	public static void startInspect() {
		inspecting = true;
		inspectStart = System.nanoTime();
		attack = AttackAnim.DEFAULT;
	}

	public static void startAttack(Skin skin, boolean crit) {
		inspecting = false;
		if (skin.attack() == AttackAnim.DEFAULT) return;
		long now = System.nanoTime();
		// Один клик может прийти дважды (callback и тик): второй только добавляет крит.
		if (now - attackStart < 90_000_000L && attack == skin.attack()) {
			attackCrit |= crit;
			return;
		}
		combo = now - lastAttack > 1_500_000_000L ? 1 : combo + 1;
		lastAttack = now;
		attackStart = now;
		attack = skin.attack();
		attackCrit = crit;
	}

	public static boolean isInspecting() {
		return inspecting;
	}

	// ------------------------------------------------------------------ миксин

	/** Возвращает swingProgress для ванили: 0, если руку ведёт наша анимация. */
	public static float captureSwing(float swing, AbstractClientPlayerEntity player, Hand hand, float delta) {
		tickDelta = delta;
		vanillaSwing = swing;
		if (hand != Hand.MAIN_HAND || !SkinConfig.animations || player.isUsingItem()) return swing;
		Skin skin = SkinManager.activeSkin(player.getMainHandStack());
		if (skin == null) return swing;
		boolean mining = skin.mine() != MineAnim.DEFAULT && mineWeight > 0f;
		if (mining || attackActive() || inspecting) return 0f;
		return swing;
	}

	/** Ослабляет ванильное опускание предмета после удара, чтобы анимацию было видно. */
	public static float equipProgress(float progress, Hand hand) {
		return hand == Hand.MAIN_HAND && SkinConfig.animations && attackActive() ? progress * 0.25f : progress;
	}

	private static boolean attackActive() {
		return attack != AttackAnim.DEFAULT && (System.nanoTime() - attackStart) * 1e-9f < attack.seconds;
	}

	public static void apply(MatrixStack matrices, AbstractClientPlayerEntity player, Hand hand, ItemStack stack) {
		boolean main = hand == Hand.MAIN_HAND;
		Arm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
		int side = arm == Arm.RIGHT ? 1 : -1;
		viewModel(matrices, main ? SkinConfig.MAIN_HAND : SkinConfig.OFF_HAND, side);
		if (!SkinConfig.animations) return;

		long now = System.nanoTime();
		int index = main ? 0 : 1;
		boolean swapped = main && slotChanged
				&& (stack == player.getMainHandStack() || ItemStack.areEqual(stack, player.getMainHandStack()));
		if (stack.getItem() != lastItem[index] || swapped) {
			lastItem[index] = stack.getItem();
			equipStart[index] = now;
			if (main) {
				slotChanged = false;
				inspecting = false;
			}
		}

		Skin skin = SkinManager.activeSkin(stack);
		POSE.reset();

		if (main && inspecting) {
			float u = (now - inspectStart) * 1e-9f / INSPECT_SECONDS;
			if (u >= 1f || vanillaSwing > 0f) {
				inspecting = false;
			} else {
				inspect(POSE, skin == null ? InspectAnim.TWIRL : skin.inspect(), u);
				push(matrices, POSE, side);
				return;
			}
		}
		if (skin == null) return;

		float age = (now - equipStart[index]) / (float) EQUIP_NANOS;
		if (age < 1f) equip(matrices, Math.max(0f, age), side, skin.rarity());
		if (!main) return;

		float weight = prevMineWeight + (mineWeight - prevMineWeight) * tickDelta;
		if (skin.mine() != MineAnim.DEFAULT && weight > 0f) {
			mine(POSE, skin.mine(), (mineTicks + tickDelta) * 0.05f);
			POSE.weight(weight);
			push(matrices, POSE, side);
		} else if (attackActive()) {
			float u = (now - attackStart) * 1e-9f / attack.seconds;
			attack(POSE, attack, u, combo, attackCrit);
			push(matrices, POSE, side);
		}
	}

	private static void push(MatrixStack matrices, Pose p, int side) {
		matrices.translate(p.x * side, p.y, p.z);
		rotate(matrices, p.rx, p.ry * side, p.rz * side);
	}

	// ------------------------------------------------- математика поз (общая с меню)

	public static void mine(Pose p, MineAnim anim, float t) {
		p.reset();
		switch (anim) {
			case JACKHAMMER -> {
				float kick = Math.abs(sin(t * PI * 13f));
				p.x = noise(t * 3.1f) * 0.018f;
				p.y = noise(t * 2.3f + 5f) * 0.018f;
				p.z = -0.30f + kick * 0.13f;
				p.rx = -48f;
				p.rz = (t * 540f) % 360f;
			}
			case LASER_CUT -> {
				float sweep = sin(t * PI * 1.8f);
				p.x = sweep * 0.18f + noise(t * 4f) * 0.004f;
				p.y = 0.04f + noise(t * 5f + 2f) * 0.004f;
				p.z = -0.25f;
				p.rx = -35f;
				p.ry = -sweep * 24f;
				p.rz = 45f;
			}
			case CHAINSAW_SAW -> {
				float c = frac(t * 4.5f);
				float saw = c < 0.5f ? c * 2f : 2f - c * 2f;
				float snag = frac(t / 0.7f);
				float jolt = snag < 0.16f ? sin(snag / 0.16f * PI) : 0f;
				p.x = -0.10f + noise(t * 3.7f) * 0.012f;
				p.y = 0.06f + jolt * 0.08f;
				p.z = -0.16f - saw * 0.22f + jolt * 0.10f;
				p.rx = -80f + jolt * 12f;
				p.ry = 8f;
				p.rz = jolt * 9f;
			}
			case HEAVY_PICK -> {
				float c = frac(t / HEAVY_PICK_PERIOD);
				if (c < 0.55f) {
					float k = seg(c, 0f, 0.55f);
					p.rx = lerp(-10f, 62f, k);
					p.y = 0.22f * k;
					p.z = 0.08f * k;
				} else if (c < 0.70f) {
					float k = (c - 0.55f) / 0.15f;
					k *= k * k;
					p.rx = lerp(62f, -78f, k);
					p.y = lerp(0.22f, -0.10f, k);
					p.z = lerp(0.08f, -0.28f, k);
				} else if (c < 0.84f) {
					// упругий отскок на ~8 градусов
					float k = sin((c - 0.70f) / 0.14f * PI);
					p.rx = -78f + 8f * k;
					p.y = -0.10f + 0.03f * k;
					p.z = -0.28f + 0.05f * k;
				} else {
					float k = seg(c, 0.84f, 1f);
					p.rx = lerp(-78f, -10f, k);
					p.y = lerp(-0.10f, 0f, k);
					p.z = lerp(-0.28f, 0f, k);
				}
			}
			default -> swing(p, frac(t / 0.3f));
		}
	}

	/** Приближение ванильного взмаха (для меню и режима DEFAULT в тестах). */
	private static void swing(Pose p, float u) {
		float a = sin((float) Math.sqrt(u) * PI);
		p.x = -0.3f * a;
		p.y = 0.15f * sin((float) Math.sqrt(u) * PI * 2f);
		p.z = -0.1f * sin(u * PI);
		p.rx = -70f * a;
		p.rz = 20f * a;
	}

	public static void attack(Pose p, AttackAnim anim, float u, int comboIndex, boolean crit) {
		p.reset();
		u = clamp(u);
		float env = seg(u, 0f, 0.18f) * (1f - seg(u, 0.70f, 1f));
		switch (anim) {
			case THRUST -> {
				float jab = sin(clamp((u - 0.12f) / 0.7f) * PI);
				p.x = -0.18f * env;
				p.y = 0.08f * env;
				p.z = 0.10f * env - 0.62f * jab;
				p.rx = -86f * env;
			}
			case UPPERCUT -> {
				float k = seg(u, 0.12f, 0.70f);
				p.x = lerp(0.20f, -0.35f, k) * env;
				p.y = lerp(-0.32f, 0.32f, k) * env;
				p.z = -0.15f * env;
				p.rx = lerp(-55f, 30f, k) * env;
				p.ry = lerp(0f, 65f, k) * env;
				p.rz = lerp(-45f, 50f, k) * env;
			}
			case DOUBLE_SLASH -> {
				float dir = (comboIndex & 1) == 1 ? 1f : -1f;
				float k = seg(u, 0.10f, 0.72f);
				p.x = (dir > 0f ? lerp(0.20f, -0.60f, k) : lerp(-0.60f, 0.20f, k)) * env;
				p.y = (0.14f - 0.24f * k) * env;
				p.z = -0.20f * env;
				p.rx = -40f * env;
				p.ry = dir * lerp(-35f, 35f, k) * env;
				p.rz = dir * lerp(-35f, 90f, k) * env;
			}
			case SPIN_360 -> {
				float spin = seg(u, 0f, 0.58f);
				float hit = sin(clamp((u - 0.55f) / 0.45f) * PI);
				p.x = -0.22f * env;
				p.y = 0.10f * env - 0.12f * hit;
				p.z = -0.20f * hit;
				p.ry = spin * (crit ? 720f : 360f);
				p.rx = -75f * hit;
				p.rz = 20f * hit;
			}
			case HEAVY_SLAM -> {
				float up = seg(u, 0f, 0.42f);
				float k = clamp((u - 0.45f) / 0.15f);
				k *= k;
				float back = seg(u, 0.76f, 1f);
				float recoil = sin(clamp((u - 0.60f) / 0.16f) * PI);
				p.x = -0.20f * up * (1f - back);
				p.y = lerp(0.32f * up, -0.22f, k) * (1f - back) + 0.05f * recoil;
				p.z = lerp(0.10f * up, -0.30f, k) * (1f - back);
				p.rx = lerp(78f * up, -96f, k) * (1f - back) + 10f * recoil;
			}
			default -> swing(p, u);
		}
	}

	public static void inspect(Pose p, InspectAnim anim, float u) {
		p.reset();
		u = clamp(u);
		float env = seg(u, 0f, 0.15f) * (1f - seg(u, 0.85f, 1f));
		switch (anim) {
			case TWIRL -> {
				float air = sin(clamp((u - 0.46f) / 0.34f) * PI);
				float dip = sin(clamp((u - 0.80f) / 0.10f) * PI);
				p.x = -0.28f * env;
				p.y = 0.08f * env + 0.46f * air - 0.07f * dip;
				p.ry = 360f * seg(u, 0.12f, 0.44f);
				p.rz = 720f * seg(u, 0.46f, 0.80f);
			}
			case CHECK_EDGE -> {
				p.x = -0.40f * env;
				p.y = 0.12f * env + 0.015f * sin(u * PI * 8f) * env;
				p.z = 0.16f * env;
				p.rx = 10f * sin(u * PI * 4f) * env;
				p.ry = (45f + 55f * sin(u * PI * 3f)) * env;
				p.rz = 25f * sin(u * PI) * env;
			}
			case REV_UP -> {
				float ramp = seg(u, 0.10f, 0.80f) * env;
				p.x = -0.25f * env + noise(u * 11f) * 0.035f * ramp;
				p.y = 0.05f * env + noise(u * 13f + 3f) * 0.035f * ramp;
				p.z = -0.06f * env + noise(u * 17f + 7f) * 0.02f * ramp;
				p.rx = -55f * env;
				p.ry = -25f * env + noise(u * 9f) * 5f * ramp;
				float a = clamp((u - 0.10f) / 0.75f);
				p.rz = 1440f * a * a;
			}
			case FLIP_BALANCE -> {
				float k = seg(u, 0.22f, 0.72f);
				float air = sin(k * PI);
				float dip = sin(clamp((u - 0.72f) / 0.12f) * PI);
				p.x = -0.28f * env;
				p.y = 0.05f * env + 0.20f * air - 0.08f * dip;
				p.rx = -20f * env + 8f * dip;
				p.rz = 360f * k;
			}
		}
	}

	private static float sin(float a) {
		return (float) Math.sin(a);
	}

	private static float noise(float t) {
		return sin(t * 91.7f) * sin(t * 53.3f + 1.7f);
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	private static float clamp(float v) {
		return v < 0f ? 0f : Math.min(v, 1f);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	/** smoothstep на отрезке [a, b]. */
	private static float seg(float v, float a, float b) {
		float t = clamp((v - a) / (b - a));
		return t * t * (3f - 2f * t);
	}

	private static void viewModel(MatrixStack matrices, HandTransform t, int side) {
		matrices.translate(side * t.x, t.y, t.z);
		if (t.rotation != 0f) rotate(matrices, 0f, 0f, side * t.rotation);
		if (t.scale != 1f) matrices.scale(t.scale, t.scale, t.scale);
	}

	private static void equip(MatrixStack matrices, float age, int side, Rarity rarity) {
		float left = (1f - age) * (1f - age);
		matrices.translate(0f, -0.2f * left, 0f);
		float spin = rarity.ordinal() >= Rarity.LEGENDARY.ordinal() ? side * 360f * (1f - left) : 0f;
		rotate(matrices, -55f * left, spin, side * 60f * left);
	}

	private static void rotate(MatrixStack matrices, float x, float y, float z) {
		matrices.multiply(ROTATION.rotationXYZ(x * RAD, y * RAD, z * RAD));
	}

	/** Звуки осмотра и тяжёлого удара, вызывается раз в тик. */
	public static void soundTick(MinecraftClient client) {
		if (client.player == null) return;
		if (inspecting) {
			int tick = (int) ((System.nanoTime() - inspectStart) / 50_000_000L);
			Skin skin = SkinManager.activeSkin(client.player.getMainHandStack());
			SkinSounds.inspect(skin == null ? InspectAnim.TWIRL : skin.inspect(), tick);
		}
	}
}
