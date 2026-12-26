package com.toolskins.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.toolskins.client.anim.HandAnimator;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
	/** float-аргументы метода: 0 tickProgress, 1 pitch, 2 swingProgress, 3 equipProgress. */
	@ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private float toolskins$swing(float swing,
			@Local(argsOnly = true) AbstractClientPlayerEntity player,
			@Local(argsOnly = true) Hand hand,
			@Local(argsOnly = true, ordinal = 0) float tickProgress) {
		return HandAnimator.captureSwing(swing, player, hand, tickProgress);
	}

	@ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float toolskins$equip(float equip, @Local(argsOnly = true) Hand hand) {
		return HandAnimator.equipProgress(equip, hand);
	}

	@ModifyArg(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"),
			index = 3)
	private MatrixStack toolskins$transform(MatrixStack matrices,
			@Local(argsOnly = true) AbstractClientPlayerEntity player,
			@Local(argsOnly = true) Hand hand,
			@Local(argsOnly = true) ItemStack stack) {
		HandAnimator.apply(matrices, player, hand, stack);
		return matrices;
	}
}
