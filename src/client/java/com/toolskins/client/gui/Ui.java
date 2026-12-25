// src/client/java/com/toolskins/client/gui/Ui.java
package com.toolskins.client.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Тёмно-золотая / изумрудная тема. Только fill, текст и drawItem. */
final class Ui {
    static final int BG = 0xE80B100E;
    static final int PANEL = 0xF0141B18;
    static final int SLOT = 0xFF1D2723;
    static final int SLOT_HOVER = 0xFF2B3A33;
    static final int ACTIVE = 0xFF1E5C44;
    static final int EMERALD = 0xFF2F8F6B;
    static final int GOLD = 0xFFD4AF37;
    static final int TEXT = 0xFFEDE6C8;
    static final int MUTED = 0xFF8F9A8E;

    private Ui() {
    }

    static void border(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y + 1, x + 1, y + h - 1, color);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Панель с изумрудной рамкой и золотыми уголками. */
    static void panel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, PANEL);
        border(context, x, y, w, h, EMERALD);
        for (int corner = 0; corner < 4; corner++) {
            boolean right = (corner & 1) != 0;
            boolean bottom = (corner & 2) != 0;
            int cx = right ? x + w - 7 : x;
            int cy = bottom ? y + h - 2 : y;
            context.fill(cx, cy, cx + 7, cy + 2, GOLD);
            int vx = right ? x + w - 2 : x;
            int vy = bottom ? y + h - 7 : y;
            context.fill(vx, vy, vx + 2, vy + 7, GOLD);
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

        void draw(DrawContext context, TextRenderer renderer, int mouseX, int mouseY) {
            if (!visible) {
                return;
            }
            context.fill(x, y, x + w, y + h, selected ? ACTIVE : contains(mouseX, mouseY) ? SLOT_HOVER : SLOT);
            border(context, x, y, w, h, selected ? GOLD : EMERALD);
            if (icon != null) {
                context.drawItem(icon, x + (w - 16) / 2, y + (h - 16) / 2);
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
