package com.bleachmod.client.hud.enemy;

/** Times in milliseconds, positions in GUI points. */
public record EnemyHealthRules(boolean boss) {
    public boolean visible(boolean hostile, boolean aimed, long sinceHit) {
        return hostile && aimed || sinceHit >= 0 && sinceHit < (boss ? 6000 : 4000);
    }

    public float scale(double distance) {
        if (distance > (boss ? 48 : 32)) return 0;
        return (float)Math.max(.6, Math.min(1, 1 - (distance - 8) / 40));
    }

    public float trail(float health, float before, long sinceHit, boolean reduced) {
        if (reduced || sinceHit < 0 || sinceHit >= 750 || before <= health) return health;
        return health + (before - health) * Math.min(400, 750 - sinceHit) / 400F;
    }

    public record Placement(float x, float y, boolean stuck) {}

    public Placement place(float x, float y, float halfWidth, float above, int width, int right, int bottom) {
        boolean stuck = y < above;
        if (stuck) {
            y = Math.max(12, above);
            x = Math.max(halfWidth, Math.min(width - halfWidth, x));
        }
        if (right > 0 && y - above < bottom && x - halfWidth < right + 4) {
            // The shorter way out: a long push sideways would leave the bar over somebody else.
            float side = right + 4 + halfWidth, below = bottom + 4 + above;
            if (side + halfWidth <= width && side - x < below - y) x = side;
            else y = below;
        }
        return new Placement(x, y, stuck);
    }
}
