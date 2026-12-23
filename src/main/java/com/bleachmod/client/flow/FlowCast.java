package com.bleachmod.client.flow;

import com.bleachmod.common.network.s2c.FlowCastS2C;
import com.bleachmod.common.visual.*;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import java.util.*;

/** One use of a technique as this client sees it: the bodies, the loose pieces, and the anchors that follow the live entities. */
final class FlowCast {
    static final int STRAYS = 256;
    final FlowCastS2C message; final FlowTimeline timeline; final FlowStyle style; final Random random;
    final long start; final boolean viewerFights, warmUp; final List<FlowBody> bodies = new ArrayList<>(3);
    int hits; double end; double far; int lod;
    final FlowStage stage; final double[] anchor; float half = .7F;
    // loose pieces: ring buffer
    final double[] sx = new double[STRAYS], sy = new double[STRAYS], sz = new double[STRAYS], born = new double[STRAYS];
    final float[] vx = new float[STRAYS], vy = new float[STRAYS], vz = new float[STRAYS], life = new float[STRAYS], ph = new float[STRAYS], spin = new float[STRAYS], size = new float[STRAYS], tone = new float[STRAYS]; private int next;

    FlowCast(FlowCastS2C m, FlowStyle style, long now, boolean warmUp) {
        message = m; this.style = style; timeline = m.timeline(); start = now - m.age(); random = new Random(m.seed()); this.warmUp = warmUp; end = timeline.end; Arrays.fill(born, -1e9);
        var mc = Minecraft.getInstance(); int self = mc.player == null ? -1 : mc.player.getId(); viewerFights = self == m.owner() || self == m.target();
        Entity owner = warmUp ? null : mc.level.getEntity(m.owner()); double ox = owner == null ? 0 : owner.getX(), oy = owner == null ? 0 : owner.getY(), oz = owner == null ? 0 : owner.getZ();
        stage = new FlowStage(ox, oy, oz, m.aim().x, m.aim().y, m.aim().z, !warmUp && self == m.owner() && mc.options.getCameraType().isFirstPerson()); anchor = stage.anchor;
        style.plan(timeline, stage); for (var plan : stage.bodies) { var b = new FlowBody(plan, random); b.lastShed = Math.max(b.born, m.age()); bodies.add(b); }
        while (hits < timeline.hits() && timeline.hit(hits) < m.age()) hits++; // a late viewer does not see old blows again
    }

    /** Where both ends are now. An entity that left keeps its last place, so the flow still finishes. */
    void follow(float partial) {
        var level = Minecraft.getInstance().level; Entity o = level.getEntity(message.owner()), t = message.target() < 0 ? null : level.getEntity(message.target());
        if (o != null) { anchor[0] = Mth.lerp(partial, o.xo, o.getX()); anchor[1] = Mth.lerp(partial, o.yo, o.getY()); anchor[2] = Mth.lerp(partial, o.zo, o.getZ()); }
        if (t != null) { anchor[3] = Mth.lerp(partial, t.xo, t.getX()); anchor[4] = Mth.lerp(partial, t.yo, t.getY()) + t.getBbHeight() * .58; anchor[5] = Mth.lerp(partial, t.zo, t.getZ()); half = t.getBbHeight() * .42F; }
        stage.hilt();
    }

    void stray(double x, double y, double z, double vx, double vy, double vz, double born, float life, float tone) {
        int i = next; next = (i + 1) & (STRAYS - 1); sx[i] = x; sy[i] = y; sz[i] = z; this.vx[i] = (float) vx; this.vy[i] = (float) vy; this.vz[i] = (float) vz; this.born[i] = born; this.life[i] = life;
        ph[i] = random.nextFloat() * 6.28F; spin[i] = (random.nextFloat() - .5F) * .9F; size[i] = .7F + random.nextFloat() * .5F; this.tone[i] = tone;
    }
    double spread(double s) { return random.nextGaussian() * s * .6; }
    void cancel(double now) { for (var b : bodies) b.path.stop(now); end = Math.min(end, now + 24); hits = timeline.hits(); }
}
