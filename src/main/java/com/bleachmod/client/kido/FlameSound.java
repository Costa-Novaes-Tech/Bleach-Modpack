package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.TaimatsuPath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;

/** What the fire of Ryujin Jakka sounds like: a low roar under a wide breath of air, and silence before it opens. Only sounds of the game and of this mod. */
final class FlameSound {
    /** The long fire of the Bankai scene, twelve seconds that repeat. */ static final SoundEvent FIRE = SoundEvent.createVariableRangeEvent(Reference.id("effect.ryujin_solar_fire"));
    private FlameSound() { }
    /** A sound that goes on as long as the fire does, at its owner; {@link #wanted} is how loud it should be and it gets there slowly. */
    static final class Roar extends AbstractTickableSoundInstance {
        float wanted; final float slow; private Roar(SoundEvent what, float pitch, float slow) { super(what, SoundSource.PLAYERS, RandomSource.create()); looping = true; delay = 0; volume = .01F; this.pitch = pitch; this.slow = slow; attenuation = Attenuation.LINEAR; }
        @Override public void tick() { volume += (wanted - volume) * slow; if (wanted <= 0 && volume < .02F) stop(); }
        @Override public boolean canStartSilent() { return true; }
        void move(double x, double y, double z) { this.x = x; this.y = y; this.z = z; } Roar wind;
    }
    static Roar roar(Minecraft mc, SoundEvent what, float pitch, float slow, double x, double y, double z) { var r = new Roar(what, pitch, slow); r.move(x, y, z); mc.getSoundManager().play(r); return r; }
    static void play(Minecraft mc, SoundEvent what, double x, double y, double z, float volume, float pitch) { mc.getSoundManager().play(new SimpleSoundInstance(what, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), x, y, z)); }

    static void turn(Minecraft mc, FlameArts.Turning t, double age) {
        double[] at = t.was[Math.floorMod(t.ticks - 1, t.was.length)];
        if (age < 0) return; double own = FlameArts.eyes(mc) == t.owner ? .5 : 1; /* who stands in the middle hears all of it at once */ if (t.roar == null) { if (age > TaimatsuPath.LASTS - 5) return; t.roar = roar(mc, FIRE, .78F, .30F, at[0], at[1] + 2, at[2]); t.roar.wind = roar(mc, SoundEvents.ELYTRA_FLYING, .55F, .22F, at[0], at[1] + 4, at[2]); if (age < 6) { play(mc, SoundEvents.GENERIC_EXPLODE, at[0], at[1] + 1, at[2], (float) (1.6F * own), .52F); play(mc, SoundEvents.FIRECHARGE_USE, at[0], at[1] + 1, at[2], (float) (1.5F * own), .50F); play(mc, SoundEvents.BLAZE_SHOOT, at[0], at[1] + 1, at[2], (float) (1.0F * own), .45F); } }
        boolean over = age > t.end; t.roar.wanted = over ? 0 : (float) (2.2 * own * own); t.roar.wind.wanted = over ? 0 : (float) (.55 * own); t.roar.move(at[0], at[1] + 2, at[2]); t.roar.wind.move(at[0], at[1] + 4, at[2]);
        if (!over && Math.floorMod((long) age, TaimatsuPath.EVERY) == 0) play(mc, SoundEvents.FIRE_AMBIENT, at[0], at[1] + 1, at[2], (float) (1.3 * own), .62F); // it beats with the blow
        if (over && age - t.end <= 1) play(mc, SoundEvents.FIRE_EXTINGUISH, at[0], at[1] + 6, at[2], .55F, .45F);
    }
    static void stop(FlameArts.Turning t) { if (t.roar != null) { t.roar.wanted = 0; t.roar.wind.wanted = 0; } }
}
