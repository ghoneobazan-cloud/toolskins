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
	private static final Pose[] SMOOTH = {new Pose(), new Pose()};
	private static final long[] smoothTime = new long[2];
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
			if (u >= 1f || vanillaSwing > 0f) inspecting = false;
			else inspect(POSE, skin == null ? InspectAnim.TWIRL : skin.inspect(), u);
		}
		if (skin != null) {
			float age = (now - equipStart[index]) / (float) EQUIP_NANOS;
			if (age < 1f) equip(matrices, Math.max(0f, age), side, skin.rarity());
			if (main && !inspecting) {
				float weight = prevMineWeight + (mineWeight - prevMineWeight) * tickDelta;
				if (skin.mine() != MineAnim.DEFAULT && weight > 0f) {
					mine(POSE, skin.mine(), (mineTicks + tickDelta) * 0.05f);
					POSE.weight(weight);
				} else if (attackActive()) {
					attack(POSE, attack, (now - attackStart) * 1e-9f / attack.seconds, combo, attackCrit);
				}
			}
		}
		push(matrices, index, now, side);
	}

	/** Поза догоняет цель экспоненциально: прерванная анимация не «телепортирует» модель. */
	private static void push(MatrixStack matrices, int index, long now, int side) {
		Pose c = SMOOTH[index];
		float dt = Math.min((now - smoothTime[index]) * 1e-9f, 0.1f);
		smoothTime[index] = now;
		float k = 1f - (float) Math.exp(-dt * 20f);
		c.x += (POSE.x - c.x) * k;
		c.y += (POSE.y - c.y) * k;
		c.z += (POSE.z - c.z) * k;
		c.rx = wrap(c.rx + wrap(POSE.rx - c.rx) * k);
		c.ry = wrap(c.ry + wrap(POSE.ry - c.ry) * k);
		c.rz = wrap(c.rz + wrap(POSE.rz - c.rz) * k);
		matrices.translate(c.x * side, c.y, c.z);
		rotate(matrices, c.rx, c.ry * side, c.rz * side);
	}

	// ------------------------------------------------- математика поз (общая с меню)

	public static void mine(Pose p, HandAnimator.MineAnim anim, float t) {
		p.reset();
		switch (anim.ordinal()) {
			case 1 -> { // отбойник: быстрые мягкие толчки без вращения по кругу
				float hit = 0.5f - 0.5f * cos(t * 13f);
				set(p, 0.006f * sin(t * 7f), 0.004f * sin(t * 9f), -0.14f - 0.07f * hit,
						-38f - 4f * hit, 0f, 8f * sin(t * 6f));
			}
			case 2 -> { // лазерный рез
				float s = sin(t * PI * 1.8f);
				set(p, 0.10f * s, 0.02f, -0.14f, -28f, -16f * s, 24f);
			}
			case 3 -> { // пила
				float saw = 0.5f - 0.5f * cos(t * 4.5f * 2f * PI);
				float k = bump(frac(t / 0.7f), 0f, 0.3f);
				set(p, -0.06f, 0.03f + 0.04f * k, -0.10f - 0.12f * saw + 0.05f * k,
						-55f + 8f * k, 6f, 6f * k);
			}
			case 4 -> { // тяжёлая кирка: замах, удар, отдача, возврат
				float f = frac(t / 0.75f);
				float up = ease(seg(f, 0f, 0.5f)), down = ease(seg(f, 0.5f, 0.7f)), back = ease(seg(f, 0.74f, 1f));
				float rest = 1f - back, recoil = bump(f, 0.7f, 0.84f);
				set(p, 0f, mix(0.12f * up, -0.07f, down) * rest, mix(0.05f * up, -0.18f, down) * rest,
						mix(38f * up, -52f, down) * rest + 5f * recoil, 0f, 0f);
			}
			default -> arc(p, frac(t / 0.3f));
		}
	}

	private static void arc(Pose p, float f) {
		float s = bump(f, 0f, 1f), e = smooth(s);
		set(p, -0.12f * e, 0.05f * e, -0.08f * e, -45f * e, 0f, 12f * e);
	}

	public static void attack(Pose p, HandAnimator.AttackAnim anim, float raw, int combo, boolean crit) {
		p.reset();
		float t = clamp(raw);
		float w = ease(seg(t, 0f, 0.25f)) * (1f - ease(seg(t, 0.65f, 1f)));
		float go = ease(seg(t, 0.12f, 0.72f));
		switch (anim.ordinal()) {
			case 1 -> set(p, -0.10f * w, 0.04f * w, 0.06f * w - 0.34f * bump(t, 0.15f, 0.8f), -70f * w, 0f, 0f);
			case 2 -> set(p, mix(0.10f, -0.16f, go) * w, mix(-0.18f, 0.12f, go) * w, -0.10f * w,
					mix(-40f, 20f, go) * w, 35f * go * w, mix(-30f, 30f, go) * w);
			case 3 -> {
				float d = (combo & 1) == 1 ? 1f : -1f;
				set(p, -0.10f * w - 0.12f * d * (go - 0.5f) * w, (0.08f - 0.14f * go) * w, -0.12f * w,
						-32f * w, d * mix(-22f, 22f, go) * w, d * mix(-22f, 55f, go) * w);
			}
			case 4 -> {
				float spin = ease(seg(t, 0f, 0.9f));
				set(p, -0.12f * w, 0.04f * w, -0.12f * w, -35f * w, spin * (crit ? 720f : 360f), 12f * w);
			}
			case 5 -> {
				float up = ease(seg(t, 0f, 0.4f)), down = ease(seg(t, 0.42f, 0.62f)), rest = 1f - ease(seg(t, 0.72f, 1f));
				float shake = bump(t, 0.62f, 0.78f);
				set(p, -0.10f * up * rest, mix(0.14f * up, -0.14f, down) * rest, mix(0.04f * up, -0.20f, down) * rest,
						mix(42f * up, -65f, down) * rest + 5f * shake, 0f, 0f);
			}
			default -> arc(p, t);
		}
	}

	public static void inspect(Pose p, HandAnimator.InspectAnim anim, float raw) {
		p.reset();
		float t = clamp(raw);
		float w = ease(seg(t, 0f, 0.2f)) * (1f - ease(seg(t, 0.8f, 1f)));
		switch (anim.ordinal()) {
			case 0 -> set(p, -0.12f * w, 0.04f * w + 0.12f * bump(t, 0.45f, 0.82f), 0f,
					0f, 360f * ease(seg(t, 0.12f, 0.48f)), 360f * ease(seg(t, 0.46f, 0.84f)));
			case 1 -> set(p, -0.16f * w, 0.07f * w, 0.06f * w, 8f * sin(t * PI * 4f) * w,
					(35f + 35f * sin(t * PI * 2f)) * w, 20f * sin(t * PI) * w);
			case 2 -> set(p, -0.12f * w + 0.008f * sin(t * 70f) * w, 0.03f * w, -0.04f * w,
					-45f * w, -20f * w, 720f * ease(seg(t, 0.1f, 0.85f)));
			default -> {
				float flip = ease(seg(t, 0.22f, 0.72f));
				float land = bump(t, 0.72f, 0.86f);
				set(p, -0.12f * w, 0.03f * w + 0.12f * bump(t, 0.22f, 0.72f) - 0.04f * land, 0f,
						-18f * w + 6f * land, 0f, 360f * flip);
			}
		}
	}

	private static void set(Pose p, float x, float y, float z, float rx, float ry, float rz) {
		p.x = x; p.y = y; p.z = z; p.rx = rx; p.ry = ry; p.rz = rz;
	}
	private static float sin(float v) { return (float) Math.sin(v); }
	private static float cos(float v) { return (float) Math.cos(v); }
	private static float clamp(float v) { return v < 0f ? 0f : v > 1f ? 1f : v; }
	private static float frac(float v) { return v - (float) Math.floor(v); }
	private static float seg(float t, float a, float b) { return clamp((t - a) / (b - a)); }
	private static float mix(float a, float b, float t) { return a + (b - a) * t; }
	private static float smooth(float t) { return t * t * (3f - 2f * t); }
	private static float ease(float t) { // easeInOutCubic
		float u = 1f - t;
		return t < 0.5f ? 4f * t * t * t : 1f - 4f * u * u * u;
	}
	/** Плавный горб 0 → 1 → 0 на отрезке [a, b]. */
	private static float bump(float t, float a, float b) {
		float s = sin(seg(t, a, b) * PI);
		return s * s;
	}
	static float wrap(float a) {
		a %= 360f;
		return a > 180f ? a - 360f : a < -180f ? a + 360f : a;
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
