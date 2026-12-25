// src/client/java/com/toolskins/client/gui/ViewModelScreen.java
package com.toolskins.client.gui;

import com.toolskins.client.config.HandTransform;
import com.toolskins.client.config.SkinConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;

/** Редактор положения в руке. Фон прозрачный: предмет виден сразу. */
public final class ViewModelScreen extends Screen {
    private static final int PANEL_W = 166;
    private static final String[] ROWS = {"scale", "x", "y", "z", "rotation"};

    private static boolean offHand;

    private final Screen parent;
    private final List<Ui.Button> buttons = new ArrayList<>();
    private final OrderedText[] labels = new OrderedText[ROWS.length];
    private final OrderedText[] values = new OrderedText[ROWS.length];
    private OrderedText title2;
    private int panelX;

    public ViewModelScreen(Screen parent) {
        super(Text.translatable("screen.toolskins.hands"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout();
    }

    private void layout() {
        buttons.clear();
        // Панель ставится напротив редактируемой руки, чтобы не закрывать её.
        boolean rightArm = client.player == null || client.player.getMainArm() == Arm.RIGHT;
        boolean handOnRight = rightArm != offHand;
        panelX = handOnRight ? 4 : width - PANEL_W - 4;
        title2 = title.asOrderedText();

        int x = panelX + 4;
        int half = (PANEL_W - 10) / 2;
        add(x, 20, half, 18, () -> hand(false), "button.toolskins.hand.main").selected = !offHand;
        add(x + half + 2, 20, half, 18, () -> hand(true), "button.toolskins.hand.off").selected = offHand;

        for (int i = 0; i < ROWS.length; i++) {
            int row = i;
            int y = 42 + i * 19;
            labels[i] = Text.translatable("hands.toolskins." + ROWS[i]).asOrderedText();
            add(x + 76, y, 20, 18, () -> step(row, -1), null)
                    .label(textRenderer, Text.literal("-"));
            add(panelX + PANEL_W - 24, y, 20, 18, () -> step(row, 1), null)
                    .label(textRenderer, Text.literal("+"));
        }

        int third = (PANEL_W - 12) / 3;
        add(x, 140, third, 18, () -> preset(1.0f, 0, 0, 0, 0), "button.toolskins.preset.standard");
        add(x + third + 2, 140, third, 18, () -> preset(0.7f, 0.12f, -0.08f, -0.05f, 0),
                "button.toolskins.preset.pvp");
        add(x + (third + 2) * 2, 140, third, 18, () -> preset(1.15f, -0.04f, 0.04f, -0.05f, -8),
                "button.toolskins.preset.rpg");
        add(x, 161, PANEL_W - 8, 18, this::close, "button.toolskins.done");
        refresh();
    }

    private Ui.Button add(int x, int y, int w, int h, Runnable action, String key) {
        Ui.Button button = new Ui.Button(x, y, w, h, action);
        if (key != null) {
            button.label(textRenderer, Text.translatable(key));
        }
        buttons.add(button);
        return button;
    }

    private HandTransform current() {
        return offHand ? SkinConfig.OFF_HAND : SkinConfig.MAIN_HAND;
    }

    private void hand(boolean off) {
        offHand = off;
        layout();
    }

    private void step(int row, int direction) {
        HandTransform t = current();
        float move = direction * 0.05f;
        t.set(round(t.scale + (row == 0 ? move : 0)),
                round(t.x + (row == 1 ? move : 0)),
                round(t.y + (row == 2 ? move : 0)),
                round(t.z + (row == 3 ? move : 0)),
                t.rotation + (row == 4 ? direction * 5 : 0));
        refresh();
    }

    /** Пресет применяется к обеим рукам; X зеркалится сам. */
    private void preset(float scale, float x, float y, float z, float rotation) {
        SkinConfig.MAIN_HAND.set(scale, x, y, z, rotation);
        SkinConfig.OFF_HAND.set(scale, x, y, z, rotation);
        refresh();
    }

    private static float round(float value) {
        return Math.round(value * 100) / 100.0f;
    }

    private void refresh() {
        HandTransform t = current();
        float[] numbers = {t.scale, t.x, t.y, t.z, t.rotation};
        for (int i = 0; i < ROWS.length; i++) {
            String text = String.format(Locale.ROOT, i == 4 ? "%.0f°" : "%.2f", numbers[i]);
            values[i] = Text.literal(text).asOrderedText();
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // Ничего: ни затемнения, ни размытия.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        Ui.panel(context, panelX, 2, PANEL_W, 181);
        context.drawTextWithShadow(textRenderer, title2, panelX + 8, 8, Ui.GOLD);
        for (int i = 0; i < ROWS.length; i++) {
            int y = 47 + i * 19;
            context.drawTextWithShadow(textRenderer, labels[i], panelX + 8, y, Ui.TEXT);
            context.drawTextWithShadow(textRenderer, values[i], panelX + 106, y, Ui.GOLD);
        }
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).draw(context, textRenderer, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = 0; i < buttons.size(); i++) {
                Ui.Button button = buttons.get(i);
                if (button.contains(click.x(), click.y())) {
                    button.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void close() {
        client.setScreen(parent);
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
