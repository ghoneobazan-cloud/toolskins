package com.toolskins.client.gui;

import com.toolskins.client.effect.SkinSounds;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Средневековая тема: пергамент и кованое железо. Только fill, текст и drawItem. */
final class Ui {
    static final int SLOT = 0xFFC4A873;
    static final int SLOT_HOVER = 0xFFE0C993;
    static final int ACTIVE = 0xFF7A4A24;
    static final int IRON = 0xFF2A241F;
    static final int IRON_LIGHT = 0xFF5A4E42;
    static final int COPPER = 0xFFB8743A;
    static final int GOLD = 0xFFE0B341;
    static final int TEXT = 0xFFF2E3BC;
    static final int INK = 0xFF3A2813;
    private static final int PAPER_TOP = 0xF5DCC38C;
    private static final int PAPER_BOTTOM = 0xF5B8995F;
    /** Глубина зазубрин края; повторяется по кругу, без Random в render(). */
    private static final int[] TEAR = {0, 3, 1, 5, 2, 0, 1, 4, 0, 2, 5, 3, 0, 1, 0, 4, 2};
    /** Руны 3x5: пять строк по три бита. */
    private static final int[] RUNES = {0b100_110_101_110_100, 0b101_111_010_010_010, 0b010_111_010_111_010,
            0b110_101_110_101_101, 0b001_011_101_011_001};

    private Ui() {
    }

    static void border(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y + 1, x + 1, y + h - 1, color);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Свиток с рваными краями в кованой раме с медными заклёпками. */
    static void panel(DrawContext context, int x, int y, int w, int h) {
        context.fillGradient(x + 5, y + 5, x + w - 5, y + h - 5, PAPER_TOP, PAPER_BOTTOM);
        for (int i = 0, px = x; px < x + w; i++, px += 3) {
            int end = Math.min(px + 3, x + w);
            context.fill(px, y + TEAR[i % TEAR.length], end, y + 6, IRON);
            context.fill(px, y + h - 6, end, y + h - TEAR[(i + 5) % TEAR.length], IRON);
        }
        for (int i = 0, py = y + 6; py < y + h - 6; i++, py += 3) {
            int end = Math.min(py + 3, y + h - 6);
            context.fill(x + TEAR[(i + 9) % TEAR.length], py, x + 6, end, IRON);
            context.fill(x + w - 6, py, x + w - TEAR[(i + 13) % TEAR.length], end, IRON);
        }
        border(context, x + 6, y + 6, w - 12, h - 12, IRON_LIGHT);
        for (int corner = 0; corner < 4; corner++) {
            int cx = (corner & 1) == 0 ? x + 2 : x + w - 7;
            int cy = (corner & 2) == 0 ? y + 2 : y + h - 7;
            context.fill(cx, cy + 1, cx + 5, cy + 4, COPPER);
            context.fill(cx + 1, cy, cx + 4, cy + 5, COPPER);
            context.fill(cx + 1, cy + 1, cx + 3, cy + 3, GOLD);
        }
    }

    static void runes(DrawContext context, int x, int y, int count, int color) {
        for (int i = 0; i < count; i++) {
            int bits = RUNES[i % RUNES.length];
            for (int b = 0; b < 15; b++) {
                if ((bits >> (14 - b) & 1) == 0) continue;
                int px = x + i * 6 + b % 3;
                context.fill(px, y + b / 3, px + 1, y + b / 3 + 1, color);
            }
        }
    }

    static final class Button {
        final int x;
        final int y;
        final int w;
        final int h;
        final Runnable action;
        boolean selected;
        boolean visible = true;
        boolean marked;
        ItemStack icon;
        private OrderedText label;
        private int labelWidth;

        Button(int x, int y, int w, int h, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.action = action;
        }

        /** Вызывать только при изменении состояния, не в render(). */
        Button label(TextRenderer renderer, Text text) {
            String full = text.getString();
            label = Text.literal(renderer.trimToWidth(full, Math.max(1, w - 4))).asOrderedText();
            labelWidth = renderer.getWidth(label);
            return this;
        }

        boolean contains(double mouseX, double mouseY) {
            return visible && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        }

        void press() {
            SkinSounds.ui();
            action.run();
        }

        void draw(DrawContext context, TextRenderer renderer, int mouseX, int mouseY) {
            if (!visible) {
                return;
            }
            context.fill(x, y, x + w, y + h, selected ? ACTIVE : contains(mouseX, mouseY) ? IRON_LIGHT : IRON);
            border(context, x, y, w, h, selected ? GOLD : COPPER);
            if (icon != null) {
                context.drawItemWithoutEntity(icon, x + (w - 16) / 2, y + (h - 16) / 2);
            } else if (label != null) {
                context.drawTextWithShadow(renderer, label, x + (w - labelWidth) / 2, y + (h - 8) / 2,
                        selected ? GOLD : TEXT);
            }
            if (marked) {
                context.fill(x + w - 5, y + 2, x + w - 2, y + 5, GOLD);
            }
        }
    }
}
