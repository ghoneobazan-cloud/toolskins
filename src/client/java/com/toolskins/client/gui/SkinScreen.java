// src/client/java/com/toolskins/client/gui/SkinScreen.java
package com.toolskins.client.gui;

import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

public final class SkinScreen extends Screen {
    private static final int CELL_W = 74;
    private static final int CELL_H = 44;
    private static final int GAP = 4;
    private static final int ROW_H = CELL_H + GAP;
    private static final int GRID_TOP = 42;
    private static final int BOTTOM_H = 32;
    private static final int DRAG_THRESHOLD = 6;

    /** Запоминаем последнюю вкладку между открытиями. */
    private static ToolCategory tab = ToolCategory.PICKAXE;

    private final KeyBinding openKey;

    // Всё, что нужно в render(), готовится заранее.
    private final ItemStack[][] previews = new ItemStack[ToolCategory.VALUES.length][SkinManager.SKIN_COUNT];
    private final OrderedText[][] names = new OrderedText[ToolCategory.VALUES.length][SkinManager.SKIN_COUNT];
    private final int[][] nameWidths = new int[ToolCategory.VALUES.length][SkinManager.SKIN_COUNT];
    private final ButtonWidget[] tabButtons = new ButtonWidget[ToolCategory.VALUES.length];
    private OrderedText status;
    private int statusWidth;

    private int columns;
    private int gridX;
    private int gridW;
    private int gridH;
    private int scroll;
    private int maxScroll;

    private boolean pressed;
    private boolean dragging;
    private double pressX;
    private double pressY;
    private int pressScroll;
    private boolean dirty;

    public SkinScreen(KeyBinding openKey) {
        super(Text.translatable("screen.toolskins.title"));
        this.openKey = openKey;

        for (ToolCategory category : ToolCategory.VALUES) {
            for (int i = 0; i < SkinManager.SKIN_COUNT; i++) {
                ItemStack stack = new ItemStack(category.previewItem());
                // Локальный стек только для меню, в инвентарь не попадает.
                stack.set(DataComponentTypes.ITEM_MODEL, SkinManager.skin(category, i + 1).model());
                previews[category.ordinal()][i] = stack;
            }
        }
    }

    @Override
    protected void init() {
        for (ToolCategory category : ToolCategory.VALUES) {
            int c = category.ordinal();
            for (int i = 0; i < SkinManager.SKIN_COUNT; i++) {
                String trimmed = textRenderer.trimToWidth(skinName(category, i + 1).getString(), CELL_W - 4);
                names[c][i] = Text.literal(trimmed).asOrderedText();
                nameWidths[c][i] = textRenderer.getWidth(names[c][i]);
            }
        }

        columns = Math.max(1, Math.min(7, (width - 24 + GAP) / (CELL_W + GAP)));
        gridW = columns * (CELL_W + GAP) - GAP;
        gridX = (width - gridW) / 2;
        gridH = Math.max(CELL_H, height - GRID_TOP - BOTTOM_H);
        int rows = (SkinManager.SKIN_COUNT + columns - 1) / columns;
        maxScroll = Math.max(0, rows * ROW_H - GAP - gridH);
        scroll = Math.min(scroll, maxScroll);

        int count = ToolCategory.VALUES.length;
        int tabW = Math.min(90, (width - 8 - (count - 1) * 2) / count);
        int tabX = (width - (tabW * count + (count - 1) * 2)) / 2;
        for (int i = 0; i < count; i++) {
            ToolCategory category = ToolCategory.VALUES[i];
            tabButtons[i] = addDrawableChild(ButtonWidget
                    .builder(Text.translatable("tab.toolskins." + category.id()), b -> openTab(category))
                    .dimensions(tabX + i * (tabW + 2), 4, tabW, 22)
                    .build());
        }

        // Нижняя панель: сброс, ▲, ▼, взмах, частицы, готово.
        int arrow = 28;
        int wide = Math.min(90, (width - 8 - arrow * 2 - 5 * 3) / 4);
        int y = height - 28;
        int x = (width - (wide * 4 + arrow * 2 + 5 * 3)) / 2;
        addDrawableChild(ButtonWidget.builder(Text.translatable("button.toolskins.reset"), b -> choose(0))
                .dimensions(x, y, wide, 24).build());
        x += wide + 3;
        // Стрелки: в Zalith свайп по меню не всегда передаётся как перетаскивание.
        addDrawableChild(ButtonWidget.builder(Text.literal("▲"), b -> scrollTo(scroll - ROW_H))
                .dimensions(x, y, arrow, 24).build());
        x += arrow + 3;
        addDrawableChild(ButtonWidget.builder(Text.literal("▼"), b -> scrollTo(scroll + ROW_H))
                .dimensions(x, y, arrow, 24).build());
        x += arrow + 3;
        addDrawableChild(ButtonWidget.builder(toggleText("swing", SkinConfig.animations), b -> {
            SkinConfig.animations = !SkinConfig.animations;
            dirty = true;
            b.setMessage(toggleText("swing", SkinConfig.animations));
        }).dimensions(x, y, wide, 24).build());
        x += wide + 3;
        addDrawableChild(ButtonWidget.builder(toggleText("particles", SkinConfig.particles), b -> {
            SkinConfig.particles = !SkinConfig.particles;
            dirty = true;
            b.setMessage(toggleText("particles", SkinConfig.particles));
        }).dimensions(x, y, wide, 24).build());
        x += wide + 3;
        addDrawableChild(ButtonWidget.builder(Text.translatable("button.toolskins.done"), b -> close())
                .dimensions(x, y, wide, 24).build());

        refreshState();
    }

    private static Text skinName(ToolCategory category, int number) {
        return Text.translatable("skin.toolskins." + category.id() + "_" + (number < 10 ? "0" : "") + number);
    }

    private static Text toggleText(String name, boolean enabled) {
        return Text.translatable("button.toolskins." + name + (enabled ? ".on" : ".off"));
    }

    private void openTab(ToolCategory category) {
        tab = category;
        scroll = 0;
        refreshState();
    }

    private void choose(int number) {
        SkinManager.select(tab, number);
        dirty = true;
        refreshState();
    }

    private void refreshState() {
        Skin skin = SkinManager.selected(tab);
        Text text = skin == null
                ? Text.translatable("status.toolskins.default")
                : Text.translatable("status.toolskins.selected", skinName(tab, skin.number()),
                        Text.translatable("swing.toolskins." + skin.swing().name().toLowerCase(Locale.ROOT)));
        status = text.asOrderedText();
        statusWidth = textRenderer.getWidth(status);
        for (int i = 0; i < tabButtons.length; i++) {
            tabButtons[i].active = i != tab.ordinal();
        }
    }

    private void scrollTo(int value) {
        scroll = Math.max(0, Math.min(maxScroll, value));
    }

    /** Без размытия фона: меньше нагрузки на Adreno и MobileGlues. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(0, 0, width, height, 0xC0101014);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.drawTextWithShadow(textRenderer, status, (width - statusWidth) / 2, 30, 0xFFFFFFFF);

        int selected = SkinManager.selectedNumber(tab);
        ItemStack[] stacks = previews[tab.ordinal()];
        OrderedText[] labels = names[tab.ordinal()];
        int[] labelWidths = nameWidths[tab.ordinal()];
        context.enableScissor(gridX - 2, GRID_TOP, gridX + gridW + 8, GRID_TOP + gridH);

        int first = (scroll / ROW_H) * columns;
        for (int i = first; i < SkinManager.SKIN_COUNT; i++) {
            int x = gridX + (i % columns) * (CELL_W + GAP);
            int y = GRID_TOP + (i / columns) * ROW_H - scroll;
            if (y >= GRID_TOP + gridH) {
                break;
            }
            boolean active = selected == i + 1;
            boolean hovered = mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H
                    && mouseY >= GRID_TOP && mouseY < GRID_TOP + gridH;

            context.fill(x, y, x + CELL_W, y + CELL_H, active ? 0xFF2E5E3A : hovered ? 0xFF4A4A55 : 0xFF2A2A32);
            if (active) {
                border(context, x, y, 0xFF6BFF8A);
            }
            context.drawItem(stacks[i], x + (CELL_W - 16) / 2, y + 8);
            context.drawTextWithShadow(textRenderer, labels[i], x + (CELL_W - labelWidths[i]) / 2, y + 30, 0xFFE0E0E0);
        }
        context.disableScissor();

        if (maxScroll > 0) {
            int bar = Math.max(16, gridH * gridH / (gridH + maxScroll));
            int barY = GRID_TOP + (gridH - bar) * scroll / maxScroll;
            context.fill(gridX + gridW + 3, barY, gridX + gridW + 7, barY + bar, 0xFFAAAAAA);
        }

        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private static void border(DrawContext context, int x, int y, int color) {
        context.fill(x, y, x + CELL_W, y + 2, color);
        context.fill(x, y + CELL_H - 2, x + CELL_W, y + CELL_H, color);
        context.fill(x, y + 2, x + 2, y + CELL_H - 2, color);
        context.fill(x + CELL_W - 2, y + 2, x + CELL_W, y + CELL_H - 2, color);
    }

    // Выбор происходит при отпускании пальца, чтобы прокрутка не выбирала скин.
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() == 0 && click.y() >= GRID_TOP && click.y() < GRID_TOP + gridH) {
            pressed = true;
            dragging = false;
            pressX = click.x();
            pressY = click.y();
            pressScroll = scroll;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (!pressed) {
            return super.mouseDragged(click, offsetX, offsetY);
        }
        if (Math.abs(click.y() - pressY) > DRAG_THRESHOLD || Math.abs(click.x() - pressX) > DRAG_THRESHOLD) {
            dragging = true;
        }
        if (dragging) {
            scrollTo(pressScroll - (int) (click.y() - pressY));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (!pressed) {
            return super.mouseReleased(click);
        }
        pressed = false;
        if (!dragging) {
            selectAt(click.x(), click.y());
        }
        return true;
    }

    private void selectAt(double mouseX, double mouseY) {
        if (mouseY < GRID_TOP || mouseY >= GRID_TOP + gridH || mouseX < gridX || mouseX >= gridX + gridW) {
            return;
        }
        int localX = (int) mouseX - gridX;
        int localY = (int) mouseY - GRID_TOP + scroll;
        if (localX % (CELL_W + GAP) >= CELL_W || localY % ROW_H >= CELL_H) {
            return; // попали в зазор
        }
        int index = (localY / ROW_H) * columns + localX / (CELL_W + GAP);
        if (index < SkinManager.SKIN_COUNT) {
            choose(index + 1);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollTo(scroll - (int) (verticalAmount * ROW_H / 2));
        return true;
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
        if (dirty) {
            SkinConfig.save();
            dirty = false;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
