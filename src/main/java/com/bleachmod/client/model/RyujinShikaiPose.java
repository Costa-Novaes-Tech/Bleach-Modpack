package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.kido.FlameArts;
import com.bleachmod.client.kido.FlameBlade;
import com.bleachmod.client.kido.FlameFan;
import com.bleachmod.client.kido.FlameLance;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.RyujinShikaiChoreography;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.bleachmod.common.visual.RyujinShikaiChoreography.*;

/** Puts {@link RyujinShikaiChoreography} on a body. The release and the Taimatsu follow the clocks of their own fire; a blow, the swing of Better Combat it goes with. After the gesture of the rule any action takes the body back. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class RyujinShikaiPose {
    public record Now(String kind, double age, float weight) { }
    private static final class Blow { String kind; double start, lands, all; }
    /** A pose somebody left before its end: which one, by the moment it began, and when. */ private record Left(String kind, double began, double at) { }
    private static final Map<Integer, Blow> BLOWS = new HashMap<>(); private static final Map<Integer, Left> LEFT = new HashMap<>(); private static final double EASE_OUT = 5;
    private RyujinShikaiPose() { }
    /** Over the swings of Better Combat and the gestures of the techniques, under the scenes. */
    static void init() { PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("ryujin_shikai"), 3600, Animation::new); }

    /** In this form he never thrusts: nothing that was seen of him does. The swing that had the thrust keeps its time, its reach and its box. */
    public static String clip(AbstractClientPlayer p, String clip) { return clip != null && clip.equals("bettercombat:one_handed_stab") && FlameBlade.alight(p.getId()) ? "bettercombat:one_handed_uppercut_right" : clip; }
    public static void swung(AbstractClientPlayer p, String clip, float length, float upswing) { var kind = blow(clip); if (kind == null || !FlameBlade.alight(p.getId()) || !(length > 1)) { BLOWS.remove(p.getId()); return; } var b = new Blow(); b.kind = kind; b.start = ImpactClock.now(Minecraft.getInstance().getFrameTime()); b.lands = length * upswing; b.all = length; BLOWS.put(p.getId(), b); }

    /** The release or the Taimatsu on this body, whatever else it does; its beginning goes with it. */
    private static Object[] scene(AbstractClientPlayer p, float partial) {
        double now = ImpactClock.now(partial), r = FlameBlade.releasing(p.getId(), now); if (r >= 0 && r < length(RELEASE)) return new Object[]{RELEASE, r}; double f = FlameFan.age(p.getId(), now); if (f >= 0 && f < length(FAN)) return new Object[]{p.getMainArm() == HumanoidArm.RIGHT ? FAN : FAN_BACK, f}; double b = FlameLance.age(p.getId(), now); if (b >= 0 && b < length(LANCE)) return new Object[]{LANCE, b}; double t = FlameArts.turning(p.getId(), now); return t > -99 ? new Object[]{TAIMATSU, t} : null;
    }
    public static Now now(AbstractClientPlayer p, float partial) {
        if (!p.isAlive() || p.isSpectator() || p.isSleeping()) return null; double now = ImpactClock.now(partial); var s = scene(p, partial); if (s == null) return null; var kind = (String) s[0]; double age = (double) s[1]; if (age <= 0 || age >= length(kind)) return null;
        var left = LEFT.get(p.getId()); float weight = left != null && left.kind.equals(kind) && Math.abs(left.began - (now - age)) < 6 ? (float) Mth.clamp(1 - (now - left.at) / EASE_OUT, 0, 1) : 1; if (kind.equals(TAIMATSU)) weight *= FlameArts.held(p.getId(), now); return weight <= 0 ? null : new Now(kind, age, weight);
    }
    private static Now blowing(AbstractClientPlayer p, float partial) { var b = BLOWS.get(p.getId()); if (b == null) return null; double since = ImpactClock.now(partial) - ImpactClock.lag(p.getId(), partial) - b.start; return since < 0 || since >= b.all ? null : new Now(b.kind, beat(since, b.lands, b.all), 1); }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END) return; if (mc.level == null) { BLOWS.clear(); LEFT.clear(); return; } if (mc.isPaused()) return; double now = ImpactClock.ticks(); BLOWS.values().removeIf(b -> now - b.start > b.all + 2); LEFT.values().removeIf(l -> now - l.began > 260);
        for (var p : mc.level.players()) {
            var s = scene(p, 0); if (s == null) continue; var kind = (String) s[0]; double age = (double) s[1]; if (age < 1) continue; boolean free = age >= busy(kind);
            boolean taken = PlayerCapability.get(p).map(d -> d.getGuard().shownActive() || d.getGuard().shownBroken() || d.getStatus().isDodging()).orElse(false) || p.isUsingItem() || p.isFallFlying() || p.isVisuallySwimming();
            // Walking slowly he keeps his arms; running, jumping or striking he does not. Of the release, a step is enough.
            if (free && (p.swinging || BLOWS.containsKey(p.getId()) || p.isSprinting() || !p.onGround() || kind.equals(RELEASE) && p.walkAnimation.speed() > .12F || ElementalActionVisuals.busy(p) && age > busy(kind) + 1)) taken = true;
            if (!taken) continue; var old = LEFT.get(p.getId()); double began = now - age; if (old == null || !old.kind.equals(kind) || Math.abs(old.began - began) >= 6) LEFT.put(p.getId(), new Left(kind, began, now));
        }
    }
    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer p; Animation(AbstractClientPlayer p) { this.p = p; }
        @Override public boolean isActive() { return now(p, 0) != null || blowing(p, 0) != null; }
        @Override public void setupAnim(float partial) { }
        /** The swings keep the view Better Combat gives them. */
        @Override public FirstPersonMode getFirstPersonMode(float partial) { return now(p, partial) != null ? FirstPersonMode.VANILLA : FirstPersonMode.NONE; }
        @Override public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f value) {
            var n = now(p, partial); if (n == null) { n = blowing(p, partial); if (n == null || FirstPersonMode.isFirstPersonPass()) return value; if (part.equals("torso")) return type == TransformType.ROTATION || type == TransformType.BEND ? new Vec3f(0, 0, 0) : value; } // the trunk of the clip under it is not wanted
            if (!n.kind.equals(RELEASE) && !n.kind.equals(TAIMATSU) && !fan(n.kind) && !n.kind.equals(LANCE) && part.equals("head")) { if (type == TransformType.ROTATION) value = new Vec3f((float) Math.toRadians(p.getViewXRot(partial)), (float) Math.toRadians(Mth.wrapDegrees(Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot) - Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot))), 0); else return value; } // he looks at whom he cuts, and not where the clip under it would look
            if (type == TransformType.BEND && part.endsWith("Leg")) return new Vec3f(0, 0, 0); return ElementalActionVisuals.stance(p, stance(n.kind, n.age, p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1), n.weight, part, type, value, !p.getOffhandItem().isEmpty());
        }
    }
}
