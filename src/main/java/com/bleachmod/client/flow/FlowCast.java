package com.bleachmod.client.flow;

import com.bleachmod.common.network.s2c.FlowCastS2C;
import com.bleachmod.common.visual.*;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** One use of a technique as this client sees it: the bodies, the loose pieces, and the anchors that follow the live entities. */
final class FlowCast {
    static final int STRAYS = 256;
    final FlowCastS2C message; final FlowTimeline timeline; final FlowStyle style; final Random random;
    final double start; final boolean viewerFights, warmUp; final List<FlowBody> bodies = new ArrayList<>(3);
    double end; double far; int lod; /** From here on what touches the ground stays on it. */ double rests; double sprung; /** Age on the frame being drawn. */ double now;
    /** Garden: the carpet, who was hurt by the opening, who is held by the bloom, when it began for this client, and when it all goes. */
    GardenRenderer.Carpet carpet; final List<GardenRenderer.Spring> springs = new ArrayList<>(); final List<GardenRenderer.Held> held = new ArrayList<>(); final double begins; double leaves = Double.POSITIVE_INFINITY;
    /** Confirmed blows: when, whom, and where the petals were going. */
    static final int CUES = 8; final double[] cueAt = new double[CUES], cueX = new double[CUES], cueY = new double[CUES], cueZ = new double[CUES]; final int[] cueOn = new int[CUES]; final boolean[] cueDone = new boolean[CUES]; int cues; double struck = -1e9;
    /** Last blow the wall took: when, and where. */
    double blocked = -1e9, blockX, blockY, blockZ; int blockTilt;
    private int target; private final Vec3 aim; private Vec3 place; private double switched = -1e9, hx, hy, hz; private final double reach;
    final FlowStage stage; final double[] anchor; float half = .7F;
    // loose pieces: ring buffer
    final double[] sx = new double[STRAYS], sy = new double[STRAYS], sz = new double[STRAYS], born = new double[STRAYS];
    final float[] vx = new float[STRAYS], vy = new float[STRAYS], vz = new float[STRAYS], life = new float[STRAYS], ph = new float[STRAYS], spin = new float[STRAYS], size = new float[STRAYS], tone = new float[STRAYS]; private int next;

    FlowCast(FlowCastS2C m, FlowStyle style, double now, boolean warmUp) {
        message = m; this.style = style; timeline = m.timeline(); start = now - m.age(); begins = m.age(); random = new Random(m.seed()); this.warmUp = warmUp; end = timeline.end; sprung = m.age(); rests = timeline.settles() ? timeline.lock : Double.POSITIVE_INFINITY; Arrays.fill(born, -1e9); Arrays.fill(cueAt, -1e9); target = m.target(); aim = place = m.aim();
        var mc = Minecraft.getInstance(); int self = mc.player == null ? -1 : mc.player.getId(); viewerFights = self == m.owner() || self == m.target();
        Entity owner = warmUp ? null : mc.level.getEntity(m.owner()); double ox = owner == null ? 0 : owner.getX(), oy = owner == null ? 0 : owner.getY(), oz = owner == null ? 0 : owner.getZ();
        stage = new FlowStage(ox, oy, oz, m.aim().x, m.aim().y, m.aim().z, !warmUp && self == m.owner() && mc.options.getCameraType().isFirstPerson()); anchor = stage.anchor;
        reach = Math.sqrt(Mth.square(aim.x - ox) + Mth.square(aim.y - oy) + Mth.square(aim.z - oz)); if (owner != null && follows(m.age())) look(owner, 1);
        style.plan(timeline, stage); for (var plan : stage.bodies) { if (!warmUp) { if (timeline.area()) plan.path().hug(com.bleachmod.client.particle.SenbonGardenFloor::ground); else plan.path().ground(this::ground); } var b = new FlowBody(plan, random); b.lastShed = Math.max(b.born, m.age()); bodies.add(b); }
    }

    /** The cut follows the look until it starts to sweep, and the wall for as long as it stands. The others go where the target is. */
    private boolean follows(double now) { return timeline == FlowTimeline.PETAL_GUARD || timeline == FlowTimeline.PETAL_CUT && now <= FlowTimeline.CUT_SWEEP || timeline == FlowTimeline.PETAL_FIVE && now <= FlowTimeline.CUT_SWEEP; }
    private void look(Entity o, float partial) { var way = Vec3.directionFromRotation(0, o.getViewYRot(partial)); stage.face(way.x, way.z); }

    /** Where both ends are now. An entity that left keeps its last place, so the flow still finishes. */
    void follow(float partial, double now) {
        if (timeline.area()) { anchor[0] = anchor[3] = aim.x; anchor[1] = anchor[4] = aim.y; anchor[2] = anchor[5] = aim.z; stage.face(0, 1); if (now > timeline.lock) release(now); for (var h : held) h.follow(partial, now); return; } // it belongs to the place where it was opened
        var level = Minecraft.getInstance().level; Entity o = level.getEntity(message.owner()), t = target < 0 ? null : level.getEntity(target);
        double pace = now - followed; followed = now; if (timeline == FlowTimeline.PETAL_FIVE && now > FlowTimeline.CUT_SWEEP) { if (o != null) between(o, partial, now, pace); }
        else if (o != null) { anchor[0] = Mth.lerp(partial, o.xo, o.getX()); anchor[1] = Mth.lerp(partial, o.yo, o.getY()); anchor[2] = Mth.lerp(partial, o.zo, o.getZ()); }
        double x = anchor[3], y = anchor[4], z = anchor[5];
        if (t != null) { x = Mth.lerp(partial, t.xo, t.getX()); y = Mth.lerp(partial, t.yo, t.getY()) + t.getBbHeight() * .58; z = Mth.lerp(partial, t.zo, t.getZ()); half = t.getBbHeight() * .42F; }
        else if (target < 0 && timeline == FlowTimeline.PETAL_STREAM && o != null) { if (now <= timeline.lock) { var way = o.getViewVector(partial); x = anchor[0] + way.x * reach; y = anchor[1] + o.getEyeHeight() - .2 + way.y * reach; z = anchor[2] + way.z * reach; } }
        else if (target < 0 && timeline == FlowTimeline.PETAL_FIVE) { x = anchor[0] + anchor[FlowPath.FACE] * 5; y = anchor[1] + 1.1; z = anchor[2] + anchor[FlowPath.FACE + 1] * 5; }
        else if (target < 0) { x = place.x; y = place.y; z = place.z; }
        double k = FlowStyle.smooth((now - switched) / 5); if (k < 1) { x = hx + (x - hx) * k; y = hy + (y - hy) * k; z = hz + (z - hz) * k; } // a new target is reached in five ticks, not in one frame
        anchor[3] = x; anchor[4] = y; anchor[5] = z; double dx = x - anchor[0], dz = z - anchor[2], flat = Math.sqrt(dx * dx + dz * dz);
        if (o != null && follows(now)) look(o, partial); else if (timeline != FlowTimeline.PETAL_FIVE && timeline != FlowTimeline.PETAL_CUT && timeline != FlowTimeline.PETAL_GUARD && flat > 1) stage.face(dx, dz);
        if (now < timeline.lock) stage.reach(flat); stage.hilt();
    }
    private double followed;
    /** The server reads the place and the look of the caster when each of the five cuts starts and keeps them until it ends. Between two cuts the stage walks to where the caster is, and gets there right on the next one. */
    private void between(Entity o, float partial, double now, double pace) {
        int cut = (int) Math.floor((now - FlowTimeline.CUT_SWEEP) / SenbonGeometry.CUT_SPACING); double into = now - FlowTimeline.CUT_SWEEP - cut * SenbonGeometry.CUT_SPACING; if (now >= rests || cut >= 4 || into < SenbonGeometry.CUT_TICKS - 1 || pace <= 0) return;
        double k = Math.min(1, pace / Math.max(pace, SenbonGeometry.CUT_SPACING - into + pace)); anchor[0] += (Mth.lerp(partial, o.xo, o.getX()) - anchor[0]) * k; anchor[1] += (Mth.lerp(partial, o.yo, o.getY()) - anchor[1]) * k; anchor[2] += (Mth.lerp(partial, o.zo, o.getZ()) - anchor[2]) * k;
        double was = Math.toDegrees(Math.atan2(-anchor[FlowPath.FACE], anchor[FlowPath.FACE + 1])), yaw = Math.toRadians(was + Mth.wrapDegrees(o.getViewYRot(partial) - was) * k); stage.face(-Math.sin(yaw), Math.cos(yaw));
    }
    /** Another target, or a place. */
    void aim(int target, Vec3 place, double now) { this.target = target; this.place = place; switched = now; hx = anchor[3]; hy = anchor[4]; hz = anchor[5]; }
    /** Top of whatever solid block is there, plus room for the body, so the petals climb a slope instead of going through it. */
    private double ground(double x, double y, double z) {
        var level = Minecraft.getInstance().level; double room = .35; var at = new net.minecraft.core.BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y - room), Mth.floor(z)); if (level == null || !level.hasChunkAt(at)) return -1e9; double top = -1e9;
        for (int i = 0; i < 4; i++, at.move(0, 1, 0)) { var state = level.getBlockState(at); if (state.isAir()) break; var shape = state.getCollisionShape(level, at); if (shape.isEmpty()) break; double here = at.getY() + shape.max(net.minecraft.core.Direction.Axis.Y); if (i == 0 && here < y - room) break; top = here + room; }
        return top > y + 3 ? -1e9 : top; // a wall, not a slope
    }

    /** A blow confirmed by the server. The one the table expects is drawn on its own moment, so a packet a little early or late does not show. */
    double hit(int on, Vec3 way, double now) {
        if (timeline.area()) { double at = now; for (int i = 0; i < timeline.hits(); i++) if (Math.abs(timeline.hit(i) - now) < 1.5) at = timeline.hit(i); if (at - struck >= HitPause.MIN_GAP) struck = at; var hurt = Minecraft.getInstance().level.getEntity(on); if (hurt == null) return at;
            if (timeline == FlowTimeline.PETAL_GARDEN && springs.size() < 32) { double floor = com.bleachmod.client.particle.SenbonGardenFloor.ground(hurt.getX(), hurt.getY(), hurt.getZ()); springs.add(new GardenRenderer.Spring(hurt.getX(), Double.isNaN(floor) || hurt.getY() - floor > 1.5 ? hurt.getY() : floor, hurt.getZ(), Mth.clamp(hurt.getBbHeight() / 1.8F, .6F, 2.2F), at)); }
            if (FlowRenderer.QA) com.mojang.logging.LogUtils.getLogger().info("FLUXOAREA {} n={} told={} petals={} difference={}", timeline, on, f(now), f(at), f(at - now)); return at; }
        double at = now; for (int i = 0; i < timeline.hits(); i++) if (on == target && Math.abs(timeline.hit(i) - now) < 1.5) at = timeline.hit(i);
        int i = cues; cues = (cues + 1) % CUES; cueAt[i] = at; cueOn[i] = on; cueX[i] = way.x; cueY[i] = way.y; cueZ[i] = way.z; cueDone[i] = measured[i] = false; told[i] = now; var hurt = Minecraft.getInstance().level.getEntity(on); if (hurt != null) { where[i * 3] = hurt.getX(); where[i * 3 + 2] = hurt.getZ(); } if (at - struck >= com.bleachmod.common.visual.HitPause.MIN_GAP) struck = at;
        if (on == target && timeline.hitAt((int) Math.round(at)) >= 0) { var p = bodies.get(style.striker(timeline, timeline.hitAt((int) Math.round(at)))).path; p.advance(at); if (p.size() > 1 && at > p.t0) { double[] s = new double[6]; p.sample(p.headArc(at), s, 0); cueX[i] = s[3]; cueY[i] = s[4]; cueZ[i] = s[5]; } }
        return at;
    }
    /** For the capture only: when a head really got to the body, against the tick of the damage. */
    private final boolean[] measured = new boolean[CUES]; private final double[] told = new double[CUES], where = new double[CUES * 3];
    void measure(double raw) {
        for (int i = 0; i < CUES; i++) { if (measured[i] || !cueDone[i] || raw < cueAt[i] + 2.2) continue; measured[i] = true; double best = 9, when = 0, enter = 99; double[] s = new double[6]; int who = -1;
            for (int b = 0; b < bodies.size(); b++) for (double t = cueAt[i] - 2; t <= cueAt[i] + 2; t += .05) { var p = bodies.get(b).path; if (t < p.t0 + .3 || p.size() < 3 || t > p.end()) continue; p.sample(p.headArc(t), s, 0); double d = Math.sqrt(Mth.square(s[0] - where[i * 3]) + Mth.square(s[2] - where[i * 3 + 2])); if (d < best) { best = d; when = t; who = b; } if (d < .75) enter = Math.min(enter, t); }
            com.mojang.logging.LogUtils.getLogger().info("FLUXOFLOW {} main={} told={} head={} enters={} nearest={} body={} difference={}", timeline, cueOn[i] == target, f(told[i]), f(when), f(enter), f(best), who, f(when - told[i]));
        }
    }
    private static String f(double v) { return String.format(java.util.Locale.ROOT, "%.2f", v); }
    /** The wall answers where the blow came from: petals fly off that side of the ring. */
    void block(Vec3 from, double now) {
        double x = anchor[0], y = anchor[1] + 1.15, z = anchor[2], wall = stage.firstPerson ? 2.3 : 1.35; var way = new Vec3(from.x - x, 0, from.z - z); if (way.lengthSqr() < 1e-4) return; way = way.normalize(); x += way.x * wall; z += way.z * wall; blocked = now; blockX = x; blockY = y + (stage.firstPerson ? .3 : 0); blockZ = z; blockTilt = random.nextBoolean() ? 1 : -1;
        for (int i = com.bleachmod.client.comfort.VisualComfort.reducedMotion() ? 20 : 0; i < 56; i++) { double a = random.nextDouble() * Math.PI * 2, r = .3 + .5 * random.nextDouble(), side = Math.cos(a) * r, up = Math.sin(a) * r; stray(x - way.z * side, y + up, z + way.x * side, -way.z * side * .75 + way.x * .2, up * .7 + .05, way.x * side * .75 + way.z * .2, now, 9 + random.nextFloat() * 10, .05F + .35F * random.nextFloat()); }
    }
    /** Who is held now. The rank of a captive never changes: a simple sphere does not turn into a full one halfway. */
    void captives(int[] ids, double now) {
        for (var h : held) { boolean stays = false; for (int id : ids) stays |= id == h.id; if (!stays && h.left > now) h.left = now; }
        for (int id : ids) { boolean known = false; for (var h : held) known |= h.id == id && h.left > now; if (!known) { int rank = 0; for (var h : held) if (h.left > now) rank++; held.add(new GardenRenderer.Held(id, rank, Math.min(now, timeline.hit(0) - 3))); } }
        held.removeIf(h -> now - h.left > 40);
    }
    private void release(double now) { for (var h : held) if (h.left > now) h.left = now; }
    private void leave(double now) { leaves = Math.min(leaves, now); release(now); end = Math.min(end, now + 36); }
    void home(double now) { if (timeline.area()) { leave(now); return; } double last = 0; if (timeline.settles()) rests = Math.min(rests, now); for (var b : bodies) { if (timeline.settles()) b.path.fall(Math.max(now, b.born + 1.2), 9); else b.path.home(Math.max(now, b.born + 1.2), 11); last = Math.max(last, b.path.end()); } end = Math.min(end, last + (timeline.settles() ? 45 : 22)); }

    void stray(double x, double y, double z, double vx, double vy, double vz, double born, float life, float tone) {
        int i = next; next = (i + 1) & (STRAYS - 1); sx[i] = x; sy[i] = y; sz[i] = z; this.vx[i] = (float) vx; this.vy[i] = (float) vy; this.vz[i] = (float) vz; this.born[i] = born; this.life[i] = life; flat[i] = false;
        ph[i] = random.nextFloat() * 6.28F; spin[i] = (random.nextFloat() - .5F) * .9F; size[i] = .7F + random.nextFloat() * .5F; this.tone[i] = tone;
    }
    /** A petal that lies on the ground, if there is any under this place. */
    void lay(double x, double y, double z, double vx, double vz, double born) {
        var level = Minecraft.getInstance().level; var at = new net.minecraft.core.BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y + .3), Mth.floor(z));
        for (int i = 0; i < 4; i++, at.move(0, -1, 0)) { var shape = level.getBlockState(at).getCollisionShape(level, at); if (shape.isEmpty()) continue; double top = at.getY() + shape.max(net.minecraft.core.Direction.Axis.Y); if (top > y + .8) return; int mine = next; stray(x, top + .015 + random.nextFloat() * .03, z, vx, 0, vz, born, 26 + random.nextFloat() * 16, .15F + .5F * random.nextFloat()); flat[mine] = true; size[mine] *= 1.25F; return; }
    }
    final boolean[] flat = new boolean[STRAYS];
    double spread(double s) { return random.nextGaussian() * s * .6; }
    void cancel(double now) { if (timeline.area()) leave(now); for (var b : bodies) b.path.stop(now); end = Math.min(end, now + (timeline.area() ? 36 : 24)); }
}
