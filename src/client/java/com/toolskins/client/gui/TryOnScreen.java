package com.toolskins.client.gui;

import com.toolskins.client.config.Stats;
import com.toolskins.client.skin.Material;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Примерка от 1-го лица: фон прозрачный, выбор не сохраняется. */
final class TryOnScreen extends Screen {
    private final Screen parent;
    private final ToolCategory category;
    private final Skin skin;
    private Ui.Button back;
    private Ui.Button apply;
    private OrderedText name;
    private OrderedText hint;
    private OrderedText stats;

    TryOnScreen(Screen parent, ToolCategory category, Skin skin) {
        super(Text.translatable("button.toolskins.try"));
        this.parent = parent;
        this.category = category;
        this.skin = skin;
    }

    @Override
    protected void init() {
        SkinManager.tryOn(category, skin.number());
        back = new Ui.Button(8, 46, 66, 16, this::close)
                .label(textRenderer, Text.translatable("button.toolskins.back"));
        apply = new Ui.Button(78, 46, 66, 16, () -> {
            SkinManager.bind(category, Material.ALL, skin.number());
            if (client.player != null) {
                Item held = client.player.getMainHandStack().getItem();
                if (ToolCategory.of(held) == category) {
                    SkinManager.bind(category, ToolCategory.materialOf(held), skin.number());
                }
            }
            close();
        }).label(textRenderer, Text.translatable("button.toolskins.apply"));
        String id = skin.model().getPath();
        name = Text.translatable("skin.toolskins." + id).asOrderedText();
        stats = Text.translatable("status.toolskins.stats", Stats.get(id, 0), Stats.get(id, 1)).asOrderedText();
        hint = Text.translatable("status.toolskins.hold",
                Text.translatable("tab.toolskins." + category.id())).asOrderedText();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(4, 4, 150, 66, 0xA0201A14);
        Ui.border(context, 4, 4, 146, 62, Ui.COPPER);
        context.drawTextWithShadow(textRenderer, name, 9, 9, skin.rarity().color());
        context.drawTextWithShadow(textRenderer, stats, 9, 21, Ui.TEXT);
        boolean holding = client.player != null
                && ToolCategory.of(client.player.getMainHandStack().getItem()) == category;
        if (!holding) context.drawTextWithShadow(textRenderer, hint, 9, 33, 0xFFFF9060);
        back.draw(context, textRenderer, mouseX, mouseY);
        apply.draw(context, textRenderer, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (back.contains(click.x(), click.y())) {
            back.press();
            return true;
        }
        if (apply.contains(click.x(), click.y())) {
            apply.press();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void removed() {
        SkinManager.tryOn(null, 0);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
