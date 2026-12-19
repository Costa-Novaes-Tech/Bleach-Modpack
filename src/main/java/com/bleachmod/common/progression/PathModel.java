package com.bleachmod.common.progression;

import com.bleachmod.Reference;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.data.StatusData;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.quest.rewards.QuestReward;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.common.technique.TechniqueDefinitions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Read-only view of the character's path (phase 1.4 f): every form, technique slot and Shunpo that exists for the
 * bound Zanpakuto, in buying order, with what is missing for each. No client classes, so GameTests can call it.
 * Purchases still go through {@link ProgressionService}; ids match {@code ProgressionService.Offer#id()}.
 */
public final class PathModel {
    private PathModel() {}

    public enum Section { SEALED, SHIKAI, BANKAI, SHUNPO }

    public enum State { LOCKED, REQUIREMENT, AVAILABLE, ACQUIRED, INCOMPATIBLE }

    /** Why an entry is not buyable (or, for INCOMPATIBLE, why it is idle). */
    public enum Reason { NONE, ERA, NOT_DISCOVERED, BUY_SHIKAI_FIRST, BUY_FORM_FIRST, MASTERY, DODGES, WRONG_FORM }

    /**
     * @param slot     0 for a form (and for Shunpo)
     * @param cost     SP price, -1 when none
     * @param progress mastery (ACQUIRED, MASTERY), dodge count (DODGES)
     * @param required mastery or dodges still needed (MASTERY, DODGES), else 0
     */
    public record PathEntry(String id, Section section, State state, String form, int slot, int cost, boolean affordable,
                            int requiresEra, int progress, int required, Reason reason) {
        public boolean isShunpo() { return section == Section.SHUNPO; }
    }

    public static List<PathEntry> build(PlayerData data) {
        List<PathEntry> entries = new ArrayList<>();
        if (data == null || !data.getStatus().hasCreatedCharacter()
                || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) return entries;
        CharacterData character = data.getCharacter();
        String identity = character.getZanpakutoIdentity();
        int points = (int) data.getResources().getTrainingPoints();
        for (String form : PriceTable.FORMS) {
            Section section = Section.valueOf(form.toUpperCase(java.util.Locale.ROOT));
            if (!"sealed".equals(form)) {
                PathEntry entry = formEntry(data, character, identity, form, section, points);
                // The Asauchi has a prototype release only; its Bankai does not exist (CharacterData keeps it for the first Zanpakuto choice).
                if (entry != null && !(CharacterData.ASAUCHI.equals(identity) && "bankai".equals(form) && entry.state() != State.ACQUIRED))
                    entries.add(entry);
            }
            for (int slot = 1; slot <= 4; slot++) {
                var definition = TechniqueDefinitions.find(identity, form, slot);
                if (definition.isEmpty() || "unavailable".equals(definition.get().id())) continue;
                entries.add(slotEntry(data, character, identity, form, slot, section, definition.get().mastery(), points));
            }
        }
        entries.add(shunpoEntry(data, points));
        return entries;
    }

    private static PathEntry formEntry(PlayerData data, CharacterData character, String identity, String form, Section section, int points) {
        String id = "zanpakuto:" + form;
        int cost = PriceTable.form(identity, form);
        if (character.isFormPurchased(form))
            return new PathEntry(id, section, State.ACQUIRED, form, 0, cost, false, 0, (int) character.getMastery("zanpakuto", form), 0, Reason.NONE);
        int era = ProgressionService.eraRequired(data, form);
        if (era > 0) return new PathEntry(id, section, State.LOCKED, form, 0, cost, false, era, 0, 0, Reason.ERA);
        if (ProgressionService.canPurchaseForm(data, form))
            return new PathEntry(id, section, State.AVAILABLE, form, 0, cost, cost >= 0 && points >= cost, 0, 0, 0, Reason.NONE);
        Reason reason = "bankai".equals(form) && !character.isFormPurchased("shikai") ? Reason.BUY_SHIKAI_FIRST
                : !character.isFormDiscovered(form) ? Reason.NOT_DISCOVERED : Reason.BUY_SHIKAI_FIRST;
        return new PathEntry(id, section, State.REQUIREMENT, form, 0, cost, false, 0, 0, 0, reason);
    }

    private static PathEntry slotEntry(PlayerData data, CharacterData character, String identity, String form, int slot,
                                       Section section, int masteryNeeded, int points) {
        String id = "zanpakuto:" + form + ":" + slot;
        int cost = PriceTable.slot(identity, form, slot);
        if (character.isTechniquePurchased(form, slot)) {
            String active = character.getActiveForm().isEmpty() ? "sealed" : character.getActiveForm();
            boolean compatible = form.equals(active);
            return new PathEntry(id, section, compatible ? State.ACQUIRED : State.INCOMPATIBLE, form, slot, cost, false, 0,
                    (int) character.getTechniqueMastery(form, slot), 0, compatible ? Reason.NONE : Reason.WRONG_FORM);
        }
        if (ProgressionService.canPurchaseTechnique(data, form, slot))
            return new PathEntry(id, section, State.AVAILABLE, form, slot, cost, cost >= 0 && points >= cost, 0, 0, 0, Reason.NONE);
        if (!character.isFormPurchased(form))
            return new PathEntry(id, section, State.REQUIREMENT, form, slot, cost, false, 0, 0, 0, Reason.BUY_FORM_FIRST);
        return new PathEntry(id, section, State.REQUIREMENT, form, slot, cost, false, 0,
                (int) character.getMastery("zanpakuto", form), masteryNeeded, Reason.MASTERY);
    }

    private static PathEntry shunpoEntry(PlayerData data, int points) {
        int cost = ProgressionService.SHUNPO_COST;
        if (data.getSkills().getLevel("shunpo") >= 1)
            return new PathEntry("shunpo", Section.SHUNPO, State.ACQUIRED, "", 0, cost, false, 0,
                    (int) data.getCharacter().getMastery("hoho", "shunpo"), 0, Reason.NONE);
        // Bought from Yoruichi (NPC), so never AVAILABLE on this screen.
        return new PathEntry("shunpo", Section.SHUNPO, State.REQUIREMENT, "", 0, cost, false, 0,
                data.getStatus().getDodgePracticeCount(), StatusData.SHUNPO_REQUIRED_DODGES, Reason.DODGES);
    }

    /** SP waiting in finished quests whose reward was not claimed yet, from the quests known to this side. */
    public static int pendingSp(PlayerData data) {
        return pendingSp(data, QuestRegistry.allQuests());
    }

    public static int pendingSp(PlayerData data, Collection<Quest> quests) {
        if (data == null) return 0;
        float total = 0;
        for (Quest quest : quests) {
            QuestProgress progress = data.getPlayerQuestData().getProgress(quest.getQuestKey());
            if (progress == null || progress.getStatus() != QuestStatus.SUCCESS) continue;
            List<QuestReward> rewards = quest.getRewards();
            for (int i = 0; i < rewards.size(); i++)
                if (rewards.get(i) instanceof TpsReward tps && !progress.isRewardClaimed(i)) total += tps.getAmount();
        }
        return (int) total;
    }

    public static PathEntry find(List<PathEntry> entries, String id) {
        if (id == null) return null;
        for (PathEntry entry : entries) if (entry.id().equals(id)) return entry;
        return null;
    }

    /** Index of the first AVAILABLE entry, else 0. */
    public static int firstAvailable(List<PathEntry> entries) {
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).state() == State.AVAILABLE) return i;
        return 0;
    }
}
