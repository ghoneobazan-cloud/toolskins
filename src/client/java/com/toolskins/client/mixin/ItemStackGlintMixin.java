package com.toolskins.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.toolskins.client.config.GlintMode;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Skin;
import com.toolskins.client.skin.SkinManager;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public abstract class ItemStackGlintMixin {
	@ModifyReturnValue(method = "hasGlint", at = @At("RETURN"))
	private boolean toolskins$glint(boolean original) {
		Skin skin = SkinManager.activeSkin((ItemStack) (Object) this);
		if (skin == null) return original;
		GlintMode mode = SkinConfig.glint;
		if (mode == GlintMode.ON) return true;
		if (mode == GlintMode.OFF) return false;
		// При переливе ванильный фиолетовый блеск скрывается, иначе он забивает цвет.
		if (mode.isAura() || skin.glint().isAura()) return false;
		return original;
	}
}
