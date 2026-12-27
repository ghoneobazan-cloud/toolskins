package com.toolskins.client.gui;

import com.toolskins.client.anim.HandAnimator;
import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.Pose;
import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.config.Stats;
import com.toolskins.client.effect.AuraTint;
import com.toolskins.client.effect.SkinSounds;
import com.toolskins.client.skin.CustomSkins;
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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class RpgScreen extends Screen {
	private static final int GAP = 3;
	private static final int TEST_NONE = 0, TEST_MINE = 1, TEST_ATTACK = 2, TEST_INSPECT = 3;

	private static ToolCategory category = ToolCategory.PICKAXE;
	private static Material material = Material.ALL;
	private static int page;
	/** Вкладка: false = 3D модели, true = 2D классика. */
	private static boolean flatMode;
	/** 2D: все 50 скинов сразу, строка на категорию. */
	private static boolean showAll;
	private static final int ALL_COLS = 10;

	/** Первый экран: только кнопки-иконки инструментов. */
	private boolean home = true;
	private final OrderedText[] homeLabels = new OrderedText[ToolCategory.VALUES.length];
	private final int[] homeLabelWidths = new int[ToolCategory.VALUES.length];
	private int homeX, homeY, homeW;
	private int gap = GAP;
	private Ui.Button skinSoundButton;
	private Ui.Button skinParticleButton;

	private final KeyBinding openKey;
	private final List<Ui.Button> buttons = new ArrayList<>();
	private final ItemStack[][] previews = new ItemStack[ToolCategory.VALUES.length][];
	private final ItemStack[] customPreviews = new ItemStack[ToolCategory.VALUES.length];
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
	private Ui.Button mode3dButton;
	private Ui.Button mode2dButton;
	private Ui.Button tryButton;
	private int cols, rows, panelW, panelBottom;
	private OrderedText statLine;
	private int statWidth;

	private int gridTop, bottom, leftW, rightX, rightW, cell, gridX;

	private ItemStack inspected = ItemStack.EMPTY;
	private Skin inspectedSkin;
	private int inspectedColor = Ui.COPPER;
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
			ItemStack[] stacks = new ItemStack[count];
			for (int i = 0; i < count; i++) {
				ItemStack stack = new ItemStack(c.previewItem());
				stack.set(DataComponentTypes.ITEM_MODEL, SkinManager.skin(c, i + 1).model());
				stacks[i] = stack;
			}
			previews[c.ordinal()] = stacks;
			ItemStack custom = new ItemStack(c.previewItem());
			custom.set(DataComponentTypes.ITEM_MODEL, SkinManager.skin(c, SkinManager.CUSTOM).model());
			customPreviews[c.ordinal()] = custom;
		}
	}

	/** Номера скинов текущей вкладки: свой рисунок, затем по убыванию редкости. */
	private void sortSkins() {
		for (ToolCategory c : ToolCategory.VALUES) {
			int count = SkinManager.count(c);
			int[] sorted = new int[count + 1];
			int n = 0;
			if (flatMode && CustomSkins.has(c)) sorted[n++] = SkinManager.CUSTOM;
			for (int rarity = 4; rarity >= 0; rarity--) {
				for (int i = 1; i <= count; i++) {
					Skin skin = SkinManager.skin(c, i);
					if (skin.flat() == flatMode && skin.rarity().ordinal() == rarity) sorted[n++] = i;
				}
			}
			order[c.ordinal()] = Arrays.copyOf(sorted, n);
		}
	}

	private ItemStack preview(ToolCategory c, int number) {
		return number == SkinManager.CUSTOM ? customPreviews[c.ordinal()] : previews[c.ordinal()][number - 1];
	}

	@Override
	protected void init() {
		buttons.clear();
		sortSkins();
		test = TEST_NONE;
		if (home) {
			initHome();
			return;
		}
		// боковой свиток: справа остаётся виден мир
		panelW = Math.min(width - 4, Math.max(300, Math.min(360, width * 70 / 100)));
		panelBottom = height - 2;
		leftW = panelW * 55 / 100;
		rightX = 2 + leftW;
		rightW = panelW - leftW - 6;
		int inner = leftW - 8;

		int modeW = Math.min(76, (panelW - 70) / 2);
		mode2dButton = add(panelW - modeW - 8, 8, modeW, 14, () -> mode(true))
				.label(textRenderer, Text.translatable("button.toolskins.mode.2d"));
		mode3dButton = add(panelW - modeW * 2 - 10, 8, modeW, 14, () -> mode(false))
				.label(textRenderer, Text.translatable("button.toolskins.mode.3d"));

		int tabs = ToolCategory.VALUES.length;
		int tabW = (inner - (tabs - 1) * 2) / tabs;
		for (ToolCategory c : ToolCategory.VALUES) {
			Ui.Button tab = add(8 + c.ordinal() * (tabW + 2), 25, tabW, 18, () -> {
				category = c;
				page = 0;
				showAll = false;
				init();
			});
			tab.icon = new ItemStack(c.previewItem());
			tabButtons[c.ordinal()] = tab;
		}
		int count = Material.VALUES.length;
		int size = (inner - (count - 1)) / count;
		for (Material m : Material.VALUES) {
			Ui.Button button = add(8 + m.ordinal() * (size + 1), 45, size, 18, () -> {
				material = m;
				refresh();
			});
			if (m.icon() == null) button.label(textRenderer, Text.translatable("material.toolskins." + m.id()));
			else button.icon = new ItemStack(m.icon());
			materialButtons[m.ordinal()] = button;
		}

		int barW = (panelW - 16 - 9) / 4;
		int barY = panelBottom - 6 - 33;
		glintButton = bar(0, barW, barY, () -> {
			SkinConfig.glint = SkinConfig.glint.next();
			refresh();
		});
		animationButton = bar(1, barW, barY, () -> {
			SkinConfig.animations = !SkinConfig.animations;
			refresh();
		});
		particleButton = bar(2, barW, barY, () -> {
			SkinConfig.particles = !SkinConfig.particles;
			refresh();
		});
		soundButton = bar(3, barW, barY, () -> {
			SkinConfig.sounds = !SkinConfig.sounds;
			refresh();
		});
		bar(4, barW, barY, () -> client.setScreen(new ViewModelScreen(this)))
				.label(textRenderer, Text.translatable("button.toolskins.hands"));
		bar(5, barW, barY, () -> client.setScreen(new PixelEditorScreen(this, category, material)))
				.label(textRenderer, Text.translatable("button.toolskins.draw"));
		tryButton = bar(6, barW, barY, this::tryOn)
				.label(textRenderer, Text.translatable("button.toolskins.try"));
		bar(7, barW, barY, this::close)
				.label(textRenderer, Text.translatable("button.toolskins.done"));

		bottom = barY - 2;
		gridTop = 66;
		int free = bottom - gridTop - 18;
		cell = Math.max(19, Math.min(30, (free - 4 * GAP) / 5));
		rows = Math.max(1, Math.min(5, (free + GAP) / (cell + GAP)));
		cols = Math.max(3, Math.min(6, (inner + GAP) / (cell + GAP)));
		gap = GAP;
		if (allView()) {
			gap = 1;
			cols = ALL_COLS;
			rows = ToolCategory.VALUES.length;
			cell = Math.max(10, Math.min((inner - (cols - 1)) / cols, (bottom - gridTop - rows) / rows));
		}
		gridX = 8 + (inner - (cols * (cell + gap) - gap)) / 2;

		Ui.Button prev = add(8, bottom - 16, 20, 15, () -> turn(-1)).label(textRenderer, Text.literal("<"));
		pageButton = add(30, bottom - 16, inner - 44, 15, this::random);
		Ui.Button next = add(8 + inner - 20, bottom - 16, 20, 15, () -> turn(1)).label(textRenderer, Text.literal(">"));
		prev.visible = next.visible = pageButton.visible = !allView();

		int third = (rightW - 4) / 3;
		for (int i = 0; i < 3; i++) {
			int profile = i;
			profileButtons[i] = add(rightX + i * (third + 2), bottom - 15, third, 14, () -> {
				SkinManager.setActiveProfile(profile);
				refresh();
			}).label(textRenderer, Text.translatable("button.toolskins.profile", profile + 1));
		}
		int half = (rightW - 2) / 2;
		defaultButton = add(rightX, bottom - 31, half, 14, () -> choose(0))
				.label(textRenderer, Text.translatable("button.toolskins.default"));
		inheritButton = add(rightX + 2 + half, bottom - 31, half, 14, () -> choose(SkinManager.INHERIT))
				.label(textRenderer, Text.translatable("button.toolskins.inherit"));
		String[] tests = {"mine", "attack", "inspect"};
		for (int i = 0; i < 3; i++) {
			int kind = i + 1;
			testButtons[i] = add(rightX + i * (third + 2), bottom - 47, third, 14, () -> startTest(kind))
					.label(textRenderer, Text.translatable("button.toolskins.test." + tests[i]));
		}
		int halfFx = (rightW - 2) / 2;
		skinSoundButton = add(rightX, bottom - 63, halfFx, 14, () -> {
			if (inspectedSkin != null) SkinConfig.cycleSound(inspectedSkin.model().getPath());
			refresh();
		});
		skinParticleButton = add(rightX + 2 + halfFx, bottom - 63, halfFx, 14, () -> {
			if (inspectedSkin != null) SkinConfig.cycleParticle(inspectedSkin.model().getPath());
			refresh();
		});
		refresh();
	}

	private void initHome() {
		int tabs = ToolCategory.VALUES.length;
		int w = Math.min(44, (width - 24) / tabs - 4);
		homeW = tabs * (w + 4) + 12;
		homeX = (width - homeW) / 2;
		homeY = (height - 76) / 2;
		for (ToolCategory c : ToolCategory.VALUES) {
			int i = c.ordinal();
			Ui.Button button = add(homeX + 8 + i * (w + 4), homeY + 26, w, 30, () -> {
				category = c;
				showAll = false;
				page = 0;
				home = false;
				init();
			});
			button.icon = new ItemStack(c.previewItem());
			homeLabels[i] = Text.literal(textRenderer.trimToWidth(
					Text.translatable("tab.toolskins." + c.id()).getString(), w + 3)).asOrderedText();
			homeLabelWidths[i] = textRenderer.getWidth(homeLabels[i]);
		}
	}

	private boolean allView() {
		return flatMode && showAll;
	}

	private void mode(boolean flat) {
		flatMode = flat;
		showAll = flat;
		page = 0;
		init();
	}

	private void tryOn() {
		if (inspectedSkin != null) {
			client.setScreen(new TryOnScreen(this, category, inspectedSkin));
		}
	}

	private Ui.Button add(int x, int y, int w, int h, Runnable action) {
		Ui.Button button = new Ui.Button(x, y, w, h, action);
		buttons.add(button);
		return button;
	}

	private Ui.Button bar(int index, int w, int y, Runnable action) {
		return add(8 + index % 4 * (w + 3), y + index / 4 * 17, w, 15, action);
	}

	private int pages() {
		if (allView()) return 1;
		return Math.max(1, (order[category.ordinal()].length + cols * rows - 1) / (cols * rows));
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
		int[] list = order[category.ordinal()];
		if (list.length > 0) choose(list[ThreadLocalRandom.current().nextInt(list.length)]);
	}

	private void startTest(int kind) {
		if (inspectedSkin == null) return;
		test = kind;
		testStart = System.nanoTime();
		testTicks = 0;
		if (kind == TEST_ATTACK) SkinSounds.attack(inspectedSkin);
	}

	@Override
	public void tick() {
		if (test == TEST_NONE || inspectedSkin == null) return;
		if (test == TEST_MINE) SkinSounds.mine(inspectedSkin, testTicks);
		else if (test == TEST_INSPECT) SkinSounds.inspect(inspectedSkin, testTicks);
		else if (testTicks == attackCycleTicks()) SkinSounds.attack(inspectedSkin);
		testTicks++;
	}

	private int attackCycleTicks() {
		float seconds = HandAnimator.attackOf(inspectedSkin) == AttackAnim.DEFAULT ? 0.3f : HandAnimator.attackOf(inspectedSkin).seconds;
		return (int) Math.ceil((seconds + 0.25f) * 20f);
	}

	private void refresh() {
		page = Math.min(page, pages() - 1);
		int profile = SkinManager.activeProfile();
		for (ToolCategory c : ToolCategory.VALUES) tabButtons[c.ordinal()].selected = !allView() && c == category;
		mode3dButton.selected = !flatMode;
		mode2dButton.selected = flatMode;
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
		tryButton.visible = inspectedSkin != null;
		skinSoundButton.visible = skinParticleButton.visible = inspectedSkin != null;
		if (inspectedSkin != null) {
			String skinId = inspectedSkin.model().getPath();
			skinSoundButton.label(textRenderer, Text.translatable("button.toolskins.skin_sound",
					Text.translatable("sound.toolskins." + lower(SkinConfig.soundMode(skinId)))));
			skinParticleButton.label(textRenderer, Text.translatable("button.toolskins.skin_fx",
					Text.translatable("fx.toolskins." + lower(SkinConfig.particleMode(skinId)))));
		}
		String stat = "";
		if (inspectedSkin != null) {
			String id = inspectedSkin.model().getPath();
			stat = Text.translatable("status.toolskins.stats", Stats.get(id, 0), Stats.get(id, 1)).getString();
		}
		statLine = Text.literal(textRenderer.trimToWidth(stat, rightW)).asOrderedText();
		statWidth = textRenderer.getWidth(statLine);
		if (inspectedSkin == null) {
			inspected.set(DataComponentTypes.CUSTOM_MODEL_DATA,
					new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of()));
			inspectedColor = Ui.COPPER;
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
					Text.translatable("attack.toolskins." + lower(HandAnimator.attackOf(skin)))));
			line(3, Text.translatable("badge.toolskins.mine",
					Text.translatable("mine.toolskins." + lower(HandAnimator.mineOf(skin)))));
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
		int max = index < 2 ? rightW : rightW / 2 - 3;
		lines[index] = Text.literal(textRenderer.trimToWidth(text.getString(), max)).asOrderedText();
		lineWidths[index] = textRenderer.getWidth(lines[index]);
	}

	/** Без затемнения и размытия: мир справа остаётся виден. */
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		if (home) {
			Ui.panel(context, homeX, homeY, homeW, 76);
			context.drawText(textRenderer, title, homeX + (homeW - textRenderer.getWidth(title)) / 2,
					homeY + 12, Ui.INK, false);
			for (int i = 0; i < buttons.size(); i++) {
				Ui.Button button = buttons.get(i);
				button.draw(context, textRenderer, mouseX, mouseY);
				context.drawText(textRenderer, homeLabels[i], button.x + (button.w - homeLabelWidths[i]) / 2,
						homeY + 60, Ui.INK, false);
			}
			return;
		}
		Ui.panel(context, 2, 2, panelW, panelBottom - 2);
		Ui.runes(context, 12, 12, Math.max(0, (mode3dButton.x - 18) / 6), Ui.INK);
		renderGrid(context, mouseX, mouseY);
		renderInspector(context);
		for (int i = 0; i < buttons.size(); i++) buttons.get(i).draw(context, textRenderer, mouseX, mouseY);
	}

	private void renderGrid(DrawContext context, int mouseX, int mouseY) {
		if (allView()) {
			for (int r = 0; r < ToolCategory.VALUES.length; r++) {
				ToolCategory c = ToolCategory.VALUES[r];
				int[] list = order[r];
				int current = SkinManager.effective(c, material);
				int column = 0;
				for (int i = 0; i < list.length && column < ALL_COLS; i++) {
					if (list[i] == SkinManager.CUSTOM) continue;
					slot(context, c, list[i], current, column++, r, mouseX, mouseY);
				}
			}
			return;
		}
		int[] list = order[category.ordinal()];
		int current = SkinManager.effective(category, material);
		int per = cols * rows;
		int first = page * per;
		for (int i = 0; i < per && first + i < list.length; i++) {
			slot(context, category, list[first + i], current, i % cols, i / cols, mouseX, mouseY);
		}
	}

	private void slot(DrawContext context, ToolCategory c, int number, int current, int column, int row,
			int mouseX, int mouseY) {
		int x = gridX + column * (cell + gap);
		int y = gridTop + row * (cell + gap);
		int color = SkinManager.skin(c, number).rarity().color();
		boolean hover = mouseX >= x && mouseX < x + cell && mouseY >= y && mouseY < y + cell;
		context.fill(x, y, x + cell, y + cell, number == current ? Ui.ACTIVE : hover ? Ui.SLOT_HOVER : Ui.SLOT);
		Ui.border(context, x, y, cell, cell, number == current ? Ui.GOLD : color);
		float scale = Math.min(1f, (cell - 2) / 16f);
		Matrix3x2fStack matrices = context.getMatrices();
		matrices.pushMatrix();
		matrices.translate(x + cell / 2f, y + cell / 2f);
		matrices.scale(scale, scale);
		// без владельца: перелив в сетке статичен и не засоряет атлас иконок
		context.drawItemWithoutEntity(preview(c, number), -8, -8);
		matrices.popMatrix();
	}

	private void renderInspector(DrawContext context) {
		int x = rightX;
		int y = 25;
		int w = rightW;
		int textTop = bottom - 95;
		// бейджи анимаций показываются, только если хватает высоты
		boolean badges = inspectedSkin != null && textTop - y > 66;
		int h = Math.max(12, textTop - y - 2 - (badges ? 22 : 0));
		context.fill(x, y, x + w, y + h, Ui.IRON);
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

		if (badges) {
			int bw = (w - 2) / 2;
			for (int i = 2; i < lines.length; i++) {
				int bx = x + (i - 2) % 2 * (bw + 2);
				int by = textTop - 22 + (i - 2) / 2 * 11;
				context.fill(bx, by, bx + bw, by + 10, Ui.ACTIVE);
				context.drawTextWithShadow(textRenderer, lines[i], bx + (bw - lineWidths[i]) / 2, by + 1, Ui.TEXT);
			}
		}
		context.drawText(textRenderer, lines[0], x + (w - lineWidths[0]) / 2, textTop, Ui.INK, false);
		context.fill(x, textTop + 9, x + w, textTop + 19, Ui.IRON);
		context.drawTextWithShadow(textRenderer, lines[1], x + (w - lineWidths[1]) / 2, textTop + 10, inspectedColor);
		if (statLine != null && textTop > 55) {
			context.drawText(textRenderer, statLine, x + (w - statWidth) / 2, textTop + 21, Ui.INK, false);
		}
	}

	private void updatePose() {
		pose.reset();
		if (test == TEST_NONE || inspectedSkin == null) return;
		float t = (System.nanoTime() - testStart) * 1e-9f;
		if (test == TEST_MINE) {
			if (t >= 3f) test = TEST_NONE;
			else HandAnimator.mine(pose, HandAnimator.mineOf(inspectedSkin), t);
		} else if (test == TEST_INSPECT) {
			if (t >= HandAnimator.INSPECT_SECONDS) test = TEST_NONE;
			else HandAnimator.inspect(pose, inspectedSkin, t / HandAnimator.INSPECT_SECONDS);
		} else {
			// два удара подряд, чтобы было видно комбо
			AttackAnim anim = HandAnimator.attackOf(inspectedSkin);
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
				button.press();
				return true;
			}
		}
		if (!home) {
			int x = (int) click.x() - gridX;
			int y = (int) click.y() - gridTop;
			int step = cell + gap;
			if (x >= 0 && y >= 0 && x / step < cols && y / step < rows && x % step < cell && y % step < cell) {
				if (allView()) {
					ToolCategory c = ToolCategory.VALUES[y / step];
					int column = 0;
					for (int number : order[c.ordinal()]) {
						if (number == SkinManager.CUSTOM) continue;
						if (column++ == x / step) {
							category = c;
							SkinSounds.ui();
							choose(number);
							return true;
						}
					}
				} else {
					int index = page * cols * rows + y / step * cols + x / step;
					if (index < order[category.ordinal()].length) {
						SkinSounds.ui();
						choose(order[category.ordinal()][index]);
						return true;
					}
				}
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
