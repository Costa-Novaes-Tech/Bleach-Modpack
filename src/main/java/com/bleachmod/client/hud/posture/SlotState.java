package com.bleachmod.client.hud.posture;

import com.bleachmod.Reference;
import com.bleachmod.client.cinematic.QuincyVollstandigVisuals;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.evolution.FormNames;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.SlotStatus;
import com.bleachmod.common.quincy.QuincyTechniques;
import com.bleachmod.common.technique.TechniqueDefinitions;
import com.bleachmod.common.technique.TechniqueProgression;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * What one slot shows, read from the client copy of the player.
 * fraction: curtain (cooldown) or how much of the cost is at hand (no energy).
 */
record SlotState(SlotStatus.State state, Theme theme, @Nullable ResourceLocation icon, @Nullable String label,
                 float fraction, @Nullable Component name) {

    enum Theme {
        SEALED(0x5CAAE8, 0x14345C, 0xBEE2FF, "sealed"),
        SHIKAI(0xE83E68, 0x5C102C, 0xFFBED0, "shikai"),
        BANKAI(0xA860FF, 0x341668, 0xE2C8FF, "bankai"),
        HAKUDA(0xF09634, 0x60300C, 0xFFDCA8, "sealed"),
        GREY(0x6E7682, 0x22262E, 0x969CA6, "sealed");

        final int color, dark, light;
        final String medal;

        Theme(int color, int dark, int light, String medal) {
            this.color = color;
            this.dark = dark;
            this.light = light;
            this.medal = medal;
        }
    }

    static boolean quincy(PlayerData data) {
        return "quincy".equals(data.getCharacter().getRace());
    }

    /** Shikai, Bankai or Vollstandig is on, drawn weapon or not. */
    static boolean released(PlayerData data) {
        if (quincy(data)) return data.getQuincy().isVollstandigActive();
        return "shinigami".equals(data.getCharacter().getRace()) && !"sealed".equals(data.getCharacter().getActiveForm());
    }

    static Theme formTheme(PlayerData data) {
        if (quincy(data)) return data.getQuincy().isVollstandigActive() ? Theme.BANKAI : Theme.SEALED;
        return switch (data.getCharacter().getActiveForm()) {
            case "shikai" -> Theme.SHIKAI;
            case "bankai" -> Theme.BANKAI;
            default -> Theme.SEALED;
        };
    }

    static SlotState[] read(PlayerData data, CombatPosture posture, SlotStatus.Cooldown[] cooldowns, double now) {
        SlotState[] slots = new SlotState[4];
        for (int i = 0; i < 4; i++) {
            if (posture == CombatPosture.HAKUDA) slots[i] = empty();
            else if (quincy(data)) slots[i] = quincySlot(data, i + 1, cooldowns[i], now);
            else slots[i] = zanpakutoSlot(data, i + 1, cooldowns[i], now);
        }
        return slots;
    }

    private static SlotState empty() {
        return new SlotState(SlotStatus.State.EMPTY, Theme.GREY, null, null, 0, null);
    }

    private static boolean busy(PlayerData data) {
        var guard = data.getGuard();
        return guard.shownActive() || guard.shownBroken() || data.getStatus().isDodging() || data.getStatus().isActionCharging();
    }

    private static float reiatsu(PlayerData data) {
        return data.getResources().areCostsDisabled() ? Float.MAX_VALUE : data.getResources().getCurrentReiatsu();
    }

    private static ResourceLocation icon(String identity, String id) {
        return Reference.id("textures/gui/technique/" + identity + "/" + id + ".png");
    }

    private static String seconds(int ticks) {
        return ticks > 0 ? Integer.toString((ticks + 19) / 20) : null;
    }

    private static SlotState zanpakutoSlot(PlayerData data, int slot, SlotStatus.Cooldown cooldown, double now) {
        var character = data.getCharacter();
        String identity = character.getZanpakutoIdentity(), form = character.getActiveForm();
        var found = TechniqueDefinitions.find(identity, form, slot);
        if (found.isEmpty() || found.get().id().equals("unavailable")) return empty();
        var definition = found.get();

        boolean inUse = false, continuation = false;
        String label = null, id = definition.id(), nameKey = definition.nameKey();
        boolean bankai = "bankai".equals(form), shikai = "shikai".equals(form);
        if (CharacterData.SENBONZAKURA.equals(identity)) {
            var view = data.getStatus().getSenbonHud();
            TechniqueDefinitions.Continuation next = null;
            if (bankai && slot == 2 && view.getInt("fieldRemaining") > 0) {
                continuation = view.getInt("fieldReady") == 0 && !view.getBoolean("bloom");
                inUse = true;
                label = seconds(view.getInt("fieldRemaining"));
                next = TechniqueDefinitions.FLORAL_BLOOM;
            } else if (bankai && slot == 3 && view.getInt("sceneRemaining") > 0) {
                continuation = view.getInt("sceneReady") == 0;
                inUse = true;
                label = seconds(view.getInt("sceneRemaining"));
                next = TechniqueDefinitions.IKKA;
            } else if (!bankai && (slot == 3 && view.getInt("prison") > 0 || slot == 4 && view.getInt("ward") > 0)) {
                inUse = true;
                label = seconds(view.getInt(slot == 3 ? "prison" : "ward"));
            }
            if (continuation && next != null) {
                id = next.id();
                nameKey = next.nameKey();
            }
        } else if (CharacterData.BENIHIME.equals(identity)) {
            var view = data.getStatus().getBenihimeHud();
            if (shikai && slot == 2 && view.getInt("shield") > 0) {
                inUse = true;
                label = Integer.toString(view.getInt("shield"));
            } else if (shikai && slot == 4 && view.getInt("net") > 0) {
                continuation = true;
                label = seconds(view.getInt("net"));
            } else if (bankai && slot == 3) {
                inUse = view.getInt("path") > 0;
                label = inUse ? seconds(view.getInt("path"))
                        : view.contains("pathCharges") ? Integer.toString(view.getInt("pathCharges")) : null;
            }
        } else if (CharacterData.NOZARASHI.equals(identity)) inUse = data.getStatus().isHudInUse(slot);

        boolean unlocked = TransformationsHelper.isUnlocked(data, "zanpakuto", form);
        float reiatsu = reiatsu(data);
        var state = SlotStatus.of(new SlotStatus.Input(true, TechniqueProgression.available(character, form, slot),
                character.isTechniquePurchased(form, slot), unlocked, (int) Math.ceil(cooldown.remaining(now)),
                reiatsu, definition.cost(), inUse, continuation, busy(data)));
        return new SlotState(state, formTheme(data), icon(identity, id), state == SlotStatus.State.COOLDOWN ? cooldown.label(now) : label,
                fraction(state, cooldown, now, reiatsu, definition.cost()), Component.translatable(nameKey));
    }

    private static SlotState quincySlot(PlayerData data, int slot, SlotStatus.Cooldown cooldown, double now) {
        var quincy = data.getQuincy();
        boolean advanced = quincy.isVollstandigActive();
        var definition = (advanced ? QuincyTechniques.ADVANCED : QuincyTechniques.ALL).get(slot - 1);
        var mc = Minecraft.getInstance();
        boolean inUse = false, continuation = false;
        String label = null;
        if (!advanced && slot == 4 && quincy.isSprengerActive() && mc.level != null) {
            long age = mc.level.getGameTime() - quincy.getSprengerCreationTick();
            continuation = age >= 30;
            inUse = true;
            label = seconds((int) Math.max(0, 120 - age));
        } else if (advanced && slot == 3 && mc.player != null) {
            int steps = QuincyVollstandigVisuals.steps(mc.player.getId());
            if (steps > 0) label = steps + "/3";
        }
        float reiatsu = reiatsu(data);
        var state = SlotStatus.of(new SlotStatus.Input(true, true, true, true, (int) Math.ceil(cooldown.remaining(now)),
                reiatsu, definition.cost(), inUse, continuation, busy(data)));
        return new SlotState(state, formTheme(data), icon("quincy", definition.id()), state == SlotStatus.State.COOLDOWN ? cooldown.label(now) : label,
                fraction(state, cooldown, now, reiatsu, definition.cost()), Component.translatable(definition.nameKey()));
    }

    private static float fraction(SlotStatus.State state, SlotStatus.Cooldown cooldown, double now, float reiatsu, float cost) {
        if (state == SlotStatus.State.COOLDOWN) return cooldown.fraction(now);
        return state == SlotStatus.State.NO_ENERGY && cost > 0 ? Math.max(0, Math.min(1, reiatsu / cost)) : 0;
    }

    /** "Senbonzakura · Bankai", "Quincy"... */
    static Component title(PlayerData data, CombatPosture posture) {
        if (posture == CombatPosture.HAKUDA) return Component.translatable("hud.bleachmod.posture.hakuda");
        if (quincy(data)) return Component.translatable(data.getQuincy().isVollstandigActive()
                ? "hud.bleachmod.quincy.vollstandig" : "hud.bleachmod.quincy.title");
        String identity = data.getCharacter().getZanpakutoIdentity(), form = data.getCharacter().getActiveForm();
        var name = Component.translatable("item.bleachmod." + identity);
        return "sealed".equals(form) ? name : name.append(" · ").append(FormNames.of(identity, form));
    }
}
