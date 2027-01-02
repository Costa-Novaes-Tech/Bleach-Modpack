package com.bleachmod.common.technique;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Temporary armor has no inventory items, saved buff or permanent attribute modifier. */
public final class IceArmorService {
    public static final int DURATION = 120;
    public static final float REDUCTION = 0.25F;
    private record Armor(ServerPlayer owner, long expires, int art) { }
    private static final Map<UUID, Armor> ACTIVE = new HashMap<>();
    private IceArmorService() { }
    public static void begin(ServerPlayer p, PlayerData d) {
        long now = p.level().getGameTime(), expires = now + DURATION;
        var old = ACTIVE.get(p.getUUID());
        if (old != null && old.expires > now) BladeArtService.end(old.art);
        // Running out is not being cut short: from that tick on the art is left to finish by itself.
        int art = BladeArtService.open(p, BladeArtS2C.COAT, DURATION, DURATION, () -> p.level().getGameTime() >= expires || active(p));
        ACTIVE.put(p.getUUID(), new Armor(p, expires, art));
        d.getCharacter().setIceArmorVisual(true); SyncHelper.appearance(p);
        sound(p, 0);
    }
    public static boolean active(ServerPlayer p) {
        Armor armor = ACTIVE.get(p.getUUID());
        return armor != null && armor.owner == p && armor.expires > p.level().getGameTime() && wearable(p);
    }
    private static boolean wearable(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator()
                && PlayerCapability.get(p).map(d -> d.getStatus().hasCreatedCharacter() && "shinigami".equals(d.getCharacter().getRace()) && HyorinmaruTechniqueService.equipped(p, d)
                && "sealed".equals(d.getCharacter().getActiveForm())).orElse(false);
    }
    public static void tick(ServerPlayer p) {
        Armor armor = ACTIVE.get(p.getUUID());
        if (armor == null) return;
        int age = (int) (p.level().getGameTime() - armor.expires) + DURATION;
        if (active(p)) { if (age > 0) sound(p, age); return; } // the sound of the first tick is the one of begin
        if (armor.owner == p && age >= DURATION && wearable(p)) sound(p, DURATION);
        cancel(p);
    }
    /** The frost held a blow from there. */
    public static void touched(ServerPlayer p, Vec3 from) {
        Armor armor = ACTIVE.get(p.getUUID());
        if (armor != null && active(p)) BladeArtService.touched(armor.art, from);
    }
    /** Ticks are counted from the start of the protection; {@code DURATION} is only for one that ran out. */
    private static void sound(ServerPlayer p, int age) {
        switch (age) {
            case 0, 4, 8 -> play(p, SoundEvents.POWDER_SNOW_PLACE, .5F, .6F);
            case 26, 52, 78, 104 -> play(p, SoundEvents.PLAYER_BREATH, .3F, .7F);
            case DURATION -> play(p, SoundEvents.POINTED_DRIPSTONE_BREAK, .4F, 1.6F);
            default -> { }
        }
    }
    private static void play(ServerPlayer p, SoundEvent sound, float volume, float pitch) { p.serverLevel().playSound(null, p.blockPosition(), sound, p.getSoundSource(), volume, pitch); }
    public static void cancel(ServerPlayer p) {
        Armor armor = ACTIVE.remove(p.getUUID());
        if (armor != null) {
            if (armor.owner.level().getGameTime() < armor.expires) BladeArtService.end(armor.art);
            PlayerCapability.get(p).ifPresent(d -> d.getCharacter().setIceArmorVisual(false)); SyncHelper.appearance(p);
        }
    }
    public static void clear() { for (Armor armor : java.util.List.copyOf(ACTIVE.values())) cancel(armor.owner); }
    public static void unload(net.minecraft.world.level.Level level) {
        for (Armor armor : java.util.List.copyOf(ACTIVE.values())) if (armor.owner.level() == level) cancel(armor.owner);
    }
}
