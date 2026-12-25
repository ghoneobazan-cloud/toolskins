// src/client/java/com/toolskins/client/effect/SkinEffects.java
package com.toolskins.client.effect;

import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Arm;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/**
 * Клиентские частицы и звуки. Читается только то, что игрок делает сам:
 * предмет в руке и блок под прицелом во время добычи (его грань). Блоки и руды не сканируются.
 */
public final class SkinEffects {
    private static final int MINING_INTERVAL = 4;
    private static int miningTicks;

    private SkinEffects() {
    }

    public static void register() {
        ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> {
            Skin skin = SkinManager.activeSkin(player.getMainHandStack());
            if (skin != null) {
                burst(world, skin, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.9, 0, 0.05, 0);
                SkinSounds.blockBreak(skin);
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && !player.isSpectator() && world instanceof ClientWorld clientWorld) {
                Skin skin = SkinManager.activeSkin(player.getStackInHand(hand));
                if (skin != null) {
                    hitEntity(clientWorld, player, skin, entity);
                }
            }
            // PASS: атака идёт обычным ванильным путём.
            return ActionResult.PASS;
        });
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (client.world == null || player == null || client.interactionManager == null) {
            miningTicks = 0;
            return;
        }
        boolean mining = client.interactionManager.isBreakingBlock();

        // Первый тик нового взмаха (вне добычи): шлейф и звук.
        if (!mining && player.handSwinging && player.handSwingTicks == 0) {
            Skin skin = SkinManager.activeSkin(player.getMainHandStack());
            if (skin != null) {
                trail(client.world, player, skin);
                SkinSounds.swing(skin);
            }
        }

        if (!mining || !(client.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            miningTicks = 0;
            return;
        }
        if (miningTicks++ % MINING_INTERVAL != 0) {
            return;
        }
        Skin skin = SkinManager.activeSkin(player.getMainHandStack());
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

    /** Дуга из частиц перед камерой. */
    private static void trail(ClientWorld world, ClientPlayerEntity player, Skin skin) {
        if (!SkinConfig.particles) {
            return;
        }
        double yaw = Math.toRadians(player.getYaw());
        double pitch = Math.toRadians(player.getPitch());
        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);
        int side = player.getMainArm() == Arm.RIGHT ? 1 : -1;
        for (int i = -2; i <= 2; i++) {
            double s = i * 0.3 * side;
            world.addParticleClient(skin.particle(),
                    player.getX() + fx * 1.8 + rx * s,
                    player.getEyeY() + fy * 1.8 - 0.35 - i * i * 0.04,
                    player.getZ() + fz * 1.8 + rz * s,
                    fx * 0.02, 0.0, fz * 0.02);
        }
    }

    private static void hitEntity(ClientWorld world, PlayerEntity player, Skin skin, Entity entity) {
        double y = entity.getY() + entity.getHeight() * 0.6;
        burst(world, skin, entity.getX(), y, entity.getZ(), 8, entity.getWidth(), 0, 0.05, 0);
        boolean crit = player.fallDistance > 0 && !player.isOnGround()
                && !player.isClimbing() && !player.isTouchingWater();
        if (crit) {
            burst(world, skin, entity.getX(), y + 0.3, entity.getZ(), 14, entity.getWidth() + 0.6, 0, 0.15, 0);
            SkinSounds.crit();
        }
    }

    private static void burst(ClientWorld world, Skin skin, double x, double y, double z,
            int count, double spread, double vx, double vy, double vz) {
        if (!SkinConfig.particles) {
            return;
        }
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
