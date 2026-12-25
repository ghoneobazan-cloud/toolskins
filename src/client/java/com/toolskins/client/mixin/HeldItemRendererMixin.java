// src/client/java/com/toolskins/client/mixin/HeldItemRendererMixin.java
package com.toolskins.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Дополняет матрицу прямо перед отрисовкой предмета. push/pop делает сам
 * renderFirstPersonItem, поэтому изменения не утекают. ModifyArg вместо Inject,
 * чтобы не создавать CallbackInfo каждый кадр.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @ModifyArg(
            method = "renderFirstPersonItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"),
            index = 3)
    private MatrixStack toolskins$swing(MatrixStack matrices,
            @Local(argsOnly = true) AbstractClientPlayerEntity player,
            @Local(argsOnly = true) Hand hand,
            @Local(argsOnly = true) ItemStack stack,
            // float-аргументы по порядку: tickProgress, pitch, swingProgress, equipProgress
            @Local(argsOnly = true, ordinal = 2) float swingProgress) {
        if (swingProgress > 0.0f && SkinConfig.animations) {
            Skin skin = SkinManager.activeSkin(stack);
            if (skin != null) {
                Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
                skin.swing().apply(matrices, swingProgress, arm == Arm.RIGHT ? 1 : -1, skin.strength());
            }
        }
        return matrices;
    }
}
