package com.bleachmod.client.posture;

import com.bleachmod.Reference;
import com.bleachmod.common.ZanpakutoCarry;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.SheathSoundCue;
import com.bleachmod.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.Map;

/** Draw and sheathe sounds, played by each observer from the public carry state (16 blocks). */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PostureSounds {
    // Keyed by instance: a respawned player is a new first sight.
    private static final Map<AbstractClientPlayer, SheathSoundCue> CUES = new IdentityHashMap<>();

    private PostureSounds() { }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) { CUES.clear(); return; }
        CUES.keySet().removeIf(player -> player.isRemoved() || player.level() != level);
        for (AbstractClientPlayer player : level.players()) {
            PlayerCapability.get(player).ifPresent(data -> {
                // No sight until the appearance has arrived.
                if (!data.getStatus().hasCreatedCharacter()) return;
                int state = player == mc.player ? ZanpakutoCarry.state(player, data) : data.getCharacter().getCarryState();
                var cue = CUES.computeIfAbsent(player, ignored -> new SheathSoundCue())
                        .update(state, data.getCharacter().getZanpakutoIdentity());
                if (cue == SheathSoundCue.Cue.NONE) return;
                var sound = cue == SheathSoundCue.Cue.DRAW ? ModSounds.POSTURE_DRAW : ModSounds.POSTURE_SHEATHE;
                level.playLocalSound(player.getX(), player.getY() + 1, player.getZ(), sound.get(), SoundSource.PLAYERS,
                        1, .96F + player.getRandom().nextFloat() * .08F, false);
            });
        }
    }
}
