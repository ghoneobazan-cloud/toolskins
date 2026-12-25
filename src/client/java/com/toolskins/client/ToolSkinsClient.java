// src/client/java/com/toolskins/client/ToolSkinsClient.java
package com.toolskins.client;

import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.effect.SkinEffects;
import com.toolskins.client.gui.SkinScreen;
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

    @Override
    public void onInitializeClient() {
        SkinConfig.load();
        SkinEffects.register();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.toolskins.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SkinEffects.tick(client);
            while (openKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new SkinScreen(openKey));
                }
            }
        });
    }
}
