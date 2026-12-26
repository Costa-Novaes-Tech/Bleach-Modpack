package com.bleachmod.common.visual;

import com.bleachmod.common.posture.CombatPosture;

/** Pure body-pose rules of the combat posture: what shows, how it blends and the angles (radians). */
public final class PostureStance {
    public static final float BLEND_TICKS = 4;

    public enum Stance { NONE, SWORD, FISTS }

    private PostureStance() { }

    /** Nozarashi keeps its shoulder carry and the Quincy has no body pose. */
    public static Stance stance(CombatPosture posture, boolean shoulderedNozarashi, boolean meditating) {
        if (meditating) return Stance.NONE;
        return switch (posture) {
            case ZANJUTSU -> shoulderedNozarashi ? Stance.NONE : Stance.SWORD;
            case HAKUDA -> Stance.FISTS;
            default -> Stance.NONE;
        };
    }

    /** One per player. Time is in ticks and never runs backwards. */
    public static final class Blend {
        private Stance stance = Stance.NONE;
        private float arms, legs, time = -1;

        public Stance stance() { return stance; }
        public float arms() { return arms; }
        public float legs() { return legs; }
        public float time() { return time; }

        /** cut drops the pose at once (attack, item use, draw...), so nothing is ever delayed. */
        public void advance(float now, Stance wanted, boolean cut, boolean walking) {
            float step = time < 0 ? 0 : Math.max(0, Math.min(1, now - time)) / BLEND_TICKS;
            time = Math.max(time, now);
            if (cut) { arms = legs = 0; return; }
            if (wanted != Stance.NONE && wanted != stance) {
                stance = wanted;
                arms = legs = 0;
            }
            arms = toward(arms, wanted != Stance.NONE, step);
            legs = toward(legs, wanted != Stance.NONE && !walking, step);
        }

        private static float toward(float value, boolean up, float step) {
            return Math.max(0, Math.min(1, value + (up ? step : -step)));
        }
    }

    /** Ease-out with a small overshoot; played backwards it gives a short anticipation. */
    public static float weight(float amount) {
        float t = Math.max(0, Math.min(1, amount)) - 1;
        return 1 + 2.2F * t * t * t + 1.2F * t * t;
    }

    public static boolean isLeg(String part) { return part.equals("rightLeg") || part.equals("leftLeg"); }

    /** Target rotation of an arm or leg, mirrored for left-handers; null when the part is left alone. */
    public static float[] rotation(Stance stance, String part, boolean firstPerson, boolean leftHanded) {
        if (stance == Stance.NONE) return null;
        boolean right = part.startsWith("right");
        if (!right && !part.startsWith("left")) return null;
        boolean main = right != leftHanded;
        float[] value;
        if (part.endsWith("Arm")) {
            if (stance == Stance.SWORD) value = main ? new float[]{-.85F, -.25F, 0} : new float[]{-.95F, .5F, 0};
            // First person sits a bit lower and wider than tested, to keep the crosshair clear.
            else if (firstPerson) value = main ? new float[]{-1.72F, -.02F, 0} : new float[]{-1.86F, .1F, 0};
            else value = main ? new float[]{-1.25F, -.42F, 0} : new float[]{-1.5F, .25F, 0};
        } else if (part.endsWith("Leg")) {
            if (stance == Stance.SWORD) value = main ? new float[]{.3F, .1F, .1F} : new float[]{-.28F, -.1F, -.1F};
            else value = main ? new float[]{.38F, .15F, .12F} : new float[]{-.35F, -.1F, -.1F};
        } else return null;
        if (leftHanded) { value[1] = -value[1]; value[2] = -value[2]; }
        return value;
    }

    /** Elbow bend of the fists; the sword guard keeps straight arms. */
    public static float bend(Stance stance, String part, boolean leftHanded) {
        if (stance != Stance.FISTS || !part.endsWith("Arm")) return 0;
        return part.startsWith("right") != leftHanded ? 1.25F : .95F;
    }

    /** Draw: distance from the hand's rest, 1 at the hip. Short wind-up, snap, settle. */
    public static float drawOffset(float progress) {
        float p = Math.max(0, Math.min(1, progress));
        if (p < .2F) return 1 + .12F * (float) Math.sin(Math.PI * p / .2F);
        if (p < .6F) return 1 - 1.08F * easeOut((p - .2F) / .4F);
        return -.08F * (1 - smooth((p - .6F) / .4F));
    }

    /** Sheathe: reach towards the hip, 0 at both ends. */
    public static float sheatheReach(float progress) {
        float p = Math.max(0, Math.min(1, progress));
        if (p < .2F) return -.15F * (float) Math.sin(Math.PI * p / .2F);
        if (p < .5F) return 1.08F * easeOut((p - .2F) / .3F);
        return 1.08F * (1 - smooth((p - .5F) / .5F));
    }

    private static float easeOut(float t) { return 1 - (1 - t) * (1 - t) * (1 - t); }
    private static float smooth(float t) { return t * t * (3 - 2 * t); }
}
