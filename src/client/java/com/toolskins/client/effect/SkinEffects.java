// src/client/java/com/toolskins/client/effect/SkinEffects.java
package com.toolskins.client.effect;

import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Только клиентские частицы: addParticleClient, ни одного пакета. */
public final class SkinEffects {
    private static final int MINING_INTERVAL = 4;
    private static int miningTicks;

    private SkinEffects() {
    }

    public static void register() {
        ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> {
            Skin skin = activeSkin(player.getMainHandStack());
            if (skin != null) {
                burst(world, skin, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.9, 0, 0.05, 0);
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && !player.isSpectator() && world instanceof ClientWorld clientWorld) {
                Skin skin = activeSkin(player.getStackInHand(hand));
                if (skin != null) {
                    hitEntity(clientWorld, skin, entity);
                }
            }
            // PASS: атака идёт обычным ванильным путём.
            return ActionResult.PASS;
        });
    }

    /** Раз в тик: частицы на грани блока, пока идёт добыча. */
    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.interactionManager == null
                || !client.interactionManager.isBreakingBlock()
                || !(client.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            miningTicks = 0;
            return;
        }
        if (miningTicks++ % MINING_INTERVAL != 0) {
            return;
        }
        Skin skin = activeSkin(client.player.getMainHandStack());
        if (skin == null) {
            return;
        }
        Direction side = hit.getSide();
        Vec3d pos = hit.getPos();
        burst(client.world, skin,
                pos.x + side.getOffsetX() * 0.1, pos.y + side.getOffsetY() * 0.1, pos.z + side.getOffsetZ() * 0.1,
                3, 0.3,
                side.getOffsetX() * 0.05, side.getOffsetY() * 0.05, side.getOffsetZ() * 0.05);
    }

    private static Skin activeSkin(net.minecraft.item.ItemStack stack) {
        return SkinConfig.particles ? SkinManager.activeSkin(stack) : null;
    }

    private static void hitEntity(ClientWorld world, Skin skin, Entity entity) {
        burst(world, skin, entity.getX(), entity.getY() + entity.getHeight() * 0.6, entity.getZ(),
                8, entity.getWidth(), 0, 0.05, 0);
    }

    private static void burst(ClientWorld world, Skin skin, double x, double y, double z,
            int count, double spread, double vx, double vy, double vz) {
        Random random = world.getRandom();
        boolean note = skin.particle() == ParticleTypes.NOTE; // у нот скорость X задаёт цвет
        for (int i = 0; i < count; i++) {
            world.addParticleClient(skin.particle(),
                    x + (random.nextDouble() - 0.5) * spread,
                    y + (random.nextDouble() - 0.5) * spread,
                    z + (random.nextDouble() - 0.5) * spread,
                    note ? random.nextDouble() : vx + (random.nextDouble() - 0.5) * 0.1,
                    vy + (random.nextDouble() - 0.5) * 0.1,
                    vz + (random.nextDouble() - 0.5) * 0.1);
        }
    }
}
