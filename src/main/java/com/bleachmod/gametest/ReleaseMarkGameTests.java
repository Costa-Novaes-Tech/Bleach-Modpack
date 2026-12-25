package com.bleachmod.gametest;

import com.bleachmod.client.hud.ReleaseMark;
import com.bleachmod.common.data.CharacterData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;

/** The orb of the status panel: every release has its own colours and an emblem that exists. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class ReleaseMarkGameTests {
    @GameTest(template = "empty")
    public static void everyReleaseHasItsOwnMark(GameTestHelper h) {
        var colors = new HashSet<Integer>();
        for (String id : List.of(CharacterData.SENBONZAKURA, CharacterData.BENIHIME, CharacterData.RYUJIN, CharacterData.HYORINMARU, CharacterData.NOZARASHI)) {
            var shikai = ReleaseMark.of(id, "shikai");
            var bankai = ReleaseMark.of(id, "bankai");
            h.assertTrue(shikai != null && bankai != null, id + " has a release without a mark");
            h.assertTrue(shikai.second() == 0 && bankai.second() != 0, id + ": only the Bankai has a second colour");
            check(h, colors, shikai);
            check(h, colors, bankai);
            h.assertTrue(ReleaseMark.of(id, "sealed") == null, id + " has a mark while sealed");
        }
        check(h, colors, ReleaseMark.VOLLSTANDIG);
        h.assertTrue(ReleaseMark.of(CharacterData.ASAUCHI, "shikai") == null, "The Asauchi has no release");
        h.succeed();
    }

    private static void check(GameTestHelper h, HashSet<Integer> colors, ReleaseMark mark) {
        h.assertTrue(colors.add(mark.color()), "Two releases share the colour of " + mark.emblem());
        h.assertTrue(ReleaseMark.class.getResource("/assets/bleachmod/" + mark.emblem().getPath()) != null, "Missing " + mark.emblem());
    }
}
