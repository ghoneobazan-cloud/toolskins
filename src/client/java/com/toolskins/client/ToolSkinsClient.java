package com.toolskins.client;

import com.toolskins.client.anim.HandAnimator;
import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.config.Stats;
import com.toolskins.client.skin.CustomSkins;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import com.toolskins.client.effect.AuraTint;
import com.toolskins.client.effect.SkinEffects;
import com.toolskins.client.gui.RpgScreen;
import com.toolskins.client.hud.DurabilityHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class ToolSkinsClient implements ClientModInitializer {
	public static final String MOD_ID = "toolskins";

	private static KeyBinding openKey;
	private static KeyBinding inspectKey;

	@Override
	public void onInitializeClient() {
		AuraTint.register();
		SkinConfig.load();
		CustomSkins.load();
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Stats.flush());
		SkinEffects.register();
		DurabilityHud.register();
		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
		openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.toolskins.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
		inspectKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.toolskins.inspect", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			HandAnimator.tick(client);
			SkinEffects.tick(client);
			Stats.tick();
			while (openKey.wasPressed()) {
				if (client.player != null && client.currentScreen == null) {
					client.setScreen(new RpgScreen(openKey));
				}
			}
			while (inspectKey.wasPressed()) {
				if (client.player != null && client.currentScreen == null) {
					HandAnimator.startInspect();
				}
			}
		});
	}
}
