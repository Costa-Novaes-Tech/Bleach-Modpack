package com.bleachmod.client.impact;

import com.bleachmod.common.visual.BossStrike;
import com.bleachmod.entity.StoryBossEntity;
import java.util.*;

/** The attack a story boss is in, on a clock smooth enough to draw a weapon with. Everything comes from what the entity already synchronizes. */
public final class BossClock {
    /** Ticks an interrupted weapon takes to go away. */
    private static final double LEAVE = 4;
    /** {@code tick}: in logical attack ticks. {@code shown}: 1, and down to 0 after the attack ended. {@code step}: how far the clock went since the last frame. */
    public static final class Moment {
        public int attack; public double tick, shown, step; private double last = -1e9, seen, ended; private int synced, current;
    }
    private static final Map<StoryBossEntity, Moment> MOMENTS = new WeakHashMap<>();
    private BossClock() { }

    /** Null when it has not attacked lately. */
    public static Moment of(StoryBossEntity boss, float partial) {
        double now = ImpactClock.now(partial); int id = boss.getAttackId(), tick = boss.getAttackTick(); var m = MOMENTS.get(boss); if (m == null) { if (id == StoryBossEntity.IDLE) return null; MOMENTS.put(boss, m = new Moment()); }
        double dt = now - m.last; if (dt == 0) return m.shown > 0 ? m : null; if (dt < 0 || dt > 10) { m.current = 0; dt = 0; } m.last = now; m.step = 0;
        if (id != StoryBossEntity.IDLE) {
            if (id != m.current || tick < m.synced) { m.attack = id; m.tick = tick; m.synced = tick; m.seen = now; } else { if (tick != m.synced) { m.synced = tick; m.seen = now; } double was = m.tick; m.tick = BossStrike.follow(m.tick, dt, tick, now - m.seen); m.step = m.tick - was; }
            m.shown = 1;
        } else { if (m.current != StoryBossEntity.IDLE) m.ended = now; m.tick += dt; m.step = dt; m.shown = Math.max(0, 1 - (now - m.ended) / LEAVE); }
        m.current = id; return m.shown > 0 ? m : null;
    }
}
