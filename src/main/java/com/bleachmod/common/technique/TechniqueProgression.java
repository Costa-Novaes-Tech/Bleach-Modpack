package com.bleachmod.common.technique;

import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.progression.BankaiEraGate;
import com.bleachmod.common.technique.TechniqueRefusal.Reason;
import com.bleachmod.common.technique.TechniqueRefusal.Refusal;
import com.bleachmod.init.ModItems;
import net.minecraft.server.level.ServerPlayer;
import java.util.Optional;

/** Shared access rules; existing kits retain their own executors and costs. */
public final class TechniqueProgression {
    public static final int SHIKAI_MASTERY = 20, BANKAI_MASTERY = 25;
    private TechniqueProgression() { }
    public static int requirement(int slot) { return TechniqueDefinitions.slotRequirement(slot); }
    /**
     * A Bankai slot whose era has not arrived. Never true for a slot already discovered or bought. Nothing is stored:
     * a slot whose Mastery was already reached opens by itself when the personal era rises.
     */
    public static boolean closedByEra(CharacterData character, String form, int slot) {
        return "bankai".equals(form) && !character.isTechniqueDiscovered(form, slot) && !character.isTechniquePurchased(form, slot)
                && !BankaiEraGate.allowsSlot(character, character.getZanpakutoIdentity(), slot);
    }
    /** Eligible to buy: mastery (or an earlier discovery) has opened the slot; Bankai slots also wait for their era. */
    public static boolean available(CharacterData character, String form, int slot) {
        var definition = TechniqueDefinitions.find(character.getZanpakutoIdentity(), form, slot);
        return definition.isPresent() && !definition.get().id().equals("unavailable") && character.supportsForm(form) && (character.isTechniqueDiscovered(form, slot)
                || character.getMastery("zanpakuto", form) >= definition.get().mastery() && !closedByEra(character, form, slot));
    }
    /** Usable in combat: available and bought with SP (D3). */
    public static boolean usable(CharacterData character, String form, int slot) {
        return available(character, form, slot) && character.isTechniquePurchased(form, slot);
    }
    public static boolean equipped(ServerPlayer player, PlayerData data) {
        if (SheathedWeapon.is(player.getMainHandItem())) return false;
        return switch (data.getCharacter().getZanpakutoIdentity()) {
            case CharacterData.ASAUCHI -> player.getMainHandItem().is(ModItems.ASAUCHI.get());
            case CharacterData.RYUJIN -> player.getMainHandItem().is(ModItems.RYUJIN_JAKKA.get());
            case CharacterData.HYORINMARU -> player.getMainHandItem().is(ModItems.HYORINMARU.get());
            case CharacterData.SENBONZAKURA -> player.getMainHandItem().is(ModItems.SENBONZAKURA.get());
            case CharacterData.BENIHIME -> player.getMainHandItem().is(ModItems.BENIHIME.get());
            case CharacterData.NOZARASHI -> player.getMainHandItem().is(ModItems.NOZARASHI.get());
            default -> false;
        };
    }
    public static boolean authorize(ServerPlayer player, PlayerData data, int slot) {
        if (player == null || data == null) return false;
        var refusal = refusal(player, data, slot);
        if (refusal.isPresent()) {
            if (!silent(player, data, slot))
                TechniqueRefusal.send(player, slot, refusal.get().reason(), refusal.get().value());
            return false;
        }
        MasteryPracticeService.noteIntent(player);
        return true;
    }

    private static boolean silent(ServerPlayer player, PlayerData data, int slot) {
        return !data.getStatus().hasCreatedCharacter() || !player.isAlive() || player.isSpectator() || slot < 1 || slot > 4;
    }

    /** Pure: why authorize would say no. */
    public static Optional<Refusal> refusal(ServerPlayer player, PlayerData data, int slot) {
        if (player == null || data == null || silent(player, data, slot)) return no(Reason.OTHER, 0);
        if (ReleaseAnimationService.busy(player) || ElementalTechniqueService.busy(player) || NozarashiTechniqueService.winding(player)) return no(Reason.BUSY, 0);
        if (data.getStatus().isDodging()) return no(Reason.DODGING, 0);
        if (data.getGuard().broken()) return no(Reason.GUARD_BROKEN, 0);
        if (data.getGuard().active()) return no(Reason.GUARD, 0);
        // B4: no technique is used inside an Inner World (nothing to fight, and some change the terrain).
        if (com.bleachmod.server.world.BleachDimensions.isInnerWorld(player.level().dimension())) return no(Reason.OTHER, 0);
        CharacterData character = data.getCharacter();
        if (!"shinigami".equals(character.getRace())) return no(Reason.OTHER, 0);
        String identity = character.getZanpakutoIdentity();
        if (CharacterData.ASAUCHI.equals(identity)) return no(Reason.ASAUCHI, 0);
        if (!equipped(player, data)) return no(Reason.NOT_DRAWN, 0);
        String form = character.getActiveForm();
        if (!"zanpakuto".equals(character.getActiveFormGroup()) || !TransformationsHelper.isUnlocked(data, "zanpakuto", form))
            return no(Reason.FORM_LOCKED, 0);
        var definition = TechniqueDefinitions.find(identity, form, slot);
        if (definition.isEmpty() || definition.get().id().equals("unavailable")) return no(Reason.NO_TECHNIQUE, slot);
        if (!character.supportsForm(form)) return no(Reason.FORM_LOCKED, 0);
        if (closedByEra(character, form, slot)) return no(Reason.ERA, BankaiEraGate.slotEra(identity, slot));
        if (!available(character, form, slot)) return no(Reason.MASTERY, definition.get().mastery());
        if (!character.isTechniquePurchased(form, slot))
            return no(Reason.PURCHASE, com.bleachmod.common.progression.PriceTable.slot(identity, form, slot));
        return Optional.empty();
    }

    private static Optional<Refusal> no(Reason reason, float value) {
        return Optional.of(new Refusal(reason, value));
    }
    public static void unlockEligible(CharacterData character) {
        String form = character.getActiveForm();
        for (int slot = 1; slot <= 4; slot++) if (available(character, form, slot)) character.unlockTechnique(form, slot);
        // Practical milestones only make things available (D5): the SP purchase in ProgressionService still applies.
        // B4: a sword with a ready questline gets its Shikai from the trial instead (ShikaiTrial).
        if (!ShikaiTrial.required(character.getZanpakutoIdentity())
                && character.getMastery("zanpakuto", "sealed") >= SHIKAI_MASTERY) character.unlockForm("shikai");
        if (character.isFormDiscovered("shikai") && character.getMastery("zanpakuto", "shikai") >= BANKAI_MASTERY
                && BankaiEraGate.allows(character, character.getZanpakutoIdentity())) character.unlockForm("bankai");
        // Before the era the discovery simply waits: CharacterData re-checks Mastery when the personal era rises.
    }
}
