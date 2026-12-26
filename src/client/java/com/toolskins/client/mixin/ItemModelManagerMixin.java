// src/client/java/com/toolskins/client/mixin/ItemModelManagerMixin.java
package com.toolskins.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.toolskins.client.skin.CustomSkins;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Единая точка: через update() проходят рука от 1-го лица, 3-е лицо,
 * инвентарь, хотбар, выброшенные предметы и рамки.
 */
@Mixin(ItemModelManager.class)
public abstract class ItemModelManagerMixin {
    @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true)
    private ItemStack toolskins$custom(ItemStack stack) {
        return CustomSkins.displayStack(stack);
    }

    @ModifyExpressionValue(
            method = "update",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/item/ItemStack;get(Lnet/minecraft/component/ComponentType;)Ljava/lang/Object;"))
    private Object toolskins$swapModel(Object original, @Local(argsOnly = true) ItemStack stack) {
        Skin skin = SkinManager.activeSkin(stack);
        return skin == null ? (Identifier) original : skin.model();
    }
}
