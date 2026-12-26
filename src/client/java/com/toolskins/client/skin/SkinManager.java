package com.toolskins.client.skin;

import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.HandAnimator.InspectAnim;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.GlintMode;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SkinManager {
	/** Число встроенных скинов в категории; импортированные идут после них. */
	public static final int SKIN_COUNT = 25;
	public static final int PROFILE_COUNT = 3;
	public static final int INHERIT = -1;

	private static final Skin[][] SKINS = new Skin[ToolCategory.VALUES.length][];
	private static final int[][][] BINDINGS =
			new int[PROFILE_COUNT][ToolCategory.VALUES.length][Material.VALUES.length];
	private static int activeProfile;

	static {
		for (ToolCategory category : ToolCategory.VALUES) {
			List<Skin> list = new ArrayList<>();
			SkinCatalog.Entry[] entries = SkinCatalog.of(category);
			for (int i = 0; i < SKIN_COUNT; i++) {
				int number = i + 1;
				String id = category.id() + (number < 10 ? "_0" : "_") + number;
				SkinCatalog.Entry e = entries[i];
				list.add(new Skin(number, Identifier.of("toolskins", id), e.swing(), e.strength(), e.particle(),
						Rarity.of(category, number), SkinAnims.attack(category, number),
						SkinAnims.mine(category, number), SkinAnims.inspect(category, number),
						SkinAnims.glint(category, number)));
			}
			addImported(category, list);
			SKINS[category.ordinal()] = list.toArray(new Skin[0]);
		}
		for (int[][] profile : BINDINGS) {
			for (int[] row : profile) {
				Arrays.fill(row, INHERIT);
				row[Material.ALL.ordinal()] = 0;
			}
		}
	}

	private SkinManager() {
	}

	/** Строки ImportedSkins: category|id|rarity|attack|mine|inspect|glint */
	private static void addImported(ToolCategory category, List<Skin> list) {
		for (String row : ImportedSkins.ROWS) {
			String[] f = row.split("\\|");
			if (!f[0].equals(category.id())) continue;
			list.add(new Skin(list.size() + 1, Identifier.of("toolskins", f[1]), SwingStyle.SLASH, 1f,
					ParticleTypes.CRIT, Rarity.valueOf(f[2]), AttackAnim.valueOf(f[3]), MineAnim.valueOf(f[4]),
					InspectAnim.valueOf(f[5]), GlintMode.valueOf(f[6])));
		}
	}

	public static int count(ToolCategory category) {
		return SKINS[category.ordinal()].length;
	}

	public static Skin skin(ToolCategory category, int number) {
		return SKINS[category.ordinal()][number - 1];
	}

	public static int activeProfile() {
		return activeProfile;
	}

	public static void setActiveProfile(int profile) {
		activeProfile = Math.max(0, Math.min(PROFILE_COUNT - 1, profile));
	}

	public static int binding(int profile, ToolCategory category, Material material) {
		return BINDINGS[profile][category.ordinal()][material.ordinal()];
	}

	public static void bind(int profile, ToolCategory category, Material material, int number) {
		if (number > count(category) || number < INHERIT) return;
		if (material == Material.ALL && number == INHERIT) number = 0;
		BINDINGS[profile][category.ordinal()][material.ordinal()] = number;
	}

	public static void bind(ToolCategory category, Material material, int number) {
		bind(activeProfile, category, material, number);
	}

	public static int effective(ToolCategory category, Material material) {
		int[] row = BINDINGS[activeProfile][category.ordinal()];
		int number = row[material.ordinal()];
		return number == INHERIT ? row[Material.ALL.ordinal()] : number;
	}

	/** Скин для стека или null. Предметы с чужой моделью (сервер, датапак) не трогаем. */
	public static Skin activeSkin(ItemStack stack) {
		Item item = stack.getItem();
		ToolCategory category = ToolCategory.of(item);
		if (category == null) return null;
		int number = effective(category, ToolCategory.materialOf(item));
		if (number <= 0) return null;
		Identifier model = stack.get(DataComponentTypes.ITEM_MODEL);
		if (model == null || !model.equals(item.getComponents().get(DataComponentTypes.ITEM_MODEL))
				|| stack.contains(DataComponentTypes.CUSTOM_MODEL_DATA)) {
			return null;
		}
		return skin(category, number);
	}
}
