package com.bleachmod.client.impact;

import com.bleachmod.client.ground.GroundGlyph;

/** Six silhouettes, different in black and white too (IF-8). Rows of textures/entity/impact/trail.png, in this order. */
public enum TrailShape {
    /** A bright edge that thins out at both ends. */
    KATANA(.56F, .10F, 0, 5, 0xFFFFFF, 0xB4C2D6, 0x9FC4FF, 0, GroundGlyph.CUT, .7F),
    /** A stream of whole petals. */
    PETAL(.44F, .20F, 0, 7, 0xFFFFFF, 0xF0A6C8, 0xFF8FC0, 7, GroundGlyph.CUT, .8F),
    /** Facets with a toothed edge that shed splinters. */
    ICE(.46F, .30F, 0, 6, 0xFFFFFF, 0x9ED4F5, 0x63C4FF, 9, GroundGlyph.FROST, .9F),
    /** A bright core whose edge breaks into tongues and embers. */
    FIRE(.34F, .40F, .55F, 7, 0xFFFFFF, 0xD0603A, 0xFF7A1E, 12, GroundGlyph.BURN, .9F),
    /** Two threads of one arc. */
    THREAD(.44F, .12F, 0, 6, 0xFFFFFF, 0xC04058, 0xFF2A4E, 4, GroundGlyph.CUT, .8F),
    /** Torn air: heavy streaks with a broken edge, dust and chips. */
    PLATE(.40F, .10F, 0, 6, 0xFFFFFF, 0xA8987C, 0xFFE2B0, 14, GroundGlyph.CRATER, 1.5F);

    /** Where on the blade the trail begins (0 guard, 1 tip), how far it passes the tip, both in blade lengths; blocks it rises; ticks it lasts; tint when new and when old, tint of the light, loose pieces per swing. */
    final float inner, outer, rise; final int life, fresh, old, light, pieces; final int mark; final float markSize;
    TrailShape(float inner, float outer, float rise, int life, int fresh, int old, int light, int pieces, int mark, float markSize) { this.inner = inner; this.outer = outer; this.rise = rise; this.life = life; this.fresh = fresh; this.old = old; this.light = light; this.pieces = pieces; this.mark = mark; this.markSize = markSize; }
}
