package com.toolskins.client.gui;

import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.CustomSkins;
import com.toolskins.client.skin.Material;
import com.toolskins.client.skin.SkinManager;
import com.toolskins.client.skin.ToolCategory;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.resource.Resource;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Пиксель-редактор 16x16 / 32x32 под палец. Только fill, без текстур и FBO. */
final class PixelEditorScreen extends Screen {
    private static final int BRUSH = 0, ERASER = 1, FILL = 2, PICKER = 3;
    private static final int MAX_UNDO = 20;
    private static final int[] PALETTE = {
            0xFF000000, 0xFF3A2813, 0xFF7B4A26, 0xFFB8743A, 0xFFE0B341, 0xFFFFF2A8, 0xFFFFFFFF, 0xFF9AA3B2,
            0xFF4C2A5A, 0xFFFF86BC, 0xFFF0313F, 0xFFFF8A2A, 0xFF56C24A, 0xFF39D8CF, 0xFF2F6BFF, 0xFF8F7BFF};

    private final Screen parent;
    private final ToolCategory category;
    private final Material material;
    private final List<Ui.Button> buttons = new ArrayList<>();
    private final Ui.Button[] toolButtons = new Ui.Button[4];
    private final ArrayDeque<int[]> undo = new ArrayDeque<>();
    private final int[] stack = new int[1024];
    private final StringBuilder hex = new StringBuilder(6);

    private int[] pixels = new int[256];
    private int size = 16;
    private int tool = BRUSH;
    private int color = 0xFFFF86BC;
    private int cell, canvasX, canvasY, sideX;
    private int lastX = -1, lastY = -1;
    private OrderedText hexText;
    private OrderedText message;
    private boolean loaded;

    PixelEditorScreen(Screen parent, ToolCategory category, Material material) {
        super(Text.translatable("screen.toolskins.editor"));
        this.parent = parent;
        this.category = category;
        this.material = material;
    }

    @Override
    protected void init() {
        buttons.clear();
        if (!loaded) {
            loaded = true;
            if (CustomSkins.has(category)) loadBase(true);
        }
        layout();
        int w = 64;
        String[] tools = {"brush", "eraser", "fill", "picker"};
        for (int i = 0; i < 4; i++) {
            int t = i;
            toolButtons[i] = add(sideX + i % 2 * (w + 2), 4 + i / 2 * 16, w, 14, () -> {
                tool = t;
                select();
            }, "editor.toolskins." + tools[i]);
        }
        add(sideX, 36, w, 14, this::undo, "editor.toolskins.undo");
        add(sideX + w + 2, 36, w, 14, this::clear, "editor.toolskins.clear");
        add(sideX, 52, w, 14, this::resize, "editor.toolskins.size");
        add(sideX + w + 2, 52, w, 14, () -> loadBase(false), "editor.toolskins.load");
        for (int i = 0; i < 16; i++) {
            char digit = "0123456789ABCDEF".charAt(i);
            Ui.Button key = add(sideX + i % 8 * 16, 108 + i / 8 * 14, 15, 13, () -> type(digit), null);
            key.label(textRenderer, Text.literal(String.valueOf(digit)));
        }
        add(sideX, height - 34, 130, 15, this::save, "editor.toolskins.save");
        add(sideX, height - 17, 130, 15, this::close, "button.toolskins.back");
        select();
        showHex();
    }

    private void layout() {
        cell = Math.max(3, Math.min((height - 8) / size, (width - 146) / size));
        int canvas = cell * size;
        canvasX = Math.max(4, (width - canvas - 140) / 2);
        canvasY = (height - canvas) / 2;
        sideX = canvasX + canvas + 8;
    }

    private Ui.Button add(int x, int y, int w, int h, Runnable action, String key) {
        Ui.Button button = new Ui.Button(x, y, w, h, action);
        if (key != null) button.label(textRenderer, Text.translatable(key));
        buttons.add(button);
        return button;
    }

    private void select() {
        for (int i = 0; i < 4; i++) toolButtons[i].selected = i == tool;
    }

    private void showHex() {
        String text = hex.length() > 0 ? "#" + hex + "_" : String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
        hexText = Text.literal(text).asOrderedText();
    }

    private void type(char digit) {
        hex.append(digit);
        if (hex.length() == 6) {
            color = 0xFF000000 | Integer.parseInt(hex.toString(), 16);
            hex.setLength(0);
        }
        showHex();
    }

    private void remember() {
        if (undo.size() >= MAX_UNDO) undo.removeLast();
        undo.push(pixels.clone());
    }

    private void undo() {
        if (undo.isEmpty()) return;
        pixels = undo.pop();
        int restored = pixels.length == 256 ? 16 : 32;
        if (restored != size) {
            size = restored;
            clearAndInit();
        }
    }

    private void clear() {
        remember();
        pixels = new int[size * size];
    }

    /** 16 <-> 32 с переносом рисунка (ближайший сосед). */
    private void resize() {
        remember();
        int next = size == 16 ? 32 : 16;
        int[] out = new int[next * next];
        for (int y = 0; y < next; y++) {
            for (int x = 0; x < next; x++) out[y * next + x] = pixels[y * size / next * size + x * size / next];
        }
        pixels = out;
        size = next;
        clearAndInit();
    }

    /** Свой сохранённый рисунок, иначе выбранный 2D-скин, иначе ванильный алмазный предмет. */
    private void loadBase(boolean ownOnly) {
        int number = SkinManager.effective(category, material);
        if (number == SkinManager.CUSTOM || ownOnly) {
            java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()
                    .resolve("toolskins/custom_2d/" + category.id() + ".png");
            try (InputStream in = java.nio.file.Files.newInputStream(file)) {
                use(CustomSkins.read(in));
                return;
            } catch (java.io.IOException e) {
                message = Text.translatable("editor.toolskins.error").asOrderedText();
                if (ownOnly) return;
            }
        }
        if (number > 0 && number != SkinManager.CUSTOM) {
            String path = SkinManager.skin(category, number).model().getPath();
            if (load(Identifier.of("toolskins", "textures/item/" + path + ".png"))) return;
        }
        load(Identifier.of("minecraft", "textures/item/diamond_" + category.id() + ".png"));
    }

    private boolean load(Identifier id) {
        Optional<Resource> resource = client.getResourceManager().getResource(id);
        if (resource.isEmpty()) return false;
        try (InputStream in = resource.get().getInputStream()) {
            return use(CustomSkins.read(in));
        } catch (java.io.IOException e) {
            return false;
        }
    }

    private boolean use(int[] loadedPixels) {
        if (loadedPixels == null) return false;
        remember();
        pixels = loadedPixels;
        int next = pixels.length == 256 ? 16 : 32;
        if (next != size) {
            size = next;
            if (!buttons.isEmpty()) clearAndInit();
        }
        return true;
    }

    private void save() {
        if (!CustomSkins.save(category, pixels)) {
            message = Text.translatable("editor.toolskins.error").asOrderedText();
            return;
        }
        SkinManager.bind(category, Material.ALL, SkinManager.CUSTOM);
        if (material != Material.ALL) SkinManager.bind(category, material, SkinManager.CUSTOM);
        SkinConfig.save();
        client.setScreen(null);
    }

    private void paint(int x, int y) {
        int i = y * size + x;
        if (tool == BRUSH) pixels[i] = color;
        else if (tool == ERASER) pixels[i] = 0;
    }

    private void flood(int x, int y) {
        int from = pixels[y * size + x];
        if (from == color) return;
        int top = 0;
        pixels[y * size + x] = color;
        stack[top++] = y * size + x;
        while (top > 0) {
            int i = stack[--top];
            int px = i % size;
            if (px > 0 && pixels[i - 1] == from) top = visit(i - 1, top);
            if (px < size - 1 && pixels[i + 1] == from) top = visit(i + 1, top);
            if (i >= size && pixels[i - size] == from) top = visit(i - size, top);
            if (i + size < pixels.length && pixels[i + size] == from) top = visit(i + size, top);
        }
    }

    private int visit(int i, int top) {
        pixels[i] = color;
        stack[top] = i;
        return top + 1;
    }

    private boolean onCanvas(double mx, double my) {
        return mx >= canvasX && my >= canvasY && mx < canvasX + cell * size && my < canvasY + cell * size;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        for (int i = 0; i < buttons.size(); i++) {
            Ui.Button button = buttons.get(i);
            if (button.contains(mx, my)) {
                button.press();
                return true;
            }
        }
        if (mx >= sideX && mx < sideX + 128 && my >= 68 && my < 94) {
            color = PALETTE[((int) (my - 68) / 13) * 8 + (int) (mx - sideX) / 16];
            hex.setLength(0);
            showHex();
            return true;
        }
        if (onCanvas(mx, my)) {
            int x = (int) (mx - canvasX) / cell;
            int y = (int) (my - canvasY) / cell;
            if (tool == PICKER) {
                if (pixels[y * size + x] != 0) {
                    color = pixels[y * size + x];
                    showHex();
                }
                tool = BRUSH;
                select();
                return true;
            }
            remember();
            if (tool == FILL) flood(x, y);
            else paint(x, y);
            lastX = x;
            lastY = y;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (lastX < 0 || tool == FILL || !onCanvas(click.x(), click.y())) return true;
        int x = (int) (click.x() - canvasX) / cell;
        int y = (int) (click.y() - canvasY) / cell;
        // соединяем точки, чтобы быстрый штрих не оставлял дырок
        int steps = Math.max(Math.abs(x - lastX), Math.abs(y - lastY));
        for (int i = 1; i <= steps; i++) {
            paint(lastX + Math.round((x - lastX) * i / (float) steps), lastY + Math.round((y - lastY) * i / (float) steps));
        }
        lastX = x;
        lastY = y;
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        lastX = -1;
        return super.mouseReleased(click);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xE01A140F);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        for (int i = 0; i < pixels.length; i++) {
            int x = canvasX + i % size * cell;
            int y = canvasY + i / size * cell;
            int argb = pixels[i] != 0 ? pixels[i] : ((i % size + i / size) & 1) == 0 ? 0xFFCDB58A : 0xFFB9A075;
            context.fill(x, y, x + cell, y + cell, argb);
        }
        Ui.border(context, canvasX - 1, canvasY - 1, cell * size + 2, cell * size + 2, Ui.COPPER);
        for (int i = 0; i < PALETTE.length; i++) {
            int x = sideX + i % 8 * 16;
            int y = 68 + i / 8 * 13;
            context.fill(x, y, x + 15, y + 12, PALETTE[i]);
            if (PALETTE[i] == color) Ui.border(context, x, y, 15, 12, 0xFFFFFFFF);
        }
        context.fill(sideX, 95, sideX + 20, 106, color);
        context.drawTextWithShadow(textRenderer, hexText, sideX + 26, 97, Ui.TEXT);
        if (message != null) context.drawTextWithShadow(textRenderer, message, sideX, 137, 0xFFFF7060);
        for (int i = 0; i < buttons.size(); i++) buttons.get(i).draw(context, textRenderer, mouseX, mouseY);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
