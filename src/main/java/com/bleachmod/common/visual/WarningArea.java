package com.bleachmod.common.visual;

/**
 * Ground shape of an attack, shared by the damage test and by the drawing, so the outline can never lie. Offsets are from the center, in blocks,
 * and say where the middle of a player's feet would be hurt: an attack that touches the body, not the center, already has the player's half width in it.
 */
public record WarningArea(int shape, float reach, float width, float yaw, float start, float slope, float low, float high) {
    /**
     * CIRCLE. ARC: {@code width} degrees of a circle ahead. LINE: a strip that starts at the center. CAPSULE: everything closer than half the width to a line on the ground.
     * DASH: a box as wide as {@code width}, square to the world like every hitbox, carried along the line in steps of {@code start} blocks; each step hurts in the whole box that holds both of its ends. BEAM: the same as a capsule, but from {@code start} blocks up and
     * rising {@code slope} per block of its length, so on the ground it is only where it passes at the height of a body.
     * CONE: half of {@code width} at the center and {@code slope} more to each side per block; its danger leaves after the {@code start} part of the time.
     * A LINE whose {@code start} is 1 is aimed: it turns with the look of the attacker until the blow leaves. {@code width} is then the one of the hitbox, which is square to the world, so the strip gets wider away from the four winds.
     */
    public static final int CIRCLE = 0, ARC = 1, LINE = 2, CAPSULE = 3, DASH = 4, BEAM = 5, CONE = 6;
    public static final float MAX_REACH = 64, PLAYER = .6F, BODY = .9F;
    private static final float LOW = -2.3F, HIGH = 3;

    /** Feet from three blocks above to a body's height below the center. */
    public WarningArea(int shape, float reach, float width, float yaw) { this(shape, reach, width, yaw, 0, 0, LOW, HIGH); }
    public static WarningArea circle(double radius) { return new WarningArea(CIRCLE, (float) radius, 0, 0); }
    public static WarningArea arc(double radius, double degrees, float yaw) { return new WarningArea(ARC, (float) radius, (float) degrees, yaw); }
    public static WarningArea half(double radius, float yaw) { return arc(radius, 180, yaw); }
    public static WarningArea line(double length, double width, float yaw) { return new WarningArea(LINE, (float) length, (float) width, yaw); }
    public static WarningArea aim(double length, double width, float yaw) { return new WarningArea(LINE, (float) length, (float) width, yaw, 1, 0, LOW, HIGH); }
    public boolean aimed() { return shape == LINE && start == 1; }
    /** How much wider a box square to the world sweeps when it goes this way. */
    public static double square(double yaw) { double a = Math.toRadians(yaw); return Math.abs(Math.sin(a)) + Math.abs(Math.cos(a)); }
    public static WarningArea capsule(double length, double width, float yaw) { return new WarningArea(CAPSULE, (float) length, (float) width, yaw); }
    public static WarningArea dash(double step, int steps, double width, float yaw) { return new WarningArea(DASH, (float) (step * steps), (float) width, yaw, (float) step, 0, LOW, HIGH); }
    public static WarningArea beam(double length, double width, float yaw, double start, double slope) { return new WarningArea(BEAM, (float) length, (float) width, yaw, (float) start, (float) slope, -8, 8); }
    public static WarningArea cone(double length, double width, double widen, float yaw, double delay) { return new WarningArea(CONE, (float) length, (float) width, yaw, (float) delay, (float) widen, LOW, HIGH); }
    /** Lowest and highest place of the feet that is still hurt. */
    public WarningArea between(double low, double high) { return new WarningArea(shape, reach, width, yaw, start, slope, (float) low, (float) high); }

    public boolean valid() {
        return shape >= CIRCLE && shape <= CONE && finite(reach, width, yaw, start, slope, low, high) && reach > 0 && reach <= MAX_REACH && low <= high && low >= -16 && high <= 16
                && switch (shape) { case CIRCLE -> width == 0; case ARC -> width > 0 && width <= 360; case DASH -> width > 0 && width <= MAX_REACH && start >= .1; case BEAM -> width > 0 && width <= MAX_REACH && Math.abs(start) <= 32 && Math.abs(slope) <= 1; case CONE -> width > 0 && width <= MAX_REACH && start >= 0 && start < 1 && slope >= 0 && slope <= 2; default -> width > 0 && width <= MAX_REACH; };
    }
    private static boolean finite(float... v) { for (float x : v) if (!Float.isFinite(x)) return false; return true; }

    /** 0 at the origin of the blow, 1 on the far edge; above 1 or below 0 is outside. The filling front sits where this equals the elapsed fraction. */
    public double front(double dx, double dz) { return front(dx, 0, dz); }
    public double front(double dx, double dy, double dz) {
        return switch (shape) {
            case LINE -> ahead(dx, dz) / reach;
            case CAPSULE -> clamp(ahead(dx, dz) / reach);
            case DASH -> clamp(touch(dx, dz) / reach);
            case BEAM -> away(dx, dy, dz) / (width / 2);
            case CONE -> start + (1 - start) * ahead(dx, dz) / reach;
            default -> Math.sqrt(dx * dx + dz * dz) / reach;
        };
    }
    public boolean contains(double dx, double dz) { return contains(dx, 0, dz); }
    /** {@code dy}: height of the ground there. */
    public boolean contains(double dx, double dy, double dz) {
        if (dy < low || dy > high) return false; double ahead = ahead(dx, dz), side = Math.abs(side(dx, dz));
        return switch (shape) {
            case ARC -> dx * dx + dz * dz <= reach * reach && (width >= 360 || Math.toDegrees(Math.atan2(side, ahead)) <= width / 2 + 1e-6);
            case LINE -> ahead >= 0 && ahead <= reach && side <= width / 2 * (aimed() ? square(yaw) : 1);
            case CAPSULE -> { double rest = ahead - Math.max(0, Math.min(reach, ahead)); yield rest * rest + side * side <= width * width / 4; }
            case DASH -> touch(dx, dz) < reach;
            case BEAM -> away(dx, dy, dz) <= width / 2;
            case CONE -> ahead >= 0 && ahead <= reach && side <= width / 2 + ahead * slope;
            default -> dx * dx + dz * dz <= reach * reach;
        };
    }
    /** Inside, but closer than this to the outside. */
    public boolean rim(double dx, double dy, double dz, double thick) { return !(contains(dx + thick, dy, dz) && contains(dx - thick, dy, dz) && contains(dx, dy, dz + thick) && contains(dx, dy, dz - thick)); }
    /** How far the box had gone when the step that first covers this place began; infinite when none does. */
    private double touch(double dx, double dz) {
        double a = Math.toRadians(yaw), ux = -Math.sin(a) * start, uz = Math.cos(a) * start, h = width / 2;
        for (int i = 0, n = Math.round(reach / start); i < n; i++) if (dx >= Math.min(ux * i, ux * (i + 1)) - h && dx <= Math.max(ux * i, ux * (i + 1)) + h && dz >= Math.min(uz * i, uz * (i + 1)) - h && dz <= Math.max(uz * i, uz * (i + 1)) + h) return i * start;
        return Double.POSITIVE_INFINITY;
    }
    /** A place on the line of a BEAM, so many blocks from its mouth, as an offset from the center. */
    public double[] axis(double along) { double a = Math.toRadians(yaw), flat = Math.sqrt(1 - slope * slope) * along; return new double[]{-Math.sin(a) * flat, start + slope * along, Math.cos(a) * flat}; }
    /** Width of the beam itself, without the body it may touch. */
    public double beam() { return Math.max(.1, width - PLAYER); }
    /** From the middle of a body that stands there to the beam. */
    private double away(double dx, double dy, double dz) {
        double flat = Math.sqrt(1 - slope * slope), x = ahead(dx, dz), y = dy + BODY - start, z = side(dx, dz), t = Math.max(0, Math.min(reach, x * flat + y * slope)); x -= t * flat; y -= t * slope; return Math.sqrt(x * x + y * y + z * z);
    }
    /** Corners of a box, along the world, that holds the whole area: x0 z0 x1 z1. */
    public double[] bounds() {
        if (shape == CIRCLE || shape == ARC) return new double[]{-reach, -reach, reach, reach};
        double a = Math.toRadians(yaw), ex = -Math.sin(a) * reach, ez = Math.cos(a) * reach, w = width / 2 * (aimed() ? square(yaw) : 1) + (shape == CONE ? reach * slope : 0); return new double[]{Math.min(0, ex) - w, Math.min(0, ez) - w, Math.max(0, ex) + w, Math.max(0, ez) + w};
    }
    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    public double ahead(double dx, double dz) { double a = Math.toRadians(yaw); return -Math.sin(a) * dx + Math.cos(a) * dz; }
    public double side(double dx, double dz) { double a = Math.toRadians(yaw); return Math.cos(a) * dx + Math.sin(a) * dz; }
}
