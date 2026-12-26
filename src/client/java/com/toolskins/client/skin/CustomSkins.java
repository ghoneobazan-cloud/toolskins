package com.toolskins.client.skin;

import com.toolskins.client.config.GlintMode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;

/**
 * Нарисованные в редакторе скины. Без перезагрузки ресурсов: модель custom16/custom32
 * состоит из кубиков-пикселей, а видимость и цвет каждого берутся из CustomModelData
 * подменного стека (только для отрисовки, настоящий предмет не меняется).
 */
public final class CustomSkins {
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("toolskins/custom_2d");
    private static final Identifier MODEL_16 = Identifier.of("toolskins", "custom16");
    private static final Identifier MODEL_32 = Identifier.of("toolskins", "custom32");
    private static final int COUNT = ToolCategory.VALUES.length;
    private static final int[][] PIXELS = new int[COUNT][];
    /** [категория][0 без блеска, 1 с блеском] */
    private static final ItemStack[][] STACKS = new ItemStack[COUNT][2];
    private static final Identifier[] IDS = new Identifier[COUNT];

    static {
        for (ToolCategory c : ToolCategory.VALUES) IDS[c.ordinal()] = Identifier.of("toolskins", "custom_" + c.id());
    }

    private CustomSkins() {
    }

    static Identifier id(ToolCategory category) {
        return IDS[category.ordinal()];
    }

    public static void load() {
        for (ToolCategory c : ToolCategory.VALUES) {
            Path file = DIR.resolve(c.id() + ".png");
            if (!Files.exists(file)) continue;
            try (InputStream in = Files.newInputStream(file)) {
                int[] pixels = read(in);
                if (pixels != null) set(c, pixels);
            } catch (IOException e) {
                LoggerFactory.getLogger("toolskins").warn("Не удалось прочитать {}", file, e);
            }
        }
    }

    /** ARGB-пиксели квадратного PNG 16x16 или 32x32, иначе null. */
    public static int[] read(InputStream in) throws IOException {
        try (NativeImage image = NativeImage.read(in)) {
            int n = image.getWidth();
            if (image.getHeight() != n || (n != 16 && n != 32)) return null;
            int[] out = new int[n * n];
            for (int i = 0; i < out.length; i++) out[i] = image.getColorArgb(i % n, i / n);
            return out;
        }
    }

    public static boolean save(ToolCategory category, int[] pixels) {
        int n = pixels.length == 256 ? 16 : 32;
        try (NativeImage image = new NativeImage(n, n, true)) {
            for (int i = 0; i < pixels.length; i++) image.setColorArgb(i % n, i / n, pixels[i]);
            Files.createDirectories(DIR);
            image.writeTo(DIR.resolve(category.id() + ".png"));
        } catch (IOException e) {
            LoggerFactory.getLogger("toolskins").warn("Не удалось сохранить скин", e);
            return false;
        }
        set(category, pixels.clone());
        return true;
    }

    public static boolean has(ToolCategory category) {
        return PIXELS[category.ordinal()] != null;
    }

    private static void set(ToolCategory category, int[] pixels) {
        int c = category.ordinal();
        PIXELS[c] = pixels;
        STACKS[c][0] = null;
        STACKS[c][1] = null;
    }

    /** Вызывается миксином на каждую отрисовку предмета; стеки кэшируются. */
    public static ItemStack displayStack(ItemStack stack) {
        if (stack.isEmpty()) return stack;
        ToolCategory category = null;
        Identifier model = stack.get(DataComponentTypes.ITEM_MODEL);
        for (int i = 0; i < COUNT; i++) {
            if (IDS[i].equals(model)) category = ToolCategory.VALUES[i];
        }
        if (category == null) {
            Skin skin = SkinManager.activeSkin(stack);
            if (skin == null || skin.number() != SkinManager.CUSTOM) return stack;
            category = ToolCategory.of(stack.getItem());
        }
        int c = category.ordinal();
        int[] pixels = PIXELS[c];
        if (pixels == null) return stack;
        boolean glint = stack.hasGlint();
        int g = glint ? 1 : 0;
        if (STACKS[c][g] == null) {
            List<Boolean> flags = new ArrayList<>(pixels.length);
            List<Integer> colors = new ArrayList<>(pixels.length);
            for (int argb : pixels) {
                flags.add((argb >>> 24) >= 128);
                colors.add(argb | 0xFF000000);
            }
            ItemStack copy = new ItemStack(category.previewItem());
            copy.set(DataComponentTypes.ITEM_MODEL, pixels.length == 256 ? MODEL_16 : MODEL_32);
            copy.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                    new CustomModelDataComponent(List.of(), flags, List.of(), colors));
            copy.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, glint);
            STACKS[c][g] = copy;
        }
        return STACKS[c][g];
    }
}
