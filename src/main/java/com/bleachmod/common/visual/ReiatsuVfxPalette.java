package com.bleachmod.common.visual;

/**
 * Canonical shader-calibrated Bleach Reiatsu/Reishi color palettes and explosion archetypes.
 * Tuned for BleachPrototype-G2.5's white-preserving tone-mapper and colortex1 selective bloom:
 * bright saturated cores paired with high-contrast outer rings and dark framing smoke so impacts
 * read dramatically in bright daylight and glow cinematically at night without blowing out white.
 */
public final class ReiatsuVfxPalette {
    private ReiatsuVfxPalette() { }

    public enum Palette {
        RYUJIN_SOLAR(0xFFF4B8, 0xFF7B1C, 0xA82408, 0x2B140C),
        HYORINMARU_FROST(0xECFBFF, 0x62D4FF, 0x1A5CA8, 0x102338),
        SENBONZAKURA_PETAL(0xFFF0F7, 0xFF7CB8, 0xA82068, 0x2A1022),
        BENIHIME_CRIMSON(0xFFE6EC, 0xE62244, 0x7A091F, 0x1F0910),
        QUINCY_REISHI(0xE8FAFF, 0x3CC8FF, 0x1854D6, 0x0C1A36),
        QUINCY_GOLD(0xFFFBE0, 0xF5BE38, 0xA86E10, 0x2B200A),
        HOLLOW_CERO(0xFFE0EC, 0xD81B4C, 0x4E061E, 0x16050C),
        PARRY_CLASH(0xFFFFFF, 0xFFE382, 0x56D8FF, 0x1A2430),
        SHUNSUI_SHADOW(0xFFF2B8, 0xC9982A, 0x22162A, 0x09070E);

        public final int coreRgb;
        public final int midRgb;
        public final int outerRgb;
        public final int smokeRgb;

        Palette(int coreRgb, int midRgb, int outerRgb, int smokeRgb) {
            this.coreRgb = coreRgb;
            this.midRgb = midRgb;
            this.outerRgb = outerRgb;
            this.smokeRgb = smokeRgb;
        }

        public static Palette byOrdinal(int ord) {
            Palette[] vals = values();
            return (ord >= 0 && ord < vals.length) ? vals[ord] : QUINCY_REISHI;
        }
    }

    public enum Style {
        SHOCKWAVE_BLAST,
        REISHI_PILLAR,
        CRIMSON_BURST,
        PARRY_SPARK,
        MELEE_IMPACT;

        public static Style byOrdinal(int ord) {
            Style[] vals = values();
            return (ord >= 0 && ord < vals.length) ? vals[ord] : SHOCKWAVE_BLAST;
        }
    }
}
