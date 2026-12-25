// src/client/java/com/toolskins/client/hud/DurabilityHud.java
package com.toolskins.client.hud;

import com.toolskins.client.ToolSkinsClient;
import com.toolskins.client.skin.ToolCategory;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

/** Мягко пульсирующая рамка слота и процент, когда у инструмента меньше 15% прочности. */
public final class DurabilityHud {
    private static final int THRESHOLD = 15;
    private static final OrderedText[] LABELS = new OrderedText[THRESHOLD];
    private static final int[] WIDTHS = new int[THRESHOLD];

    private DurabilityHud() {
    }

    public static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.of(ToolSkinsClient.MOD_ID, "durability"), DurabilityHud::render);
    }

    private static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;
        if (player == null || player.isSpectator()) {
            return;
        }
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        double wave = 0.5 + 0.5 * Math.sin(System.nanoTime() / 220_000_000.0);
        int alpha = (int) (70 + 150 * wave) << 24;

        int main = percent(player.getMainHandStack());
        if (main >= 0) {
            int slot = player.getInventory().getSelectedSlot();
            frame(context, width / 2 - 91 + slot * 20, height - 22, alpha | 0xFF5030);
            if (LABELS[main] == null) {
                LABELS[main] = Text.translatable("hud.toolskins.durability", main).asOrderedText();
                WIDTHS[main] = client.textRenderer.getWidth(LABELS[main]);
            }
            context.drawTextWithShadow(client.textRenderer, LABELS[main],
                    (width - WIDTHS[main]) / 2, height / 2 + 12, alpha | 0xFFB050);
        }
        if (percent(player.getOffHandStack()) >= 0) {
            int x = player.getMainArm() == Arm.RIGHT ? width / 2 - 91 - 29 : width / 2 + 91 + 7;
            frame(context, x, height - 22, alpha | 0xFF5030);
        }
    }

    /** Остаток в процентах, если он ниже порога, иначе -1. */
    private static int percent(ItemStack stack) {
        if (ToolCategory.of(stack.getItem()) == null || !stack.isDamageable()) {
            return -1;
        }
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return -1;
        }
        int percent = Math.max(0, (max - stack.getDamage()) * 100 / max);
        return percent < THRESHOLD ? percent : -1;
    }

    private static void frame(DrawContext context, int x, int y, int color) {
        context.fill(x, y, x + 22, y + 1, color);
        context.fill(x, y + 21, x + 22, y + 22, color);
        context.fill(x, y + 1, x + 1, y + 21, color);
        context.fill(x + 21, y + 1, x + 22, y + 21, color);
    }
}
