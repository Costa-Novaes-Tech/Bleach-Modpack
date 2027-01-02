package com.bleachmod.common.evolution;

import com.bleachmod.Reference;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FormDefaults {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Reiatsu per tick while released: 0.8 and 2.0 a second. */
    public static final double SHIKAI_DRAIN = 0.04D, BANKAI_DRAIN = 0.10D;
    private static final double OLD_SHIKAI_DRAIN = 0.08D, OLD_BANKAI_DRAIN = 0.16D;

    private FormDefaults() {
    }

    /**
     * A world keeps its own copy of the forms. A drain still equal to the old shipped one moves to the new one; a value someone chose
     * stays. A file that cannot be read is left as it is, for the loader to report.
     */
    public static void migrateDrains(Path folder) throws IOException {
        java.util.List<Path> files;
        try (var paths = Files.list(folder)) {
            files = paths.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".json")).toList();
        }
        for (Path file : files) {
            if (Files.size(file) > 262144) continue;
            JsonObject root;
            boolean changed;
            try {
                root = com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (!Reference.RACE_SHINIGAMI.equals(root.get("race").getAsString())) continue;
                JsonObject forms = root.getAsJsonObject("groups").getAsJsonObject(Reference.GROUP_ZANPAKUTO).getAsJsonObject("forms");
                changed = move(forms, Reference.FORM_SHIKAI, OLD_SHIKAI_DRAIN, SHIKAI_DRAIN);
                changed |= move(forms, Reference.FORM_BANKAI, OLD_BANKAI_DRAIN, BANKAI_DRAIN);
            } catch (RuntimeException unreadable) {
                continue;
            }
            if (changed) Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
        }
    }

    private static boolean move(JsonObject forms, String form, double old, double value) {
        JsonObject json = forms.getAsJsonObject(form);
        if (json == null || !json.has("energyDrain") || json.get("energyDrain").getAsDouble() != old) return false;
        json.addProperty("energyDrain", value);
        return true;
    }

    public static void writeIfMissing(Path folder) throws IOException {
        Path file = folder.resolve("shinigami.json");
        if (!Files.exists(file)) {
            Files.writeString(file, GSON.toJson(shinigamiJson()), StandardCharsets.UTF_8);
        }
    }

    public static void registerInMemory() {
        FormGroup group = shinigamiGroup();
        FormRegistry.register(Reference.RACE_SHINIGAMI, group);
    }

    public static FormGroup shinigamiGroup() {
        FormGroup group = new FormGroup();
        group.setGroupName(Reference.GROUP_ZANPAKUTO);
        group.setFormType(Reference.SKILL_ZANPAKUTO);

        FormData sealed = new FormData();
        sealed.setName(Reference.FORM_SEALED);
        sealed.setUnlockOnSkillLevel(0);
        sealed.setEnergyDrain(0.0D);
        sealed.setAllowFreeTransformOnMastery(0.0D);
        group.getForms().put(Reference.FORM_SEALED, sealed);

        FormData shikai = new FormData();
        shikai.setName(Reference.FORM_SHIKAI);
        shikai.setUnlockOnSkillLevel(1);
        shikai.setFormRequisite("zanpakuto.sealed");
        shikai.setUnlockOnMastery(0.0D);
        shikai.setEnergyDrain(SHIKAI_DRAIN);
        shikai.setInstantTransformOnMastery(40.0D);
        shikai.setAllowFreeTransformOnMastery(50.0D);
        group.getForms().put(Reference.FORM_SHIKAI, shikai);

        FormData bankai = new FormData();
        bankai.setName(Reference.FORM_BANKAI);
        bankai.setUnlockOnSkillLevel(2);
        bankai.setFormRequisite("zanpakuto.shikai");
        bankai.setUnlockOnMastery(25.0D);
        bankai.setEnergyDrain(BANKAI_DRAIN);
        bankai.setInstantTransformOnMastery(40.0D);
        bankai.setAllowFreeTransformOnMastery(50.0D);
        group.getForms().put(Reference.FORM_BANKAI, bankai);
        return group;
    }

    private static JsonObject shinigamiJson() {
        JsonObject root = new JsonObject();
        root.addProperty("race", Reference.RACE_SHINIGAMI);
        JsonObject groups = new JsonObject();
        groups.add(Reference.GROUP_ZANPAKUTO, shinigamiGroup().toJson());
        root.add("groups", groups);
        return root;
    }
}
