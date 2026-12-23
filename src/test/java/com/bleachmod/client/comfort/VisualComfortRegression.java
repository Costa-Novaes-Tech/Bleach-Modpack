package com.bleachmod.client.comfort;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Visual comfort (RV-6): flash budget, first run import and texts. No Minecraft client involved. */
public final class VisualComfortRegression {
    private VisualComfortRegression() { }

    public static void fourthFlashIsRefused() {
        var budget = new FlashBudget();
        check(budget.admit(0) && budget.admit(300) && budget.admit(600), "three flashes fit in a second");
        check(!budget.admit(900), "the fourth flash is refused");
        check(!budget.admit(999), "still inside the window of the first flash");
        check(budget.admit(1000), "a place frees one second after the first flash");
        check(!budget.admit(1100), "the window is moving, not reset");
        check(budget.admit(1300), "the second place frees in turn");
    }

    public static void episodesAskOnce() {
        var budget = new FlashBudget();
        check(budget.level("a", .04F, 0, 1F) == .04F && budget.tracked() == 0, "below the threshold is no episode");
        for (int frame = 0; frame < 20; frame++)
            check(budget.level("a", .8F, frame * 16L, .4F) == .8F * .4F, "one episode keeps its place");
        budget.level("b", 1F, 400, 1F);
        budget.level("c", 1F, 450, 1F);
        check(budget.level("d", 1F, 500, 1F) == 0F, "the fourth episode is refused");
        for (long now = 600; now <= 1400; now += 200)
            check(budget.level("d", 1F, now, 1F) == 0F, "refused until the episode ends, even with room");
        budget.level("d", 0F, 1500, 1F);
        check(budget.level("d", 1F, 1516, 1F) == 1F, "a new episode asks again");
        budget.level("d", 0F, 1600, 1F);
        check(budget.tracked() == 0, "ended and abandoned episodes are forgotten");
        budget.level("e", 1F, 5000, 1F);
        budget.level("f", 1F, 6000, 1F);
        check(budget.tracked() == 1, "abandoned keys do not pile up");
        budget.clear();
        check(budget.tracked() == 0, "leaving the world forgets everything");
        for (int i = 0; i < 4; i++) check(budget.level("off" + i, 1F, 9000, 0F) == 0F, "flashes off draw nothing");
        check(budget.admit(9000), "flashes off take no place");
    }

    public static void minecraftOptionsConversion() {
        var defaults = new ComfortImport.Choices(VisualComfort.FlashMode.REDUCED, 50, false);
        check(ComfortImport.convert(false, 1, 1, defaults).equals(defaults), "vanilla defaults change nothing");
        var hidden = ComfortImport.convert(true, 0, .3, defaults);
        check(hidden.equals(new ComfortImport.Choices(VisualComfort.FlashMode.OFF, 30, true)), "accessibility choices are copied");
        check(ComfortImport.convert(false, .5, 0, defaults).shake() == 0, "no damage tilt means no shake");
        check(!ComfortImport.convert(false, .5, .5, defaults).reducedMotion(), "only a zero effect scale reduces motion");
        var chosen = new ComfortImport.Choices(VisualComfort.FlashMode.FULL, 50, true);
        check(ComfortImport.convert(false, 1, 1, chosen).equals(chosen), "what Minecraft does not ask is kept");
    }

    public static void languageKeys() {
        String[] keys = {"title", "button", "flashes", "flashes.full", "flashes.reduced", "flashes.off",
                "flashes.tooltip", "shake", "shake.tooltip", "motion", "motion.full", "motion.reduced",
                "motion.tooltip", "hit_pause", "hit_pause.tooltip", "area", "area.normal", "area.high_contrast",
                "area.tooltip", "note.area", "note.flashes"};
        for (String name : new String[]{"pt_br", "en_us"}) {
            try (var stream = VisualComfortRegression.class.getResourceAsStream("/assets/bleachmod/lang/" + name + ".json")) {
                var lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String key : keys) check(lang.has("options.bleachmod.comfort." + key), name + " lacks " + key);
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
