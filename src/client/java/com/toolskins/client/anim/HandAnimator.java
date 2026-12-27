package com.toolskins.client.anim;

import com.toolskins.client.config.HandTransform;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.effect.SkinSounds;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.SwingStyle;
import com.toolskins.client.skin.ToolCategory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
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
	/** Один цикл замах-удар: 9 тиков, удар приходится на 5-й. */
	public static final int STRIKE_TICKS = 9;
	public static final int IMPACT_TICK = 5;
	private static final float STRIKE_SECONDS = STRIKE_TICKS * 0.05f;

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
	private static int inspectTicks;

	private static int mineTicks;
	private static float mineWeight;
	private static float prevMineWeight;
	/** Тики, на которые анимация копания переживает паузу между блоками. */
	private static int mineHold;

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
		boolean attackHeld = client.currentScreen == null && client.options.attackKey.isPressed();
		// После сломанного блока ваниль ждёт 5 тиков: без запаса бур дёргался бы на каждом блоке.
		if (breaking) mineHold = 6;
		else if (mineHold > 0 && attackHeld) mineHold--;
		else mineHold = 0;
		boolean mining = mineHold > 0;
		prevMineWeight = mineWeight;
		if (mining) {
			mineTicks++;
			mineWeight = Math.min(1f, mineWeight + 0.4f);
			inspecting = false;
		} else {
			mineWeight = Math.max(0f, mineWeight - 0.34f);
			if (mineWeight > 0f) mineTicks++;
			else mineTicks = 0;
		}
		// Взмах по воздуху. Удары по мобам приходят из AttackEntityCallback.
		boolean onBlock = client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK;
		if (!mining && !onBlock && attackHeld && client.player.handSwinging && client.player.handSwingTicks == 0) {
			Skin skin = SkinManager.activeSkin(client.player.getMainHandStack());
			if (skin != null) startAttack(skin, false);
		}
	}

	/** Бур (отбойник): модель никогда не вращается. */
	public static boolean isDrill(Skin skin) {
		return skin.swing() == SwingStyle.DRILL;
	}

	/** Копание: у буров перфоратор, у всех остальных замах и удар. */
	public static MineAnim mineOf(Skin skin) {
		return isDrill(skin) ? MineAnim.JACKHAMMER : MineAnim.HEAVY_PICK;
	}

	public static AttackAnim attackOf(Skin skin) {
		return isDrill(skin) && skin.attack() == AttackAnim.SPIN_360 ? AttackAnim.THRUST : skin.attack();
	}

	/** true, пока идёт копание (включая паузу между блоками при зажатой кнопке). */
	public static boolean isMining() {
		return mineHold > 0;
	}

	public static void inspect(Pose p, Skin skin, float raw) {
		inspect(p, skin.inspect(), raw);
		if (isDrill(skin)) p.spinLong = p.spinFlat = 0f;
	}

	public static int mineTicks() {
		return mineTicks;
	}

	public static void startInspect() {
		inspecting = true;
		inspectStart = System.nanoTime();
		inspectTicks = 0;
		attack = AttackAnim.DEFAULT;
	}

	public static void startAttack(Skin skin, boolean crit) {
		inspecting = false;
		AttackAnim next = attackOf(skin);
		if (next == AttackAnim.DEFAULT) return;
		long now = System.nanoTime();
		// Один клик может прийти дважды (callback и тик): второй только добавляет крит.
		if (now - attackStart < 90_000_000L && attack == next) {
			attackCrit |= crit;
			return;
		}
		combo = now - lastAttack > 1_500_000_000L ? 1 : combo + 1;
		lastAttack = now;
		attackStart = now;
		attack = next;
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
		boolean mining = mineWeight > 0f;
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
			SMOOTH[index].reset();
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
			else if (skin == null) inspect(POSE, defaultInspect(stack), u);
			else inspect(POSE, skin, u);
		}
		if (skin != null) {
			float age = (now - equipStart[index]) / (float) EQUIP_NANOS;
			if (age < 1f) equip(matrices, Math.max(0f, age), side, isDrill(skin) ? Rarity.COMMON : skin.rarity());
			if (main && !inspecting) {
				float weight = prevMineWeight + (mineWeight - prevMineWeight) * tickDelta;
				if (weight > 0f) {
					mine(POSE, mineOf(skin), (mineTicks + tickDelta) * 0.05f);
					POSE.weight(weight);
					POSE.direct = true;
				} else if (attackActive()) {
					attack(POSE, attack, (now - attackStart) * 1e-9f / attack.seconds, combo, attackCrit);
				}
			}
		}
		push(matrices, index, now, side, ModelAxes.of(skin == null ? "" : skin.model().getPath()));
	}

	/**
	 * Базовое смещение и наклоны сглаживаются. Полные обороты и вибрация применяются
	 * напрямую: сглаживание отставало больше чем на 180 градусов и крутило модель назад.
	 * Порядок: translate -> rotateY -> rotateX -> rotateZ, вокруг центра модели.
	 */
	private static void push(MatrixStack matrices, int index, long now, int side, float[] axes) {
		Pose c = SMOOTH[index];
		float dt = Math.min((now - smoothTime[index]) * 1e-9f, 0.1f);
		smoothTime[index] = now;
		float k = POSE.direct ? 1f : 1f - (float) Math.exp(-dt * 20f);
		c.x += (POSE.x - c.x) * k;
		c.y += (POSE.y - c.y) * k;
		c.z += (POSE.z - c.z) * k;
		c.rx = wrap(c.rx + wrap(POSE.rx - c.rx) * k);
		c.ry = wrap(c.ry + wrap(POSE.ry - c.ry) * k);
		c.rz = wrap(c.rz + wrap(POSE.rz - c.rz) * k);
		if (POSE.spinning) {
			c.spinY = POSE.spinY;
			c.spinLong = POSE.spinLong;
			c.spinFlat = POSE.spinFlat;
			c.slide = POSE.slide;
		} else { // прерванный оборот докручивается по кратчайшему пути
			c.spinY = wrap(c.spinY) * (1f - k);
			c.spinLong = wrap(c.spinLong) * (1f - k);
			c.spinFlat = wrap(c.spinFlat) * (1f - k);
			c.slide *= 1f - k;
		}
		matrices.translate((c.x + c.slide * axes[0]) * side, c.y + c.slide * axes[1], c.z + c.slide * axes[2]);
		float px = axes[6] * side, py = axes[7], pz = axes[8];
		matrices.translate(px, py, pz);
		ROTATION.rotationYXZ((c.ry + c.spinY) * side * RAD, c.rx * RAD, c.rz * side * RAD);
		// Зеркало для левой руки: у оси вращения меняются знаки y и z.
		if (c.spinLong != 0f) ROTATION.rotateAxis(c.spinLong * RAD, axes[0], axes[1] * side, axes[2] * side);
		if (c.spinFlat != 0f) ROTATION.rotateAxis(c.spinFlat * RAD, axes[3], axes[4] * side, axes[5] * side);
		matrices.multiply(ROTATION);
		matrices.translate(-px, -py, -pz);
	}

	// ------------------------------------------------- математика поз (общая с меню)

	public static void mine(Pose p, HandAnimator.MineAnim anim, float t) {
		p.reset();
		if (anim == MineAnim.JACKHAMMER) { // перфоратор: выдвинут к блоку, бьёт по Z, рукоять не крутится
			set(p, 0.015f * sin(t * 2f * PI * 13f), 0.015f * sin(t * 2f * PI * 17f + 1.3f),
					-0.16f + 0.035f * sin(t * 2f * PI * 9f), -14f, 0f, 0f);
			return;
		}
		float f = frac(t / STRIKE_SECONDS);
		float up = ease(seg(f, 0f, 0.4f)), down = ease(seg(f, 0.4f, 0.56f)), back = ease(seg(f, 0.74f, 1f));
		float rest = 1f - back, recoil = bump(f, 0.56f, 0.82f);
		set(p, 0f, mix(0.14f * up, -0.08f, down) * rest + 0.04f * recoil, mix(0.05f * up, -0.20f, down) * rest,
				mix(42f * up, -55f, down) * rest + 14f * recoil, 0f, 0f);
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
			case 1 -> { // укол: отвод назад и выпад
				float back = bump(t, 0f, 0.3f), stab = bump(t, 0.2f, 0.85f);
				set(p, -0.14f * stab, 0.05f * stab, 0.10f * back - 0.34f * stab, -62f * stab + 8f * back, 0f, 0f);
			}
			case 2 -> // апперкот: снизу вверх
				set(p, -0.10f * w, mix(-0.20f, 0.16f, go) * w, -0.10f * w, mix(-50f, 38f, go) * w, 0f, 12f * w);
			case 3 -> { // двойной разрез: два взмаха крест-накрест
				float half = t < 0.5f ? 0f : 1f;
				float u = seg(t, half * 0.5f, half * 0.5f + 0.5f);
				float d = (half == 0f) == ((combo & 1) == 1) ? 1f : -1f;
				float a = bump(u, 0f, 1f), sweep = ease(u);
				set(p, d * mix(0.14f, -0.22f, sweep) * a, mix(0.10f, -0.10f, sweep) * a, -0.12f * a,
						-28f * a, d * mix(-18f, 22f, sweep) * a, d * mix(-30f, 55f, sweep) * a);
			}
			case 4 -> { // круговой удар вокруг вертикали
				set(p, -0.18f * w, 0.02f * w, -0.14f * w, -30f * w, 0f, 0f);
				p.spinY = ease(seg(t, 0.05f, 0.9f)) * (crit ? 720f : 360f);
				p.spinning = true;
			}
			case 5 -> { // тяжёлый удар сверху
				float up = ease(seg(t, 0f, 0.4f)), down = ease(seg(t, 0.42f, 0.62f)), rest = 1f - ease(seg(t, 0.72f, 1f));
				float shake = bump(t, 0.62f, 0.78f);
				set(p, -0.12f * up * rest, mix(0.14f * up, -0.14f, down) * rest, mix(0.04f * up, -0.20f, down) * rest,
						mix(38f * up, -60f, down) * rest + 5f * shake, 0f, 0f);
			}
			default -> arc(p, t);
		}
	}

	public static void inspect(Pose p, HandAnimator.InspectAnim anim, float raw) {
		p.reset();
		float t = clamp(raw);
		float w = ease(seg(t, 0f, 0.2f)) * (1f - ease(seg(t, 0.8f, 1f)));
		p.spinning = true;
		switch (anim.ordinal()) {
			case 0 -> { // TWIRL: подброс и оборот в плоскости клинка
				float toss = bump(t, 0.2f, 0.78f);
				set(p, -0.16f * w, 0.03f * w + 0.14f * toss, -0.04f * w, 0f, 0f, 0f);
				p.spinFlat = 360f * ease(seg(t, 0.2f, 0.75f));
			}
			case 1 -> { // CHECK_EDGE: кромка под 45 градусов и покачивание
				set(p, -0.22f * w, 0.07f * w, 0.02f * w, -8f * w, 0f, 6f * sin(t * PI * 3f) * w);
				p.spinLong = (45f + 9f * sin(t * PI * 4f)) * w;
			}
			case 2 -> { // REV_UP: вперёд, раскрутка с разгоном и нарастающая дрожь
				float u = seg(t, 0.18f, 0.85f);
				float power = u * (1f - ease(seg(t, 0.85f, 1f)));
				float phase = t * INSPECT_SECONDS * 2f * PI * 13f;
				set(p, -0.24f * w + 0.008f * sin(phase * 1.3f) * power, 0.09f * w, -0.14f * w, -18f * w, 0f, 0f);
				p.spinLong = 1440f * u * u; // ровно 4 оборота: конец совпадает с началом
				p.slide = 0.018f * sin(phase) * power;
			}
			default -> { // FLIP_BALANCE: перехват, только в плоскости предмета
				float toss = bump(t, 0.3f, 0.66f);
				float land = bump(t, 0.66f, 0.82f);
				set(p, -0.12f * w, -0.06f * bump(t, 0.12f, 0.32f) + 0.12f * toss - 0.04f * land, 0f, 0f, 0f, 0f);
				p.spinFlat = -30f * bump(t, 0.1f, 0.34f) + 45f * bump(t, 0.3f, 0.68f) - 10f * land;
			}
		}
	}

	/** Осмотр для предметов без скина. */
	private static InspectAnim defaultInspect(ItemStack stack) {
		ToolCategory category = ToolCategory.of(stack.getItem());
		if (category == null) return InspectAnim.FLIP_BALANCE;
		return switch (category) {
			case SWORD -> InspectAnim.TWIRL;
			case PICKAXE, AXE -> InspectAnim.CHECK_EDGE;
			case SHOVEL, HOE -> InspectAnim.FLIP_BALANCE;
		};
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

	/** Звуки осмотра, вызывается раз в тик. Счётчик тиков: ни один звук не играет дважды. */
	public static void soundTick(MinecraftClient client) {
		if (client.player == null || !inspecting) return;
		ItemStack stack = client.player.getMainHandStack();
		Skin skin = SkinManager.activeSkin(stack);
		if (skin == null) SkinSounds.inspect(defaultInspect(stack), inspectTicks++);
		else SkinSounds.inspect(skin, inspectTicks++);
	}
}
