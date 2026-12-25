// src/client/java/com/toolskins/client/gui/RpgScreen.java
package com.toolskins.client.gui;

import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Material;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;

/** Слева сетка 5x5 по редкости, справа карточка-инспектор. */
public final class RpgScreen extends Screen {
    private static final int GRID = 5;
    private static final int GAP = 3;

    private static ToolCategory category = ToolCategory.PICKAXE;
    private static Material material = Material.ALL;

    private final KeyBinding openKey;
    private final List<Ui.Button> buttons = new ArrayList<>();
    private final ItemStack[][] previews = new ItemStack[ToolCategory.VALUES.length][SkinManager.SKIN_COUNT];
    /** Порядок в сетке: сначала самые редкие. */
    private final int[][] order = new int[ToolCategory.VALUES.length][SkinManager.SKIN_COUNT];

    private final Ui.Button[] tabButtons = new Ui.Button[ToolCategory.VALUES.length];
    private final Ui.Button[] materialButtons = new Ui.Button[Material.VALUES.length];
    private final Ui.Button[] profileButtons = new Ui.Button[SkinManager.PROFILE_COUNT];
    private Ui.Button defaultButton;
    private Ui.Button inheritButton;
    private Ui.Button glintButton;
    private Ui.Button animationButton;
    private Ui.Button particleButton;
    private Ui.Button soundButton;

    private int top;
    private int bottom;
    private int leftW;
    private int rightX;
    private int rightW;
    private int cell;
    private int gridX;
    private int textTop;

    private ItemStack inspected;
    private int inspectedColor = Ui.EMERALD;
    private final OrderedText[] lines = new OrderedText[4];
    private final int[] lineWidths = new int[4];

    public RpgScreen(KeyBinding openKey) {
        super(Text.translatable("screen.toolskins.title"));
        this.openKey = openKey;
        for (ToolCategory c : ToolCategory.VALUES) {
            int position = 0;
            for (int rarity = 4; rarity >= 0; rarity--) {
                for (int number = 1; number <= SkinManager.SKIN_COUNT; number++) {
                    if (SkinManager.skin(c, number).rarity().ordinal() == rarity) {
                        order[c.ordinal()][position++] = number;
                    }
                }
            }
            for (int i = 0; i < SkinManager.SKIN_COUNT; i++) {
                ItemStack stack = new ItemStack(c.previewItem());
                stack.set(DataComponentTypes.ITEM_MODEL, SkinManager.skin(c, i + 1).model());
                previews[c.ordinal()][i] = stack;
            }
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
                refresh();
            }).label(textRenderer, Text.translatable("tab.toolskins." + c.id()));
        }

        int count = Material.VALUES.length;
        int materialW = Math.min(40, (width - 8 - (count - 1) * 2) / count);
        int materialX = (width - (materialW * count + (count - 1) * 2)) / 2;
        for (Material m : Material.VALUES) {
            Ui.Button button = add(materialX + m.ordinal() * (materialW + 2), 24, materialW, 20, () -> {
                material = m;
                refresh();
            });
            if (m.icon() == null) {
                button.label(textRenderer, Text.translatable("material.toolskins." + m.id()));
            } else {
                button.icon = new ItemStack(m.icon());
            }
            materialButtons[m.ordinal()] = button;
        }

        // Нижняя панель переключателей: в одну строку, на узком экране в две.
        int perRow = (width - 8 - 5 * 3) / 6 >= 66 ? 6 : 3;
        int barRows = 6 / perRow;
        int barW = (width - 8 - (perRow - 1) * 3) / perRow;
        int barY = height - barRows * 20 - 1;
        glintButton = bar(0, perRow, barW, barY, () -> {
            SkinConfig.glint = SkinConfig.glint.next();
            refresh();
        });
        animationButton = bar(1, perRow, barW, barY, () -> {
            SkinConfig.animations = !SkinConfig.animations;
            refresh();
        });
        particleButton = bar(2, perRow, barW, barY, () -> {
            SkinConfig.particles = !SkinConfig.particles;
            refresh();
        });
        soundButton = bar(3, perRow, barW, barY, () -> {
            SkinConfig.sounds = !SkinConfig.sounds;
            refresh();
        });
        bar(4, perRow, barW, barY, () -> client.setScreen(new ViewModelScreen(this)))
                .label(textRenderer, Text.translatable("button.toolskins.hands"));
        bar(5, perRow, barW, barY, this::close)
                .label(textRenderer, Text.translatable("button.toolskins.done"));

        top = 48;
        bottom = barY - 3;
        rightW = Math.max(130, Math.min(170, width * 36 / 100));
        rightX = width - 4 - rightW;
        leftW = rightX - 8;

        int gridH = bottom - top - 24;
        cell = Math.min((leftW - 8 - (GRID - 1) * GAP) / GRID, (gridH - 4 - (GRID - 1) * GAP) / GRID);
        cell = Math.max(19, Math.min(36, cell));
        gridX = 4 + (leftW - (GRID * cell + (GRID - 1) * GAP)) / 2;

        add(8, bottom - 21, leftW - 8, 18, this::random)
                .label(textRenderer, Text.translatable("button.toolskins.random"));

        int inner = rightW - 8;
        int profileW = (inner - 4) / 3;
        for (int i = 0; i < SkinManager.PROFILE_COUNT; i++) {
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
        textTop = bottom - 83;

        refresh();
    }

    private Ui.Button add(int x, int y, int w, int h, Runnable action) {
        Ui.Button button = new Ui.Button(x, y, w, h, action);
        buttons.add(button);
        return button;
    }

    private Ui.Button bar(int index, int perRow, int w, int barY, Runnable action) {
        return add(4 + (index % perRow) * (w + 3), barY + (index / perRow) * 20, w, 18, action);
    }

    private void choose(int number) {
        SkinManager.bind(category, material, number);
        refresh();
    }

    private void random() {
        int current = SkinManager.effective(category, material);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int number = 1 + random.nextInt(current > 0 ? SkinManager.SKIN_COUNT - 1 : SkinManager.SKIN_COUNT);
        if (current > 0 && number >= current) {
            number++;
        }
        choose(number);
    }

    /** Все строки и стеки создаются здесь, а не в render(). */
    private void refresh() {
        int profile = SkinManager.activeProfile();
        for (ToolCategory c : ToolCategory.VALUES) {
            tabButtons[c.ordinal()].selected = c == category;
        }
        for (Material m : Material.VALUES) {
            Ui.Button button = materialButtons[m.ordinal()];
            button.selected = m == material;
            button.marked = m != Material.ALL
                    && SkinManager.binding(profile, category, m) != SkinManager.INHERIT;
        }
        for (int i = 0; i < SkinManager.PROFILE_COUNT; i++) {
            profileButtons[i].selected = i == profile;
        }

        int binding = SkinManager.binding(profile, category, material);
        int number = SkinManager.effective(category, material);
        boolean inherited = binding == SkinManager.INHERIT;
        defaultButton.selected = binding == 0;
        inheritButton.visible = material != Material.ALL;
        inheritButton.selected = inherited;

        inspected = new ItemStack(category.item(material));
        Skin skin = number > 0 ? SkinManager.skin(category, number) : null;
        if (skin == null) {
            // Пометка custom_model_data не даёт моду подменить модель в превью.
            inspected.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                    new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of()));
            inspectedColor = Ui.EMERALD;
            line(0, Text.translatable("status.toolskins.default"));
            line(1, inherited ? Text.translatable("status.toolskins.inherited") : Text.literal(""));
            line(2, Text.literal(""));
            line(3, Text.literal(""));
        } else {
            inspected.set(DataComponentTypes.ITEM_MODEL, skin.model());
            if (SkinConfig.glint != GlintMode.AUTO) {
                inspected.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, SkinConfig.glint == GlintMode.ON);
            }
            inspectedColor = skin.rarity().color();
            line(0, skinName(category, number));
            Text rarity = Text.translatable("rarity.toolskins." + skin.rarity().name().toLowerCase(Locale.ROOT));
            line(1, inherited
                    ? Text.translatable("status.toolskins.rarity_inherited", rarity)
                    : rarity);
            line(2, Text.translatable("status.toolskins.swing",
                    Text.translatable("swing.toolskins." + skin.swing().name().toLowerCase(Locale.ROOT))));
            line(3, Text.translatable("status.toolskins.particle", Text.translatable(
                    "particle.toolskins." + Registries.PARTICLE_TYPE.getId(skin.particle().getType()).getPath())));
        }

        glintButton.label(textRenderer, Text.translatable(
                "button.toolskins.glint." + SkinConfig.glint.name().toLowerCase(Locale.ROOT)));
        toggle(animationButton, "animations", SkinConfig.animations);
        toggle(particleButton, "particles", SkinConfig.particles);
        toggle(soundButton, "sounds", SkinConfig.sounds);
    }

    private void toggle(Ui.Button button, String name, boolean enabled) {
        button.selected = enabled;
        button.label(textRenderer, Text.translatable("button.toolskins." + name + (enabled ? ".on" : ".off")));
    }

    private void line(int index, Text text) {
        String trimmed = textRenderer.trimToWidth(text.getString(), rightW - 8);
        lines[index] = Text.literal(trimmed).asOrderedText();
        lineWidths[index] = textRenderer.getWidth(lines[index]);
    }

    private static Text skinName(ToolCategory c, int number) {
        return Text.translatable("skin.toolskins." + c.id() + "_" + (number < 10 ? "0" : "") + number);
    }

    /** Без размытия фона. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        Ui.panel(context, 4, top, leftW, bottom - top);
        Ui.panel(context, rightX, top, rightW, bottom - top);
        renderGrid(context, mouseX, mouseY);
        renderInspector(context);
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).draw(context, textRenderer, mouseX, mouseY);
        }
    }

    private void renderGrid(DrawContext context, int mouseX, int mouseY) {
        int c = category.ordinal();
        int selected = SkinManager.effective(category, material);
        for (int i = 0; i < SkinManager.SKIN_COUNT; i++) {
            int number = order[c][i];
            int x = gridX + (i % GRID) * (cell + GAP);
            int y = top + 4 + (i / GRID) * (cell + GAP);
            int color = SkinManager.skin(category, number).rarity().color();
            boolean hovered = mouseX >= x && mouseX < x + cell && mouseY >= y && mouseY < y + cell;
            context.fill(x, y, x + cell, y + cell,
                    number == selected ? Ui.ACTIVE : hovered ? Ui.SLOT_HOVER : Ui.SLOT);
            Ui.border(context, x, y, cell, cell, color);
            if (number == selected) {
                Ui.border(context, x - 1, y - 1, cell + 2, cell + 2, Ui.GOLD);
                Ui.border(context, x + 1, y + 1, cell - 2, cell - 2, color);
            }
            context.drawItem(previews[c][number - 1], x + (cell - 16) / 2, y + (cell - 16) / 2);
        }
    }

    private void renderInspector(DrawContext context) {
        int boxY = top + 5;
        int boxH = textTop - boxY - 2;
        int boxX = rightX + 5;
        int boxW = rightW - 10;
        context.fill(boxX, boxY, boxX + boxW, boxY + boxH, Ui.SLOT);
        Ui.border(context, boxX, boxY, boxW, boxH, inspectedColor);

        // Крупное превью: обычное 2D-масштабирование вокруг ванильного drawItem.
        int scale = boxH >= 68 ? 4 : boxH >= 50 ? 3 : boxH >= 34 ? 2 : 1;
        Matrix3x2fStack matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(boxX + boxW / 2 - 8 * scale, boxY + boxH / 2 - 8 * scale);
        matrices.scale(scale, scale);
        context.drawItem(inspected, 0, 0);
        matrices.popMatrix();

        for (int i = 0; i < lines.length; i++) {
            int color = i == 0 ? Ui.TEXT : i == 1 ? inspectedColor : Ui.MUTED;
            context.drawTextWithShadow(textRenderer, lines[i],
                    rightX + (rightW - lineWidths[i]) / 2, textTop + 1 + i * 10, color);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }
        for (int i = 0; i < buttons.size(); i++) {
            Ui.Button button = buttons.get(i);
            if (button.contains(click.x(), click.y())) {
                button.action.run();
                return true;
            }
        }
        int localX = (int) click.x() - gridX;
        int localY = (int) click.y() - (top + 4);
        int step = cell + GAP;
        if (localX >= 0 && localY >= 0 && localX / step < GRID && localY / step < GRID
                && localX % step < cell && localY % step < cell) {
            choose(order[category.ordinal()][(localY / step) * GRID + localX / step]);
            return true;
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
