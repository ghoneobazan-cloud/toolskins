// src/client/java/com/toolskins/client/mixin/ItemStackGlintMixin.java
package com.toolskins.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.SkinManager;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Блеск АВТО / ВКЛ / ВЫКЛ, только для инструментов со скином. Чары не меняются. */
@Mixin(ItemStack.class)
public abstract class ItemStackGlintMixin {
    @ModifyReturnValue(method = "hasGlint", at = @At("RETURN"))
    private boolean toolskins$glint(boolean original) {
        GlintMode mode = SkinConfig.glint;
        if (mode == GlintMode.AUTO || SkinManager.activeSkin((ItemStack) (Object) this) == null) {
            return original;
        }
        return mode == GlintMode.ON;
    }
}
