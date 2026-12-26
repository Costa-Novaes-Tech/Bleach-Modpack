package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * What the orb of the status panel shows in a release: colour of the orb and its flames, emblem, and the second
 * colour of the ring and the extra flames, 0 in Shikai. Sources of each emblem: Docs/planejamento/ajustes-teste/emblemas/ficha.md.
 */
public record ReleaseMark(int color, int second, ResourceLocation emblem) {
    private static final Map<String, ReleaseMark> MARKS = new HashMap<>();
    public static final ReleaseMark VOLLSTANDIG = new ReleaseMark(0x3D5BFF, 0x7FE9FF, emblem("vollstandig"));

    /** A Quincy out of Vollstandig: the cross without the wings. */
    public static final ResourceLocation QUINCY = emblem("quincy");

    static {
        add(CharacterData.SENBONZAKURA, 0xFF6FB0, 0xFFC2E4, 0xC93AA6);
        add(CharacterData.BENIHIME, 0xE0183C, 0xB4124A, 0x6B3FA8);
        add(CharacterData.RYUJIN, 0xFF7A1E, 0xFFE7A8, 0xF2541B);
        add(CharacterData.HYORINMARU, 0x45B4FF, 0xA6F2F0, 0x2C86D8);
        add(CharacterData.NOZARASHI, 0xEFC21A, 0x9A45E6, 0xE0304A);
    }

    private static void add(String zanpakuto, int shikai, int bankai, int bankaiSecond) {
        MARKS.put(zanpakuto + "/shikai", new ReleaseMark(shikai, 0, emblem(zanpakuto + "_shikai")));
        MARKS.put(zanpakuto + "/bankai", new ReleaseMark(bankai, bankaiSecond, emblem(zanpakuto + "_bankai")));
    }

    private static ResourceLocation emblem(String name) {
        return Reference.id("textures/gui/hud/emblem/" + name + ".png");
    }

    /** With the sword sealed: the piece only that sword has, in steel. The Asauchi, a Zanpakuto not chosen yet, shows the Substitute Shinigami badge. */
    public static ResourceLocation sealed(String zanpakuto) {
        return emblem((CharacterData.knownIdentity(zanpakuto) ? zanpakuto : CharacterData.ASAUCHI) + "_sealed");
    }

    /** Null without one: sealed, or an identity that has no release. */
    public static ReleaseMark of(String zanpakuto, String form) {
        return MARKS.get(zanpakuto + "/" + form);
    }
}
