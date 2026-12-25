// src/client/java/com/toolskins/client/effect/SkinSounds.java
package com.toolskins.client.effect;

import com.toolskins.client.config.SkinConfig;
import com.toolskins.client.skin.Rarity;
import com.toolskins.client.skin.Skin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Локальные звуки: играются только в этом клиенте, на сервер ничего не уходит. */
public final class SkinSounds {
    private SkinSounds() {
    }

    static void swing(Skin skin) {
        switch (skin.swing()) {
            case SLASH, SWEEP -> play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.25f, 0.30f);
            case THRUST -> play(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.35f, 0.30f);
            case SPIN, WHIRL -> play(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.45f, 0.25f);
            case SLAM -> play(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.7f, 0.40f);
            case SHAKE, DRILL -> play(SoundEvents.BLOCK_GRINDSTONE_USE, 1.6f, 0.18f);
            case CHOP, UPPERCUT -> play(SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 0.85f, 0.35f);
        }
    }

    static void blockBreak(Skin skin) {
        if (skin.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()) {
            play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.55f);
        } else {
            play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f + skin.number() * 0.02f, 0.15f);
        }
    }

    static void crit() {
        play(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.45f);
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        if (SkinConfig.sounds) {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.ui(sound, pitch, volume));
        }
    }
}
