package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.kido.NozarashiArts;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.NozarashiSealedChoreography;
import com.bleachmod.init.ModItems;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** The pose of an art of the sealed Nozarashi on a player, as {@link RyujinSealedVisuals} does it. Its clock is that of the picture, in {@link NozarashiArts}; it runs past the blow, and then any action takes the body back. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class NozarashiSealedVisuals {
    private NozarashiSealedVisuals() { }
    /** What the body and the hands show right now: the art, its age and how much of it is left, 0 to 1. */
    public record Now(String kind, float age, float weight) { }
    /** Ticks a pose takes to give the body back when it is cut short. */
    private static final double EASE_OUT = 4;
    /** By owner: the art an action of his ended, and when. */
    private record Dropped(int art, double at) { }
    private static final Map<Integer, Dropped> DROPPED = new HashMap<>();

    static void clear() { DROPPED.clear(); }
    private static boolean holds(AbstractClientPlayer p) {
        return p.getMainHandItem().is(ModItems.NOZARASHI.get()) && !com.bleachmod.common.posture.SheathedWeapon.is(p.getMainHandItem()) && PlayerCapability.get(p).map(d -> CharacterData.NOZARASHI.equals(d.getCharacter().getZanpakutoIdentity()) && Reference.FORM_SEALED.equals(d.getCharacter().getActiveForm())).orElse(false);
    }
    public static Now now(AbstractClientPlayer p, float partial) {
        var g = NozarashiArts.gesture(p.getId(), partial); if (g == null || g.age() >= NozarashiSealedChoreography.length(g.kind()) || !p.isAlive() || p.isSpectator() || p.isSleeping() || ZanpakutoReleaseAnimation.active(p)) return null;
        double since = g.cut(); var dropped = DROPPED.get(p.getId()); if (dropped != null && dropped.art == g.id()) { double own = ImpactClock.now(partial) - dropped.at; since = Double.isNaN(since) ? own : Math.max(since, own); }
        float weight = Double.isNaN(since) ? 1 : (float) Mth.clamp(1 - since / EASE_OUT, 0, 1); return weight <= 0 || Double.isNaN(since) && !holds(p) ? null : new Now(g.kind(), (float) Math.max(0, g.age()), weight);
    }
    static boolean posing(AbstractClientPlayer p) { return now(p, Minecraft.getInstance().getFrameTime()) != null; }
    private static void drop(AbstractClientPlayer p, int art) { var old = DROPPED.get(p.getId()); if (old == null || old.art != art) DROPPED.put(p.getId(), new Dropped(art, ImpactClock.now(Minecraft.getInstance().getFrameTime()))); }

    /** The other shoulder comes to the grip, or to the eye, with its hand. */
    static Vec3f shrug(AbstractClientPlayer p, Now now, String part, TransformType type, Vec3f value) {
        boolean right = p.getMainArm() == HumanoidArm.RIGHT; if (type != TransformType.POSITION || !part.equals(right ? "leftArm" : "rightArm")) return value; var by = NozarashiSealedChoreography.shrug(now.kind(), now.age()); float w = now.weight(), sign = right ? 1 : -1;
        return new Vec3f(value.getX() - (float) by.x * sign * w, value.getY() - (float) by.z * w, value.getZ() - (float) by.y * w);
    }

    /** Guarding, dodging or being stunned takes the body back at once; after the blow, so does anything else. Walking only takes the legs. */
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        DROPPED.keySet().removeIf(id -> NozarashiArts.gesture(id, 0) == null);
        for (var p : mc.level.players()) {
            var g = NozarashiArts.gesture(p.getId(), 0); if (g == null) continue;
            if (p.isUsingItem() || p.isFallFlying() || !holds(p) || PlayerCapability.get(p).map(d -> d.getGuard().shownActive() || d.getGuard().shownBroken() || d.getStatus().isDodging()).orElse(true)
                    || g.age() >= NozarashiSealedChoreography.busy(g.kind()) && p.swinging) drop(p, g.id());
        }
    }
}
