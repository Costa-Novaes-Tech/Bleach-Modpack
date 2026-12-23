package com.bleachmod.client.impact;

import com.bleachmod.client.ground.GroundGlyph;

/** Six silhouettes, different in black and white too (IF-8). Rows of textures/entity/impact/trail.png, in this order. */
public enum TrailShape {
    /** A thin thread that tapers. */
    KATANA(.66F, .10F, 0, 5, 0xFFFFFF, 0xA9B6C6, GroundGlyph.CUT, .7F),
    /** A ribbon of petals with gaps. */
    PETAL(.48F, .12F, 0, 5, 0xFFE3EE, 0xD0649B, GroundGlyph.CUT, .8F),
    /** Straight splinters with a toothed edge. */
    ICE(.50F, .34F, 0, 5, 0xF2FDFF, 0x5DB4E6, GroundGlyph.FROST, .9F),
    /** A tongue that keeps rising after the cut. */
    FIRE(.42F, .26F, .45F, 6, 0xFFC247, 0xC22A08, GroundGlyph.BURN, .9F),
    /** Two parallel threads. */
    THREAD(.40F, .08F, 0, 5, 0xFF8A97, 0xB00D2C, GroundGlyph.CUT, .8F),
    /** A wide plate with a broken edge. */
    PLATE(.62F, .04F, 0, 5, 0xFFF3D6, 0x8A7D63, GroundGlyph.CRATER, 1.5F);

    /** Where on the blade the trail begins (0 guard, 1 tip), how far it passes the tip, both in blade lengths; blocks it rises; ticks it lasts; color when new and when old. */
    final float inner, outer, rise; final int life, fresh, old; final int mark; final float markSize;
    TrailShape(float inner, float outer, float rise, int life, int fresh, int old, int mark, float markSize) { this.inner = inner; this.outer = outer; this.rise = rise; this.life = life; this.fresh = fresh; this.old = old; this.mark = mark; this.markSize = markSize; }
}
