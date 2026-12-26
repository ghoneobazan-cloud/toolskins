package com.toolskins.client.gui;

import com.toolskins.client.anim.HandAnimator;
import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.Pose;
import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.effect.AuraTint;
import com.toolskins.client.effect.SkinSounds;
import com.toolskins.client.skin.Material;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class RpgScreen extends Screen {
	private static final int GRID = 5;
	private static final int PAGE = GRID * GRID;
	private static final int GAP = 3;
	private static final int TEST_NONE = 0, TEST_MINE = 1, TEST_ATTACK = 2, TEST_INSPECT = 3;

	private static ToolCategory category = ToolCategory.PICKAXE;
	private static Material material = Material.ALL;
	private static int page;

	private final KeyBinding openKey;
	private final List<Ui.Button> buttons = new ArrayList<>();
	private final ItemStack[][] previews = new ItemStack[ToolCategory.VALUES.length][];
	private final int[][] order = new int[ToolCategory.VALUES.length][];
	private final Ui.Button[] tabButtons = new Ui.Button[ToolCategory.VALUES.length];
	private final Ui.Button[] materialButtons = new Ui.Button[Material.VALUES.length];
	private final Ui.Button[] profileButtons = new Ui.Button[3];
	private final Ui.Button[] testButtons = new Ui.Button[3];
	private Ui.Button defaultButton;
	private Ui.Button inheritButton;
	private Ui.Button glintButton;
	private Ui.Button animationButton;
	private Ui.Button particleButton;
	private Ui.Button soundButton;
	private Ui.Button pageButton;

	private int top, bottom, leftW, rightX, rightW, cell, gridX;

	private ItemStack inspected = ItemStack.EMPTY;
	private Skin inspectedSkin;
	private int inspectedColor = Ui.EMERALD;
	/** 0 имя, 1 редкость, 2..5 бейджи анимаций. */
	private final OrderedText[] lines = new OrderedText[6];
	private final int[] lineWidths = new int[6];

	private final ModelPreview model = new ModelPreview();
	private final Pose pose = new Pose();
	private final long opened = System.nanoTime();
	private int test = TEST_NONE;
	private long testStart;
	private int testTicks;

	public RpgScreen(KeyBinding openKey) {
		super(Text.translatable("screen.toolskins.title"));
		this.openKey = openKey;
		for (ToolCategory c : ToolCategory.VALUES) {
			int count = SkinManager.count(c);
			int[] sorted = new int[count];
			int n = 0;
			for (int rarity = 4; rarity >= 0; rarity--) {
				for (int i = 1; i <= count; i++) {
					if (SkinManager.skin(c, i).rarity().ordinal() == rarity) sorted[n++] = i;
				}
			}
			order[c.ordinal()] = sorted;
			ItemStack[] stacks = new ItemStack[count];
			for (int i = 0; i < count; i++) {
				ItemStack stack = new ItemStack(c.previewItem());
				stack.set(DataComponentTypes.ITEM_MODEL, SkinManager.skin(c, i + 1).model());
				stacks[i] = stack;
			}
			previews[c.ordinal()] = stacks;
		}
	}

	@Override
	protected void init() {
		buttons.clear();
		int tabs = ToolCategory.VALUES.length;
		int tabW = (width - 8 - (tabs - 1) * 2) / tabs;
		for (ToolCategory c : ToolCategory.VALUES) {
			tabButtons[c.ordinal()] = add(4 + c.ordinal() * (tabW + 2), 4, tabW, 18, () -> {
				category = c;
				page = 0;
				refresh();
			}).label(textRenderer, Text.translatable("tab.toolskins." + c.id()));
		}
		int count = Material.VALUES.length;
		int size = Math.min(40, (width - 8 - (count - 1) * 2) / count);
		int start = (width - (size * count + (count - 1) * 2)) / 2;
		for (Material m : Material.VALUES) {
			Ui.Button button = add(start + m.ordinal() * (size + 2), 24, size, 20, () -> {
				material = m;
				refresh();
			});
			if (m.icon() == null) button.label(textRenderer, Text.translatable("material.toolskins." + m.id()));
			else button.icon = new ItemStack(m.icon());
			materialButtons[m.ordinal()] = button;
		}

		int columns = (width - 8 - 15) / 6 >= 66 ? 6 : 3;
		int rows = 6 / columns;
		int barW = (width - 8 - (columns - 1) * 3) / columns;
		int barY = height - rows * 20 - 1;
		glintButton = bar(0, columns, barW, barY, () -> {
			SkinConfig.glint = SkinConfig.glint.next();
			refresh();
		});
		animationButton = bar(1, columns, barW, barY, () -> {
			SkinConfig.animations = !SkinConfig.animations;
			refresh();
		});
		particleButton = bar(2, columns, barW, barY, () -> {
			SkinConfig.particles = !SkinConfig.particles;
			refresh();
		});
		soundButton = bar(3, columns, barW, barY, () -> {
			SkinConfig.sounds = !SkinConfig.sounds;
			refresh();
		});
		bar(4, columns, barW, barY, () -> client.setScreen(new ViewModelScreen(this)))
				.label(textRenderer, Text.translatable("button.toolskins.hands"));
		bar(5, columns, barW, barY, this::close)
				.label(textRenderer, Text.translatable("button.toolskins.done"));

		top = 48;
		bottom = barY - 3;
		rightW = Math.max(130, Math.min(170, width * 36 / 100));
		rightX = width - 4 - rightW;
		leftW = rightX - 8;
		int free = bottom - top - 24;
		cell = Math.min((leftW - 8 - 12) / GRID, (free - 4 - 12) / GRID);
		cell = Math.max(19, Math.min(36, cell));
		gridX = 4 + (leftW - (GRID * cell + 12)) / 2;

		int arrow = 20;
		add(8, bottom - 21, arrow, 18, () -> turn(-1)).label(textRenderer, Text.literal("<"));
		pageButton = add(8 + arrow + 2, bottom - 21, leftW - 8 - (arrow + 2) * 2, 18, this::random);
		add(leftW - arrow, bottom - 21, arrow, 18, () -> turn(1)).label(textRenderer, Text.literal(">"));

		int inner = rightW - 8;
		int profileW = (inner - 4) / 3;
		for (int i = 0; i < 3; i++) {
			int profile = i;
			profileButtons[i] = add(rightX + 4 + i * (profileW + 2), bottom - 21, profileW, 18, () -> {
				SkinManager.setActiveProfile(profile);
				refresh();
			}).label(textRenderer, Text.translatable("button.toolskins.profile", profile + 1));
		}
		int half = (inner - 2) / 2;
		defaultButton = add(rightX + 4, bottom - 41, half, 18, () -> choose(0))
				.label(textRenderer, Text.translatable("button.toolskins.default"));
		inheritButton = add(rightX + 6 + half, bottom - 41, half, 18, () -> choose(SkinManager.INHERIT))
				.label(textRenderer, Text.translatable("button.toolskins.inherit"));

		String[] tests = {"mine", "attack", "inspect"};
		for (int i = 0; i < 3; i++) {
			int kind = i + 1;
			testButtons[i] = add(rightX + 4 + i * (profileW + 2), bottom - 60, profileW, 17, () -> startTest(kind))
					.label(textRenderer, Text.translatable("button.toolskins.test." + tests[i]));
		}
		refresh();
	}

	private Ui.Button add(int x, int y, int w, int h, Runnable action) {
		Ui.Button button = new Ui.Button(x, y, w, h, action);
		buttons.add(button);
		return button;
	}

	private Ui.Button bar(int index, int columns, int w, int y, Runnable action) {
		return add(4 + index % columns * (w + 3), y + index / columns * 20, w, 18, action);
	}

	private int pages() {
		return (SkinManager.count(category) + PAGE - 1) / PAGE;
	}

	private void turn(int step) {
		page = Math.floorMod(page + step, pages());
		refresh();
	}

	private void choose(int number) {
		SkinManager.bind(category, material, number);
		test = TEST_NONE;
		refresh();
	}

	private void random() {
		int current = SkinManager.effective(category, material);
		int count = SkinManager.count(category);
		int number = 1 + ThreadLocalRandom.current().nextInt(current > 0 ? count - 1 : count);
		if (current > 0 && number >= current) number++;
		choose(number);
	}

	private void startTest(int kind) {
		if (inspectedSkin == null) return;
		test = kind;
		testStart = System.nanoTime();
		testTicks = 0;
		if (kind == TEST_ATTACK) SkinSounds.attack(inspectedSkin.attack());
	}

	@Override
	public void tick() {
		if (test == TEST_NONE || inspectedSkin == null) return;
		if (test == TEST_MINE) SkinSounds.mine(inspectedSkin.mine(), testTicks);
		else if (test == TEST_INSPECT) SkinSounds.inspect(inspectedSkin.inspect(), testTicks);
		else if (testTicks == attackCycleTicks()) SkinSounds.attack(inspectedSkin.attack());
		testTicks++;
	}

	private int attackCycleTicks() {
		float seconds = inspectedSkin.attack() == AttackAnim.DEFAULT ? 0.3f : inspectedSkin.attack().seconds;
		return (int) Math.ceil((seconds + 0.25f) * 20f);
	}

	private void refresh() {
		page = Math.min(page, pages() - 1);
		int profile = SkinManager.activeProfile();
		for (ToolCategory c : ToolCategory.VALUES) tabButtons[c.ordinal()].selected = c == category;
		for (Material m : Material.VALUES) {
			Ui.Button button = materialButtons[m.ordinal()];
			button.selected = m == material;
			button.marked = m != Material.ALL && SkinManager.binding(profile, category, m) != SkinManager.INHERIT;
		}
		for (int i = 0; i < 3; i++) profileButtons[i].selected = i == profile;
		int bound = SkinManager.binding(profile, category, material);
		int number = SkinManager.effective(category, material);
		boolean inherited = bound == SkinManager.INHERIT;
		defaultButton.selected = bound == 0;
		inheritButton.visible = material != Material.ALL;
		inheritButton.selected = inherited;
		pageButton.label(textRenderer, Text.translatable("button.toolskins.random_page", page + 1, pages()));

		inspected = new ItemStack(category.item(material));
		inspectedSkin = number > 0 ? SkinManager.skin(category, number) : null;
		for (Ui.Button button : testButtons) button.visible = inspectedSkin != null;
		if (inspectedSkin == null) {
			inspected.set(DataComponentTypes.CUSTOM_MODEL_DATA,
					new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of()));
			inspectedColor = Ui.EMERALD;
			test = TEST_NONE;
			model.load(null);
			line(0, Text.translatable("status.toolskins.default"));
			line(1, inherited ? Text.translatable("status.toolskins.inherited") : Text.literal(""));
			for (int i = 2; i < lines.length; i++) line(i, Text.literal(""));
		} else {
			Skin skin = inspectedSkin;
			inspected.set(DataComponentTypes.ITEM_MODEL, skin.model());
			if (SkinConfig.glint == GlintMode.ON) inspected.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
			inspectedColor = skin.rarity().color();
			model.load(skin.model());
			line(0, Text.translatable("skin.toolskins." + skin.model().getPath()));
			Text rarity = Text.translatable("rarity.toolskins." + lower(skin.rarity()));
			line(1, inherited ? Text.translatable("status.toolskins.rarity_inherited", rarity) : rarity);
			line(2, Text.translatable("badge.toolskins.attack",
					Text.translatable("attack.toolskins." + lower(skin.attack()))));
			line(3, Text.translatable("badge.toolskins.mine",
					Text.translatable("mine.toolskins." + lower(skin.mine()))));
			line(4, Text.translatable("badge.toolskins.inspect",
					Text.translatable("inspect.toolskins." + lower(skin.inspect()))));
			line(5, Text.translatable("badge.toolskins.glint",
					Text.translatable("aura.toolskins." + lower(glint(skin)))));
		}
		glintButton.label(textRenderer, Text.translatable("button.toolskins.glint." + lower(SkinConfig.glint)));
		toggle(animationButton, "animations", SkinConfig.animations);
		toggle(particleButton, "particles", SkinConfig.particles);
		toggle(soundButton, "sounds", SkinConfig.sounds);
	}

	private static GlintMode glint(Skin skin) {
		return SkinConfig.glint == GlintMode.AUTO ? skin.glint() : SkinConfig.glint;
	}

	private static String lower(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	private void toggle(Ui.Button button, String name, boolean on) {
		button.selected = on;
		button.label(textRenderer, Text.translatable("button.toolskins." + name + (on ? ".on" : ".off")));
	}

	private void line(int index, Text text) {
		int max = index < 2 ? rightW - 8 : (rightW - 8) / 2 - 4;
		lines[index] = Text.literal(textRenderer.trimToWidth(text.getString(), max)).asOrderedText();
		lineWidths[index] = textRenderer.getWidth(lines[index]);
	}

	/** Свой фон без размытия. */
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, width, height, Ui.BG);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		Ui.panel(context, 4, top, leftW, bottom - top);
		Ui.panel(context, rightX, top, rightW, bottom - top);
		renderGrid(context, mouseX, mouseY);
		renderInspector(context);
		for (int i = 0; i < buttons.size(); i++) buttons.get(i).draw(context, textRenderer, mouseX, mouseY);
	}

	private void renderGrid(DrawContext context, int mouseX, int mouseY) {
		int c = category.ordinal();
		int current = SkinManager.effective(category, material);
		int first = page * PAGE;
		for (int i = 0; i < PAGE && first + i < order[c].length; i++) {
			int number = order[c][first + i];
			int x = gridX + i % GRID * (cell + GAP);
			int y = top + 4 + i / GRID * (cell + GAP);
			int color = SkinManager.skin(category, number).rarity().color();
			boolean hover = mouseX >= x && mouseX < x + cell && mouseY >= y && mouseY < y + cell;
			context.fill(x, y, x + cell, y + cell, number == current ? Ui.ACTIVE : hover ? Ui.SLOT_HOVER : Ui.SLOT);
			Ui.border(context, x, y, cell, cell, color);
			if (number == current) Ui.border(context, x - 1, y - 1, cell + 2, cell + 2, Ui.GOLD);
			// без владельца: перелив в сетке статичен и не засоряет атлас иконок
			context.drawItemWithoutEntity(previews[c][number - 1], x + (cell - 16) / 2, y + (cell - 16) / 2);
		}
	}

	private void renderInspector(DrawContext context) {
		int x = rightX + 5;
		int y = top + 4;
		int w = rightW - 10;
		int textTop = bottom - 104;
		int h = Math.max(20, textTop - y - 2);
		context.fill(x, y, x + w, y + h, Ui.SLOT);
		Ui.border(context, x, y, w, h, inspectedColor);

		float time = (System.nanoTime() - opened) * 1e-9f;
		float cx = x + w / 2f;
		float size = Math.min(w * 0.7f, h * 0.78f);
		float cy = y + h * 0.46f;

		context.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
		pedestal(context, cx, y + h - 8f, Math.min(w * 0.36f, size * 0.6f), time);

		updatePose();
		boolean testing = test != TEST_NONE;
		float yaw = testing ? 55f : (time * 45f) % 360f;
		if (!model.isEmpty() && inspectedSkin != null) {
			GlintMode mode = glint(inspectedSkin);
			int tint = mode.isAura() ? AuraTint.color(mode, (time * 0.5f) % 1f) : 0xFFFFFFFF;
			model.draw(context, cx, cy, size, yaw, 12f, pose, tint);
		} else {
			flat(context, cx, cy, Math.max(1f, size / 18f), size);
		}
		context.disableScissor();

		for (int i = 0; i < 2; i++) {
			context.drawTextWithShadow(textRenderer, lines[i], rightX + (rightW - lineWidths[i]) / 2,
					textTop + i * 10, i == 0 ? Ui.TEXT : inspectedColor);
		}
		for (int i = 2; i < lines.length; i++) {
			if (inspectedSkin == null) break;
			int bw = (rightW - 10) / 2;
			int bx = rightX + 4 + (i - 2) % 2 * (bw + 2);
			int by = textTop + 20 + (i - 2) / 2 * 11;
			context.fill(bx, by, bx + bw, by + 10, Ui.ACTIVE);
			context.drawTextWithShadow(textRenderer, lines[i], bx + (bw - lineWidths[i]) / 2, by + 1, Ui.TEXT);
		}
	}

	private void updatePose() {
		pose.reset();
		if (test == TEST_NONE || inspectedSkin == null) return;
		float t = (System.nanoTime() - testStart) * 1e-9f;
		if (test == TEST_MINE) {
			if (t >= 3f) test = TEST_NONE;
			else HandAnimator.mine(pose, inspectedSkin.mine(), t);
		} else if (test == TEST_INSPECT) {
			if (t >= HandAnimator.INSPECT_SECONDS) test = TEST_NONE;
			else HandAnimator.inspect(pose, inspectedSkin.inspect(), t / HandAnimator.INSPECT_SECONDS);
		} else {
			// два удара подряд, чтобы было видно комбо
			AttackAnim anim = inspectedSkin.attack();
			float seconds = anim == AttackAnim.DEFAULT ? 0.3f : anim.seconds;
			float cycle = attackCycleTicks() / 20f;
			int hit = (int) (t / cycle);
			if (hit >= 2) test = TEST_NONE;
			else HandAnimator.attack(pose, anim, (t - hit * cycle) / seconds, hit + 1, false);
		}
	}

	/** Вращающийся 2D-постамент. */
	private void pedestal(DrawContext context, float cx, float cy, float radius, float time) {
		Matrix3x2fStack matrices = context.getMatrices();
		matrices.pushMatrix();
		matrices.translate(cx, cy);
		int ry = Math.max(3, (int) (radius * 0.22f));
		for (int dy = -ry; dy <= ry; dy++) {
			float k = dy / (ry + 0.5f);
			int half = (int) (radius * Math.sqrt(1f - k * k));
			context.fill(-half, dy, half, dy + 1, dy > ry / 2 ? 0xFF0C1014 : 0xFF1D2730);
		}
		for (int i = 0; i < 12; i++) {
			double a = i * Math.PI / 6.0 + time * 0.9;
			int px = (int) (Math.cos(a) * radius * 0.86);
			int py = (int) (Math.sin(a) * ry * 0.82);
			int alpha = py > 0 ? 0xFF000000 : 0x70000000;
			context.fill(px - 1, py, px + 1, py + 1, alpha | inspectedColor & 0xFFFFFF);
		}
		matrices.popMatrix();
	}

	/** Плоские модели (без элементов) и обычный вид предмета. */
	private void flat(DrawContext context, float cx, float cy, float scale, float size) {
		Matrix3x2fStack matrices = context.getMatrices();
		matrices.pushMatrix();
		matrices.translate(cx + (pose.x + pose.z * 0.6f) * size * 0.6f, cy - pose.y * size * 0.6f);
		matrices.rotate(-(float) Math.toRadians(pose.rz + pose.rx * 0.6f));
		float squash = (float) Math.cos(Math.toRadians(pose.ry));
		matrices.scale(scale * (Math.abs(squash) < 0.08f ? 0.08f : squash), scale);
		context.drawItem(inspected, -8, -8);
		matrices.popMatrix();
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return super.mouseClicked(click, doubled);
		for (int i = 0; i < buttons.size(); i++) {
			Ui.Button button = buttons.get(i);
			if (button.contains(click.x(), click.y())) {
				button.action.run();
				return true;
			}
		}
		int x = (int) click.x() - gridX;
		int y = (int) click.y() - (top + 4);
		int step = cell + GAP;
		if (x >= 0 && y >= 0 && x / step < GRID && y / step < GRID && x % step < cell && y % step < cell) {
			int index = page * PAGE + y / step * GRID + x / step;
			if (index < order[category.ordinal()].length) {
				choose(order[category.ordinal()][index]);
				return true;
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (openKey.matchesKey(input)) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public void removed() {
		SkinConfig.save();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
