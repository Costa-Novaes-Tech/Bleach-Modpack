package com.bleachmod.common.visual;

/** Ground shape of an attack, shared by the damage test and by the drawing, so the outline can never lie. Offsets are from the center, in blocks. */
public record WarningArea(int shape, float reach, float width, float yaw) {
    /** Full circle; the half of it ahead of the yaw; a strip {@code reach} long and {@code width} wide that starts at the center. */
    public static final int CIRCLE = 0, HALF = 1, LINE = 2;
    public static final float MAX_REACH = 64;

    public static WarningArea circle(double radius) { return new WarningArea(CIRCLE, (float) radius, 0, 0); }
    public static WarningArea half(double radius, float yaw) { return new WarningArea(HALF, (float) radius, 0, yaw); }
    public static WarningArea line(double length, double width, float yaw) { return new WarningArea(LINE, (float) length, (float) width, yaw); }

    public boolean valid() {
        return shape >= CIRCLE && shape <= LINE && Float.isFinite(reach) && reach > 0 && reach <= MAX_REACH && Float.isFinite(yaw)
                && Float.isFinite(width) && (shape == LINE ? width > 0 && width <= MAX_REACH : width == 0);
    }
    /** 0 at the origin of the blow, 1 on the far edge; above 1 or below 0 is outside. The filling front sits where this equals the elapsed fraction. */
    public double front(double dx, double dz) { return shape == LINE ? ahead(dx, dz) / reach : Math.sqrt(dx * dx + dz * dz) / reach; }
    public boolean contains(double dx, double dz) {
        double front = front(dx, dz);
        if (front < 0 || front > 1) return false;
        return shape == CIRCLE || (shape == HALF ? ahead(dx, dz) >= 0 : Math.abs(side(dx, dz)) <= width / 2);
    }
    /** Blocks from a point inside to the nearest edge. */
    public double inset(double dx, double dz) {
        double far = (1 - front(dx, dz)) * reach;
        return switch (shape) { case HALF -> Math.min(far, ahead(dx, dz)); case LINE -> Math.min(Math.min(far, ahead(dx, dz)), width / 2 - Math.abs(side(dx, dz))); default -> far; };
    }
    public double ahead(double dx, double dz) { double a = Math.toRadians(yaw); return -Math.sin(a) * dx + Math.cos(a) * dz; }
    public double side(double dx, double dz) { double a = Math.toRadians(yaw); return Math.cos(a) * dx + Math.sin(a) * dz; }
}
