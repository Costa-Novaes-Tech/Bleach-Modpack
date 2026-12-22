package com.bleachmod.client.hud.posture;

import com.bleachmod.common.posture.SlotStatus;

/** The 0.6 s swap between two kits; starts on the first frame that draws the new one. */
final class FormTransition {
    enum Mode { RELEASE, SEAL, DRAINED, FADE }

    record Face(SlotState slot, float width, float alpha, boolean turning) { }

    private final SlotState[] old;
    private final String oldMedal;
    final Mode mode;
    final long start;

    FormTransition(SlotState[] old, String oldMedal, Mode mode, long start) {
        this.old = old;
        this.oldMedal = oldMedal;
        this.mode = mode;
        this.start = start;
    }

    long length() {
        return mode == Mode.FADE ? SlotStatus.FADE_MS : SlotStatus.FLIP_MS;
    }

    boolean done(long now) {
        return now - start >= length();
    }

    Face face(int index, SlotState next, long now) {
        long elapsed = now - start;
        if (mode == Mode.RELEASE || mode == Mode.SEAL) {
            var flip = SlotStatus.flip(elapsed, index, mode == Mode.SEAL);
            return new Face(flip.showNew() ? next : old[index], flip.width(), 1, flip.turning());
        }
        // All four go out together, then the new kit comes in.
        float p = Math.min(1, elapsed / (float) length());
        return new Face(p < .5F ? old[index] : next, 1, Math.max(.05F, Math.abs(1 - 2 * p)), false);
    }

    String medal(String next, long now) {
        long swap = mode == Mode.RELEASE || mode == Mode.SEAL ? SlotStatus.MEDAL_MS : length() / 2;
        return now - start < swap ? oldMedal : next;
    }
}
