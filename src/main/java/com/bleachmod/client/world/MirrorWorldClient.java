package com.bleachmod.client.world;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.network.s2c.MirrorWorldS2C;
import com.bleachmod.common.world.mirror.MirrorWorld;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.server.world.BleachDimensions;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** What this player knows of the inner world of Senbonzakura: where its middle is, since when they are there, and since when they hear the name. The camera is always theirs. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class MirrorWorldClient {
    /** Petals in the air, all of them together; and rings on the water. */
    public static final int PETALS = 150, FEW_PETALS = 40, RINGS = 110;
    /** The fog of the design, and how long the world takes to open around whoever arrives. */
    private static final float NEAR = 42, FAR = 190; private static final int OPENING = 70;
    static final class Petal { double x, y, z, ox, oy, oz, dx, dy, dz; float turn, spin, size; int age, life, wet = -1; boolean burst; }
    static final class Ring { double x, z; float reach; int age, life; }
    static final List<Petal> petals = new ArrayList<>(); static final List<Ring> rings = new ArrayList<>(); private static final Map<LivingEntity, MirrorSteps> STEPS = new WeakHashMap<>(); private static final RandomSource random = RandomSource.create();
    static BlockPos floor; private static int clock, arrived = -1, named = -1; private static Object where;
    private MirrorWorldClient() { }

    public static void accept(MirrorWorldS2C m) {
        var level = Minecraft.getInstance().level; if (level == null) return; floor = m.floor(); where = level;
        switch (m.kind()) { case MirrorWorldS2C.ARRIVED -> { arrived = clock; named = -1; petals.clear(); rings.clear(); STEPS.clear(); ring(Minecraft.getInstance().player.position(), 5.5F, 50); sound(SoundEvents.AMETHYST_BLOCK_RESONATE, Minecraft.getInstance().player.position(), 1, .6F); } case MirrorWorldS2C.NAME -> named = clock; default -> { named = -1; petals.clear(); } }
    }
    static boolean here() { var level = Minecraft.getInstance().level; return level != null && level.dimension() == BleachDimensions.INNER_WORLD_SENBONZAKURA; }
    /** Ticks since the name began to be heard, or something negative. */
    static float nameAge(float partial) { return named < 0 || where != Minecraft.getInstance().level ? -1000 : clock - named + partial; }
    /** How far the change of a pair has gone, from 0 to 1. */
    static float change(int pair, float partial) { return Mth.clamp((nameAge(partial) - pair * MirrorWorld.BEAT) / MirrorWorld.CHANGE, 0, 1); }
    /** From 0, when nothing but fog is seen, to 1. */
    static float open(float partial) { if (arrived < 0 || where != Minecraft.getInstance().level) return 1; float k = Mth.clamp((clock - arrived + partial) / OPENING, 0, 1); return k * k * (3 - 2 * k); }
    static float[] fogColor(float partial) { float k = Mth.clamp(open(partial) * 1.25F, 0, 1); var c = new float[3]; for (int i = 0; i < 3; i++) c[i] = Mth.lerp(k, MirrorSky.DUSK[i], MirrorSky.backdrop().fog[i]); return c; }

    /** /bleachfundo a|b|c: the three backdrops, on this client only and until the game closes. */
    @SubscribeEvent public static void command(RegisterClientCommandsEvent e) {
        var root = net.minecraft.commands.Commands.literal("bleachfundo");
        for (var b : MirrorSky.Backdrop.values()) root.then(net.minecraft.commands.Commands.literal(b.name().toLowerCase(Locale.ROOT)).executes(c -> { MirrorSky.backdrop(b); c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.translatable("command.bleachmod.backdrop", b.name()), false); return 1; })); e.getDispatcher().register(root);
    }
    @SubscribeEvent public static void fogColor(ViewportEvent.ComputeFogColor e) { if (!here()) return; var c = fogColor((float) e.getPartialTick()); e.setRed(c[0]); e.setGreen(c[1]); e.setBlue(c[2]); }
    @SubscribeEvent public static void fog(ViewportEvent.RenderFog e) {
        if (!here() || e.getType() != net.minecraft.world.level.material.FogType.NONE || e.getCamera().getEntity() instanceof LivingEntity body && (body.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || body.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS))) return;
        // The floor ends where the game stops drawing it: the fog is always closed before that.
        float far = Math.min(FAR, Minecraft.getInstance().gameRenderer.getRenderDistance() - 6), near = NEAR * far / FAR, open = open((float) e.getPartialTick()); if (VisualComfort.reducedMotion()) open = .5F + open / 2;
        e.setNearPlaneDistance(Mth.lerp(open, 1, near)); e.setFarPlaneDistance(Mth.lerp(open * open, 15, far)); e.setFogShape(FogShape.CYLINDER); e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.isPaused()) return; clock++; if (!here() || where != mc.level) { if (!petals.isEmpty() || !rings.isEmpty()) { petals.clear(); rings.clear(); } return; }
        boolean calm = VisualComfort.reducedMotion(); int cap = calm || mc.options.particles().get() == ParticleStatus.MINIMAL ? FEW_PETALS : PETALS; int age = named < 0 ? -1 : clock - named;
        if (age >= 0) for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) { int t = age - pair * MirrorWorld.BEAT; if (t == 0) beat(pair); if (t >= 1 && t <= 7) burst(pair, calm ? 1 : 4, cap, calm); if (t == 5 || t == 12 && !calm) for (int side = -1; side <= 1; side += 2) ring(foot(pair, side), 4.4F, 34); }
        // Always a few, falling slowly from the crowns; after the name, from the sky.
        if (petals.size() < cap * .42 && random.nextInt(calm ? 5 : 2) == 0) { var p = petal(mc.player.getX() + random.nextDouble() * 36 - 18, floor.getY() + 7 + random.nextDouble() * 8, mc.player.getZ() - 12 + random.nextDouble() * 46, .09F + random.nextFloat() * .05F, calm); p.dx = calm ? 0 : -.012 + random.nextDouble() * .03; p.dy = -.035 - random.nextDouble() * .025; p.dz = calm ? 0 : -.02 * random.nextDouble(); }
        double water = floor.getY() + 1.02;
        for (var it = petals.iterator(); it.hasNext(); ) { var p = it.next(); p.ox = p.x; p.oy = p.y; p.oz = p.z; if (++p.age > p.life || p.wet >= 0 && ++p.wet > 40) { it.remove(); continue; } if (p.wet >= 0) continue;
            if (!calm) { p.dx += Math.sin(p.age * .13 + p.turn) * .0016; p.dz += Math.cos(p.age * .11 + p.turn) * .0012; } if (p.burst) { p.dx *= .95; p.dz *= .95; p.dy = Math.max(-.09, p.dy - .006); } p.x += p.dx; p.y += p.dy; p.z += p.dz; if (p.y <= water) { p.y = water; p.wet = 0; } }
        rings.removeIf(r -> ++r.age > r.life);
        for (var who : mc.level.entitiesForRendering()) if (who instanceof LivingEntity body && !body.isSpectator() && (body instanceof net.minecraft.world.entity.player.Player || body instanceof ZanpakutoSpiritEntity) && Math.abs(body.getZ() - mc.player.getZ()) < 60) {
            var steps = STEPS.computeIfAbsent(body, w -> new MirrorSteps()); steps.tick(body.getX(), body.getY(), body.getZ(), body.onGround(), body.walkAnimation.position(), body.yBodyRot, body.isCrouching(), calm, w -> wave(body, w));
            if (steps.still > 20 && steps.still % 56 == 21) ring(body.position(), 2.6F, 44);
        }
    }
    private static Petal petal(double x, double y, double z, float size, boolean calm) { var p = new Petal(); p.x = p.ox = x; p.y = p.oy = y; p.z = p.oz = z; p.size = size; p.turn = random.nextFloat() * 6.28F; p.spin = calm ? 0 : .05F + random.nextFloat() * .09F; p.life = 260 + random.nextInt(80); petals.add(p); return p; }
    static Vec3 foot(int pair, int side) { return new Vec3(floor.getX() + (side < 0 ? -MirrorWorld.SIDE + 1 : MirrorWorld.SIDE), floor.getY() + 1, floor.getZ() + MirrorWorld.foot(pair) + .5); }
    /** Out of the crown that is coming apart. The oldest quiet petals give their place. */
    private static void burst(int pair, int count, int cap, boolean calm) {
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < count; i++) { if (petals.size() >= cap) { var old = petals.stream().filter(q -> !q.burst || q.wet >= 0).findFirst(); if (old.isEmpty()) return; petals.remove(old.get()); }
            var at = foot(pair, side); var p = petal(at.x + random.nextDouble() * 12 - 6 - side * 2, at.y + 7 + random.nextDouble() * 9, at.z + random.nextDouble() * 12 - 6, .2F + random.nextFloat() * .14F, calm); p.burst = true; p.life = 60 + random.nextInt(30); if (!calm) { p.dx = -side * (.05 + random.nextDouble() * .16); p.dy = .1 * random.nextDouble(); p.dz = -.1 + random.nextDouble() * .16; } else p.dy = -.04; }
    }
    /** Whoever looks ahead through their own eyes never sees their feet: for them alone the wave is born where the feet are about to be. */
    private static void wave(LivingEntity body, MirrorSteps.Wave w) {
        double ahead = 0; var mc = Minecraft.getInstance(); if (body == mc.player && mc.options.getCameraType().isFirstPerson()) { var look = Vec3.directionFromRotation(0, body.getYRot()); if (look.x * w.dx() + look.z * w.dz() > .3) ahead = 2.7 * Mth.clamp(1 - body.getXRot() / 45, 0, 1); }
        ring(new Vec3(w.x() + w.dx() * ahead, 0, w.z() + w.dz() * ahead), (float) w.reach(), w.life());
    }
    private static void ring(Vec3 at, float reach, int life) { if (floor == null) return; if (rings.size() >= RINGS) rings.remove(0); var r = new Ring(); r.x = at.x; r.z = at.z; r.reach = reach; r.life = life; rings.add(r); }
    private static void beat(int pair) { for (int side = -1; side <= 1; side += 2) { sound(SoundEvents.CHERRY_LEAVES_BREAK, foot(pair, side), 3, .7F + pair * .03F); sound(SoundEvents.AMETHYST_BLOCK_CHIME, foot(pair, side), 3, .6F + pair * .07F); } }
    private static void sound(SoundEvent what, Vec3 at, float volume, float pitch) { Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, what, SoundSource.AMBIENT, volume, pitch, false); }
}
