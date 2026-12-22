package com.bleachmod.client.input;

import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.posture.ClientPosture;
import com.bleachmod.common.posture.PostureKeys;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;

/** Splits shared keys: exactly one of the two is active at any time. */
public enum PostureKeyContext implements IKeyConflictContext {
    IN_POSTURE {
        @Override
        public boolean isActive() {
            Minecraft mc = Minecraft.getInstance();
            return mc.player != null && PostureKeys.inPosture(mc.screen != null, mc.player.isAlive(),
                    ClientPosture.current(), ClientVisualConfig.COMBAT_BAR.get());
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this || other == KeyConflictContext.IN_GAME || other == KeyConflictContext.UNIVERSAL;
        }
    },

    /** For the vanilla keys under the posture keys; stays active in screens (inventory uses 1-9). */
    OUT_OF_POSTURE {
        @Override
        public boolean isActive() {
            return !IN_POSTURE.isActive();
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other != IN_POSTURE;
        }
    }
}
