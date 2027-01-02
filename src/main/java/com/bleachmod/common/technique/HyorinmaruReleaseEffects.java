package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.bleachmod.common.events.BleachEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What is heard of a release by everybody. What is seen is drawn by the clients: client.kido.CrescentBody and client.kido.DaigurenBody. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID)
public final class HyorinmaruReleaseEffects {
    @SubscribeEvent public static void release(BleachEvents.FormChangeEvent event) {
        ServerPlayer p=event.getPlayer();
        if (!Reference.GROUP_ZANPAKUTO.equals(event.getNewGroup()) || !RyujinReleaseEffects.shouldRelease(event.getOldForm(),event.getNewForm())) return;
        PlayerCapability.get(p).ifPresent(d->{
            if (!CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity())) return;
            boolean bankai=Reference.FORM_BANKAI.equals(event.getNewForm());
            p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.GLASS_BREAK,p.getSoundSource(),1,bankai?0.6F:1);
            if(bankai) {
                p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.ENDER_DRAGON_GROWL,p.getSoundSource(),0.3F,1.3F);
            }
        });
    }
}
