package com.bleachmod.init;

import com.bleachmod.Reference;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Custom sounds; files live in assets/bleachmod/sounds and are declared in sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Reference.MOD_ID);

    /** Zaraki shouting "Bankai" (4.16 s, mono): plays at the start of the Berserk Mode cinematic. */
    public static final RegistryObject<SoundEvent> BANKAI_ZARAKI = SOUND_EVENTS.register("voice.bankai_zaraki",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("voice.bankai_zaraki")));
    public static final RegistryObject<SoundEvent> BENIHIME_INVOCATION_MIX = SOUND_EVENTS.register("benihime.invocation_mix",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("benihime.invocation_mix")));
    public static final RegistryObject<SoundEvent> BENIHIME_ENTRANCE = SOUND_EVENTS.register("benihime.entrance",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("benihime.entrance")));

    public static final RegistryObject<SoundEvent> BENIHIME_VOICE_BANKAI = SOUND_EVENTS.register("voice.benihime_bankai",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("voice.benihime_bankai")));
    public static final RegistryObject<SoundEvent> BENIHIME_VOICE_NAME = SOUND_EVENTS.register("voice.benihime_name",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("voice.benihime_name")));
    public static final RegistryObject<SoundEvent> BENIHIME_CURTAIN = SOUND_EVENTS.register("benihime.curtain",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("benihime.curtain")));
    public static final RegistryObject<SoundEvent> BENIHIME_REVEAL = SOUND_EVENTS.register("benihime.reveal",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("benihime.reveal")));
    public static final RegistryObject<SoundEvent> BENIHIME_THREADS = SOUND_EVENTS.register("benihime.threads",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("benihime.threads")));

    // Daiguren Hyorinmaru Bankai transformation audio and triple hydra roar
    public static final RegistryObject<SoundEvent> HYORINMARU_VOICE_BANKAI = SOUND_EVENTS.register("voice.hyorinmaru_bankai",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("voice.hyorinmaru_bankai"),64));
    public static final RegistryObject<SoundEvent> HYORINMARU_VOICE_NAME = SOUND_EVENTS.register("voice.hyorinmaru_name",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("voice.hyorinmaru_name"),64));
    public static final RegistryObject<SoundEvent> HYORINMARU_ROAR = SOUND_EVENTS.register("hyorinmaru.roar",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("hyorinmaru.roar"),64));

    public static final RegistryObject<SoundEvent> HYORINMARU_THEME = SOUND_EVENTS.register("hyorinmaru.theme",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("hyorinmaru.theme")));

    // Senbonzakura Kageyoshi Bankai transformation audio and orchestral theme
    public static final RegistryObject<SoundEvent> SENBONZAKURA_VOICE_BANKAI = SOUND_EVENTS.register("voice.senbonzakura_bankai",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("voice.senbonzakura_bankai"), 64));
    public static final RegistryObject<SoundEvent> SENBONZAKURA_VOICE_NAME = SOUND_EVENTS.register("voice.senbonzakura_name",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("voice.senbonzakura_name"), 64));
    public static final RegistryObject<SoundEvent> SENBONZAKURA_THEME = SOUND_EVENTS.register("senbonzakura.theme",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("senbonzakura.theme")));

    // Ryujin Jakka / Zanka no Tachi Bankai transformation audio
    public static final RegistryObject<SoundEvent> RYUJIN_SCORE = SOUND_EVENTS.register("music.ryujin_entrance", () -> SoundEvent.createVariableRangeEvent(Reference.id("music.ryujin_entrance")));
    public static final RegistryObject<SoundEvent> RYUJIN_SCORE_COMPACT = SOUND_EVENTS.register("music.ryujin_compact", () -> SoundEvent.createVariableRangeEvent(Reference.id("music.ryujin_compact")));
    public static final RegistryObject<SoundEvent> RYUJIN_VOICE_BANKAI = SOUND_EVENTS.register("voice.ryujin_bankai",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("voice.ryujin_bankai"), 64));
    public static final RegistryObject<SoundEvent> RYUJIN_VOICE_NAME = SOUND_EVENTS.register("voice.ryujin_name",
            () -> SoundEvent.createFixedRangeEvent(Reference.id("voice.ryujin_name"), 64));

    // Denreishinki orders: placeholders mapped to vanilla events in sounds.json until the art session adds bleachmod:order/<name> files.
    public static final RegistryObject<SoundEvent> ORDER_BEEP = SOUND_EVENTS.register("order.beep",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.beep")));
    public static final RegistryObject<SoundEvent> ORDER_DEVICE_OPEN = SOUND_EVENTS.register("order.device_open",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.device_open")));
    public static final RegistryObject<SoundEvent> ORDER_DEVICE_CLOSE = SOUND_EVENTS.register("order.device_close",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.device_close")));
    public static final RegistryObject<SoundEvent> ORDER_RIFT_CRACK = SOUND_EVENTS.register("order.rift_crack",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.rift_crack")));
    public static final RegistryObject<SoundEvent> ORDER_HOLLOW_HOWL = SOUND_EVENTS.register("order.hollow_howl",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.hollow_howl")));
    public static final RegistryObject<SoundEvent> ORDER_KONSO_SEAL = SOUND_EVENTS.register("order.konso_seal",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.konso_seal")));
    public static final RegistryObject<SoundEvent> ORDER_SOUL_ASCEND = SOUND_EVENTS.register("order.soul_ascend",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.soul_ascend")));
    public static final RegistryObject<SoundEvent> ORDER_LURE_CRUSH = SOUND_EVENTS.register("order.lure_crush",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.lure_crush")));
    public static final RegistryObject<SoundEvent> ORDER_LURE_PULSE = SOUND_EVENTS.register("order.lure_pulse",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.lure_pulse")));
    public static final RegistryObject<SoundEvent> ORDER_SKY_CRACK = SOUND_EVENTS.register("order.sky_crack",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.sky_crack")));
    public static final RegistryObject<SoundEvent> ORDER_GARGANTA_OPEN = SOUND_EVENTS.register("order.garganta_open",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("order.garganta_open")));

    // Combat posture; files arrive with the body and sound slice.
    public static final RegistryObject<SoundEvent> POSTURE_DRAW = SOUND_EVENTS.register("posture_draw",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("posture_draw")));
    public static final RegistryObject<SoundEvent> POSTURE_SHEATHE = SOUND_EVENTS.register("posture_sheathe",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("posture_sheathe")));
    public static final RegistryObject<SoundEvent> POSTURE_REFUSED = SOUND_EVENTS.register("posture_refused",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("posture_refused")));
    public static final RegistryObject<SoundEvent> POSTURE_SLOT_FLIP = SOUND_EVENTS.register("posture_slot_flip",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("posture_slot_flip")));
    public static final RegistryObject<SoundEvent> POSTURE_READY = SOUND_EVENTS.register("posture_ready",
            () -> SoundEvent.createVariableRangeEvent(Reference.id("posture_ready")));

    private ModSounds() {
    }
}
