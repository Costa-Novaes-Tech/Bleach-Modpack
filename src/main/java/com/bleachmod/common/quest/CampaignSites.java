package com.bleachmod.common.quest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Map-authored coordinates and open balance parameters, kept outside player saves and the quest catalog. */
public final class CampaignSites {
    public sealed interface Site permits Training, Passage, DangaiPassage, Cannon, Trail {}
    /** Actor damage: a percentage of the stage's reference max Health, or (legacy) a fixed amount of HP. */
    public record Damage(boolean percent, double value) {
        public static Damage percent(double value) { return new Damage(true, value); }
        public static Damage hp(double value) { return new Damage(false, value); }
        public double resolve(double referenceMaxHealth) { return percent ? referenceMaxHealth * value / 100.0 : value; }
    }
    public record Training(int arenaRadius, Damage ururu, Damage urahara) implements Site {
        /** Damage the actor of a stage (0 = Ururu, 1 = Urahara) deals, for the given reference max Health. */
        public double actorDamage(int stage, double referenceMaxHealth) {
            return (stage == 0 ? ururu : urahara).resolve(referenceMaxHealth);
        }
    }
    public record Passage(List<Point> points, BlockPos arrival, BlockPos returnGate, BlockPos returnArrival) implements Site {}
    /**
     * The generated Dangai corridor ({@code "mode":"dangai"}): coordinates come from the placed story sites
     * ({@link com.bleachmod.common.world.KarakuraSites}), not from this file, so the record carries none.
     */
    public record DangaiPassage() implements Site {
        public static final String MODE = "dangai";
    }
    public record Cannon(int arenaRadius, BlockPos arrival, int low, int high, int step, int holdTicks, int driftTicks) implements Site {}
    public record Trail(List<Point> points, BlockPos finishBlock, int timeTicks) implements Site {}
    public record Point(BlockPos pos, int radius) {}

    private CampaignSites() {}

    static Map<String, Site> read(Path root) throws IOException {
        Path file = root.resolve("campaign_sites.json");
        if (!Files.exists(file)) return Map.of();
        if (Files.size(file) > 262144) throw new IOException("campaign_sites.json exceeds 256 KiB");
        Map<String, Site> result = new HashMap<>();
        try (var reader = Files.newBufferedReader(file)) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                var activity = Arrays.stream(CampaignMission.Activity.values()).filter(a -> a.key().equals(entry.getKey()))
                        .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown campaign activity " + entry.getKey()));
                try {
                    result.put(activity.key(), parse(activity, entry.getValue().getAsJsonObject()));
                } catch (RuntimeException invalid) {
                    throw new IllegalArgumentException(activity.key() + " " + invalid.getMessage(), invalid);
                }
            }
        } catch (RuntimeException invalid) {
            throw new IOException("campaign_sites.json: " + invalid.getMessage(), invalid);
        }
        return Map.copyOf(result);
    }

    private static Site parse(CampaignMission.Activity activity, JsonObject value) {
        return switch (activity) {
            case PREPARATION -> new Training(integer(value.get("arena_radius"), "arena_radius", 6, 128),
                    damage(value, "ururu_damage_pct", "ururu_damage", PrepTrainingBalance.URURU_DAMAGE_PCT),
                    damage(value, "urahara_damage_pct", "urahara_damage", PrepTrainingBalance.URAHARA_DAMAGE_PCT));
            case EXPEDITION -> value.has("mode") ? dangai(value) : new Passage(points(value), block(value.getAsJsonArray("arrival"), "arrival"),
                    block(value.getAsJsonArray("return_gate"), "return_gate"), block(value.getAsJsonArray("return_arrival"), "return_arrival"));
            case CANNON -> cannon(value);
            case GALLERIES -> new Trail(points(value), null, 0);
            case RESCUE_DRILL -> new Trail(points(value), block(value.getAsJsonArray("finish_block"), "finish_block"),
                    integer(value.get("time_ticks"), "time_ticks", 1, 12000));
        };
    }

    private static Site dangai(JsonObject value) {
        var mode = value.get("mode");
        if (mode == null || !mode.isJsonPrimitive() || !DangaiPassage.MODE.equals(mode.getAsString()))
            throw new IllegalArgumentException("mode must be \"" + DangaiPassage.MODE + "\"");
        return new DangaiPassage();
    }

    private static Cannon cannon(JsonObject value) {
        var gauge = value.getAsJsonObject("sphere");
        if (gauge == null) throw new IllegalArgumentException("Missing sphere");
        int low = integer(gauge.get("low"), "sphere.low", 1, 99);
        int high = integer(gauge.get("high"), "sphere.high", low, 99);
        return new Cannon(integer(value.get("arena_radius"), "arena_radius", 3, 6), block(value.getAsJsonArray("arrival"), "arrival"),
                low, high, integer(gauge.get("step"), "sphere.step", 1, Math.max(1, high - low + 1)),
                integer(gauge.get("hold_ticks"), "sphere.hold_ticks", 1, 1200),
                integer(gauge.get("drift_ticks"), "sphere.drift_ticks", 2, 200));
    }

    private static List<Point> points(JsonObject value) {
        var array = value.getAsJsonArray("points");
        if (array == null || array.size() < 2 || array.size() > 32) throw new IllegalArgumentException("points must have 2–32 entries");
        List<Point> result = new ArrayList<>();
        for (var entry : array) {
            var coordinates = entry.getAsJsonArray();
            if (coordinates.size() != 4) throw new IllegalArgumentException("Each point is [x,y,z,radius]");
            var point = new Point(position(coordinates), integer(coordinates.get(3), "point radius", 1, 16));
            for (var previous : result) {
                int separation = previous.radius() + point.radius();
                if (previous.pos().distSqr(point.pos()) <= separation * separation) throw new IllegalArgumentException("Point volumes overlap");
            }
            result.add(point);
        }
        return List.copyOf(result);
    }

    private static BlockPos block(JsonArray value, String field) {
        if (value == null || value.size() != 3) throw new IllegalArgumentException(field + " must be [x,y,z]");
        return position(value);
    }

    private static BlockPos position(JsonArray value) {
        return new BlockPos(integer(value.get(0), "x", -29999984, 29999984), integer(value.get(1), "y", -2048, 2047),
                integer(value.get(2), "z", -29999984, 29999984));
    }

    private static int integer(JsonElement value, String field, int low, int high) {
        double number = number(value, field);
        if (number != Math.rint(number) || number < low || number > high)
            throw new IllegalArgumentException(field + " must be an integer in [" + low + "," + high + "]");
        return (int) number;
    }

    /** Precedence: the percent field, else the legacy fixed-HP field, else the default percent. */
    private static Damage damage(JsonObject object, String percentField, String hpField, int defaultPercent) {
        if (object.has(percentField)) {
            double value = number(object.get(percentField), percentField);
            if (value <= 0 || value > 100) throw new IllegalArgumentException(percentField + " must be a percent above 0 and at most 100");
            return Damage.percent(value);
        }
        if (object.has(hpField)) {
            double value = number(object.get(hpField), hpField);
            if (value <= 0 || value > 40) throw new IllegalArgumentException(hpField + " must be positive and at most 40 HP");
            return Damage.hp(value);
        }
        return Damage.percent(defaultPercent);
    }

    private static double number(JsonElement value, String field) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException(field + " must be numeric");
        double number = value.getAsDouble();
        if (!Double.isFinite(number)) throw new IllegalArgumentException(field + " must be finite");
        return number;
    }
}
