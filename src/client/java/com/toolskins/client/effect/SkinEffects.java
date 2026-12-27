package com.toolskins.client.effect;

import com.toolskins.client.anim.HandAnimator;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.config.Stats;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Arm;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class SkinEffects {
	private static final int MINING_INTERVAL = 4;
	private static int miningTicks;
	/** Тики с последнего копания: в паузе после блока рука ещё машет, это не атака. */
	private static int ticksSinceMining = 100;

	private SkinEffects() {
	}

	public static void register() {
		ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> {
			Skin skin = SkinManager.activeSkin(player.getMainHandStack());
			if (skin == null) return;
			Stats.addBlock(skin.model().getPath());
			burst(world, skin.particle(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.9, 0, 0.05, 0);
			SkinSounds.blockBreak(skin);
		});
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClient() && !player.isSpectator() && world instanceof ClientWorld clientWorld) {
				Skin skin = SkinManager.activeSkin(player.getStackInHand(hand));
				if (skin != null) {
					Stats.addHit(skin.model().getPath());
					hitEntity(clientWorld, player, skin, entity);
				}
			}
			return ActionResult.PASS;
		});
	}

	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (world == null || player == null || client.interactionManager == null) {
			miningTicks = 0;
			return;
		}
		HandAnimator.soundTick(client);
		boolean breaking = client.interactionManager.isBreakingBlock();
		SkinSounds.tick(client, breaking);
		if (breaking) ticksSinceMining = 0;
		else if (ticksSinceMining < 100) ticksSinceMining++;
		boolean onBlock = client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK;
		if (ticksSinceMining > 6 && !onBlock && !client.options.useKey.isPressed()
				&& player.handSwinging && player.handSwingTicks == 0) {
			Skin skin = SkinManager.activeSkin(player.getMainHandStack());
			if (skin != null) {
				trail(world, player, skin);
				SkinSounds.swingOnce(skin);
			}
		}
		if (!breaking || !(client.crosshairTarget instanceof BlockHitResult hit)
				|| hit.getType() == HitResult.Type.MISS) {
			miningTicks = 0;
			return;
		}
		Skin skin = SkinManager.activeSkin(player.getMainHandStack());
		if (skin == null) return;
		if (skin.mine() != MineAnim.DEFAULT && SkinConfig.animations) {
			SkinSounds.mining(client, skin.mine(), HandAnimator.mineTicks());
		}
		if (++miningTicks % MINING_INTERVAL != 0) return;
		Direction side = hit.getSide();
		Vec3d at = hit.getPos();
		burst(world, skin.particle(),
				at.x + side.getOffsetX() * 0.1, at.y + side.getOffsetY() * 0.1, at.z + side.getOffsetZ() * 0.1,
				3, 0.3, side.getOffsetX() * 0.05, side.getOffsetY() * 0.05, side.getOffsetZ() * 0.05);
	}

	private static void trail(ClientWorld world, ClientPlayerEntity player, Skin skin) {
		if (!SkinConfig.particles) return;
		ParticleEffect particle = skin.particle();
		GlintMode glint = SkinConfig.glint == GlintMode.AUTO ? skin.glint() : SkinConfig.glint;
		if (glint == GlintMode.FIRE_EMBER) particle = ParticleTypes.SMALL_FLAME;
		else if (glint == GlintMode.FROST_SHIMMER) particle = ParticleTypes.SNOWFLAKE;
		double yaw = Math.toRadians(player.getYaw());
		double pitch = Math.toRadians(player.getPitch());
		double fx = -Math.sin(yaw) * Math.cos(pitch);
		double fy = -Math.sin(pitch);
		double fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw);
		double rz = -Math.sin(yaw);
		int hand = player.getMainArm() == Arm.RIGHT ? 1 : -1;
		for (int i = -2; i <= 2; i++) {
			double offset = i * 0.3 * hand;
			world.addParticleClient(particle,
					player.getX() + fx * 1.8 + rx * offset,
					player.getEyeY() + fy * 1.8 - 0.35 - i * i * 0.04,
					player.getZ() + fz * 1.8 + rz * offset,
					fx * 0.02, 0, fz * 0.02);
		}
	}

	private static void hitEntity(ClientWorld world, PlayerEntity player, Skin skin, Entity target) {
		double y = target.getY() + target.getHeight() * 0.6;
		burst(world, skin.particle(), target.getX(), y, target.getZ(), 8, target.getWidth(), 0, 0.05, 0);
		boolean crit = player.fallDistance > 0 && !player.isOnGround() && !player.isClimbing() && !player.isTouchingWater();
		HandAnimator.startAttack(skin, crit);
		if (crit) {
			burst(world, skin.particle(), target.getX(), y + 0.3, target.getZ(), 14, target.getWidth() + 0.6, 0, 0.15, 0);
			SkinSounds.crit();
		}
	}

	private static void burst(ClientWorld world, ParticleEffect particle, double x, double y, double z,
			int count, double spread, double vx, double vy, double vz) {
		if (!SkinConfig.particles) return;
		Random random = world.getRandom();
		boolean note = particle == ParticleTypes.NOTE;
		for (int i = 0; i < count; i++) {
			world.addParticleClient(particle,
					x + (random.nextDouble() - 0.5) * spread,
					y + (random.nextDouble() - 0.5) * spread,
					z + (random.nextDouble() - 0.5) * spread,
					note ? random.nextDouble() : vx + (random.nextDouble() - 0.5) * 0.1,
					vy + (random.nextDouble() - 0.5) * 0.1,
					vz + (random.nextDouble() - 0.5) * 0.1);
		}
	}
}
