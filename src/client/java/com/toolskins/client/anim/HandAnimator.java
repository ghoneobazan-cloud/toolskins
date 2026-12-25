// src/client/java/com/toolskins/client/anim/HandAnimator.java
package com.toolskins.client.anim;

import com.toolskins.client.config.HandTransform;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;

/** Всё, что двигает предмет от первого лица. Только translate/rotate/scale, без аллокаций. */
public final class HandAnimator {
    private static final long EQUIP_NANOS = 380_000_000L;
    private static final long INSPECT_NANOS = 2_400_000_000L;
    private static final long SPIN_NANOS = 420_000_000L;
    private static final float RAD = (float) (Math.PI / 180.0);
    private static final Quaternionf ROTATION = new Quaternionf();

    // [0] главная рука, [1] вторая
    private static final Item[] lastItem = new Item[2];
    private static final long[] equipStart = new long[2];
    private static boolean slotChanged;
    private static int lastSlot = -1;
    private static long inspectStart;
    private static boolean inspecting;

    private HandAnimator() {
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null) {
            lastSlot = -1;
            inspecting = false;
            return;
        }
        int slot = client.player.getInventory().getSelectedSlot();
        if (slot != lastSlot) {
            lastSlot = slot;
            slotChanged = true;
            inspecting = false;
        }
    }

    public static void startInspect() {
        inspecting = true;
        inspectStart = System.nanoTime();
    }

    public static void apply(MatrixStack matrices, AbstractClientPlayerEntity player, Hand hand,
                             ItemStack stack, float swingProgress) {
        boolean main = hand == Hand.MAIN_HAND;
        Arm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == Arm.RIGHT ? 1 : -1;

        viewModel(matrices, main ? SkinConfig.MAIN_HAND : SkinConfig.OFF_HAND, side);
        if (!SkinConfig.animations) {
            return;
        }

        long now = System.nanoTime();
        int index = main ? 0 : 1;
        boolean newSlot = main && slotChanged
                && (stack == player.getMainHandStack() || ItemStack.areEqual(stack, player.getMainHandStack()));
        if (stack.getItem() != lastItem[index] || newSlot) {
            lastItem[index] = stack.getItem();
            equipStart[index] = now;
            if (main) {
                slotChanged = false;
                inspecting = false;
            }
        }

        boolean mining = main && isMining(player);
        if (main && inspecting) {
            float t = (now - inspectStart) / (float) INSPECT_NANOS;
            if (t >= 1.0f || swingProgress > 0.0f || mining) {
                inspecting = false;
            } else {
                inspect(matrices, t, side);
                return;
            }
        }

        Skin skin = SkinManager.activeSkin(stack);
        if (skin == null) {
            return;
        }
        float equip = (now - equipStart[index]) / (float) EQUIP_NANOS;
        if (equip < 1.0f) {
            equip(matrices, Math.max(0.0f, equip), side, skin.rarity());
        }
        if (mining && skin.spinsWhileMining()) {
            // Непрерывное вращение вокруг оси рукояти, пока идёт добыча.
            float angle = (now % SPIN_NANOS) / (float) SPIN_NANOS * 360.0f;
            matrices.translate(0.0f, (float) Math.sin(angle * RAD * 3) * 0.012f, -0.12f);
            rotate(matrices, 0.0f, side * angle, 0.0f);
        } else if (swingProgress > 0.0f) {
            skin.swing().apply(matrices, swingProgress, side, skin.strength());
        }
    }

    private static boolean isMining(AbstractClientPlayerEntity player) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity self = client.player;
        return player == self && client.interactionManager != null && client.interactionManager.isBreakingBlock();
    }

    private static void viewModel(MatrixStack matrices, HandTransform t, int side) {
        matrices.translate(side * t.x, t.y, t.z);
        if (t.rotation != 0.0f) {
            rotate(matrices, 0.0f, 0.0f, side * t.rotation);
        }
        if (t.scale != 1.0f) {
            matrices.scale(t.scale, t.scale, t.scale);
        }
    }

    private static void equip(MatrixStack matrices, float t, int side, Rarity rarity) {
        float left = (1.0f - t) * (1.0f - t);
        matrices.translate(0.0f, -0.2f * left, 0.0f);
        // Легендарные и мифические делают полный оборот при доставании.
        float spin = rarity.ordinal() >= Rarity.LEGENDARY.ordinal() ? side * 360.0f * (1.0f - left) : 0.0f;
        rotate(matrices, -55.0f * left, spin, side * 60.0f * left);
    }

    private static void inspect(MatrixStack matrices, float t, int side) {
        float envelope = smooth(Math.min(t / 0.18f, 1.0f)) * smooth(Math.min((1.0f - t) / 0.18f, 1.0f));
        float wave = (float) Math.sin(t * Math.PI * 2);
        matrices.translate(-side * 0.32f * envelope, 0.12f * envelope, -0.08f * envelope);
        rotate(matrices, -12.0f * envelope, side * 75.0f * wave * envelope,
                side * 28.0f * (float) Math.sin(t * Math.PI) * envelope);
    }

    private static float smooth(float t) {
        return t * t * (3.0f - 2.0f * t);
    }

    private static void rotate(MatrixStack matrices, float x, float y, float z) {
        matrices.multiply(ROTATION.rotationXYZ(x * RAD, y * RAD, z * RAD));
    }
}
