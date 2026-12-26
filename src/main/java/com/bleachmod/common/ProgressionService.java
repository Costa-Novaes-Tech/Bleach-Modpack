package com.bleachmod.common;
import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.network.SyncHelper;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class ProgressionService {
    private static final UUID VITALITY_MODIFIER_ID = UUID.fromString("3a62a536-8846-4b19-b3ce-31f76d1ddd18");
    /** SP price of Shunpo, bought from Yoruichi. */
    public static final int SHUNPO_COST = 100;
    private ProgressionService() {}
    public static boolean purchaseSkill(ServerPlayer player, PlayerData data, String id, int mentorEntityId) {
        com.bleachmod.entity.QuestNpcEntity npc = null;
        if (mentorEntityId != -1) {
            net.minecraft.world.entity.Entity entity = player.level().getEntity(mentorEntityId);
            if (!(entity instanceof com.bleachmod.entity.QuestNpcEntity questNpc) || player.distanceToSqr(questNpc) > 36.0D) {
                return false;
            }
            npc = questNpc;
        }
        if ("shunpo".equals(id)) {
            if (npc == null || !"yoruichi".equals(npc.getNpcId())) {
                return false;
            }
            if (data.getStatus().getDodgePracticeCount() < StatusData.SHUNPO_REQUIRED_DODGES) {
                return false;
            }
        }
        return purchaseSkill(data, id);
    }

    public static boolean purchaseSkill(PlayerData data, String id) {
        if (!data.getStatus().hasCreatedCharacter()) return false;
        if ("shunpo".equals(id)) {
            if (!"shinigami".equals(data.getCharacter().getRace())) return false;
            if (data.getSkills().getLevel("shunpo") >= 1) return false;
            if (data.getResources().isStaminaExhausted()) return false;
            if (!data.getResources().consumeTrainingPoints(SHUNPO_COST)) return false;
            data.getSkills().registerOrUpdate("shunpo", 1);
            data.getSkills().setSkillLevel("shunpo", 1);
            data.getCharacter().setMastery("hoho", "shunpo", 0.0D);
            return true;
        }
        if ("zanpakuto".equals(id)) {
            // Legacy id from older clients: buy the next form of the bound Zanpakuto.
            String next = data.getCharacter().isFormPurchased("shikai") ? "bankai" : "shikai";
            return purchaseForm(data, next);
        }
        if (id == null || !id.startsWith("zanpakuto:")) return false;
        String[] parts = id.split(":", -1);
        if (parts.length == 2) return purchaseForm(data, parts[1]);
        if (parts.length == 3 && parts[2].matches("[1-4]")) return purchaseTechnique(data, parts[1], Integer.parseInt(parts[2]));
        return false;
    }

    /** One purchasable step of the bound Zanpakuto kit. {@code slot == 0} means the form itself. */
    public record Offer(String form, int slot, int cost, int requiresEra) {
        public Offer(String form, int slot, int cost) { this(form, slot, cost, 0); }
        public String id() { return slot == 0 ? "zanpakuto:" + form : "zanpakuto:" + form + ":" + slot; }
    }

    private static boolean canBuyKit(PlayerData data) {
        return data.getStatus().hasCreatedCharacter()
                && com.bleachmod.Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace());
    }

    /** Shikai or Bankai of the bound Zanpakuto. Discovery (mastery, quests) only makes it available (D5). */
    public static boolean canPurchaseForm(PlayerData data, String form) {
        return purchasableIgnoringEra(data, form) && eraRequired(data, form) == 0;
    }

    /** Minimum personal era still missing for the bound Zanpakuto's Bankai (phase 1.4 e); 0 when the era is not what blocks it. */
    public static int eraRequired(PlayerData data, String form) {
        CharacterData character = data.getCharacter();
        if (!"bankai".equals(form) || com.bleachmod.common.progression.BankaiEraGate.allows(character, character.getZanpakutoIdentity())) return 0;
        return com.bleachmod.common.progression.BankaiEraGate.minEra(character.getZanpakutoIdentity());
    }

    private static boolean purchasableIgnoringEra(PlayerData data, String form) {
        CharacterData character = data.getCharacter();
        if (!canBuyKit(data) || !("shikai".equals(form) || "bankai".equals(form))) return false;
        // Phase 1.4 g: the Asauchi release is gone for new characters; only saves that already had it can still buy it.
        if (CharacterData.ASAUCHI.equals(character.getZanpakutoIdentity()) && !character.isAsauchiReleaseLegacy()) return false;
        if (character.isFormPurchased(form) || !character.isFormDiscovered(form)) return false;
        return !"bankai".equals(form) || character.isFormPurchased("shikai");
    }

    public static boolean purchaseForm(PlayerData data, String form) {
        if (!canPurchaseForm(data, form)) return false;
        int cost = com.bleachmod.common.progression.PriceTable.form(data.getCharacter().getZanpakutoIdentity(), form);
        if (cost < 0 || !data.getResources().consumeTrainingPoints(cost)) return false;
        data.getCharacter().purchaseForm(form);
        return true;
    }

    /** A technique slot opened by mastery, in a form the character already owns (D3). */
    public static boolean canPurchaseTechnique(PlayerData data, String form, int slot) {
        CharacterData character = data.getCharacter();
        if (!canBuyKit(data) || slot < 1 || slot > 4 || !character.supportsForm(form) || !character.isFormPurchased(form)) return false;
        return !character.isTechniquePurchased(form, slot) && com.bleachmod.common.technique.TechniqueProgression.available(character, form, slot);
    }

    public static boolean purchaseTechnique(PlayerData data, String form, int slot) {
        if (!canPurchaseTechnique(data, form, slot)) return false;
        int cost = com.bleachmod.common.progression.PriceTable.slot(data.getCharacter().getZanpakutoIdentity(), form, slot);
        if (cost < 0 || !data.getResources().consumeTrainingPoints(cost)) return false;
        data.getCharacter().purchaseTechnique(form, slot);
        return true;
    }

    /** Everything the character could buy now, in path order: each form, then its slots. */
    public static java.util.List<Offer> offers(PlayerData data) {
        java.util.List<Offer> result = new java.util.ArrayList<>();
        if (!canBuyKit(data)) return result;
        String identity = data.getCharacter().getZanpakutoIdentity();
        for (String form : com.bleachmod.common.progression.PriceTable.FORMS) {
            if (canPurchaseForm(data, form)) result.add(new Offer(form, 0, com.bleachmod.common.progression.PriceTable.form(identity, form)));
            else if (purchasableIgnoringEra(data, form) && eraRequired(data, form) > 0) // shown, but locked until the era
                result.add(new Offer(form, 0, com.bleachmod.common.progression.PriceTable.form(identity, form), eraRequired(data, form)));
            for (int slot = 1; slot <= 4; slot++)
                if (canPurchaseTechnique(data, form, slot)) result.add(new Offer(form, slot, com.bleachmod.common.progression.PriceTable.slot(identity, form, slot)));
        }
        return result;
    }

    /** Legacy "zanpakuto" skill tier for quest prerequisites: 1 = Shikai bought, 2 = Bankai bought. */
    public static int zanpakutoTier(PlayerData data) {
        CharacterData character = data.getCharacter();
        return character.isFormPurchased("bankai") ? 2 : character.isFormPurchased("shikai") ? 1 : 0;
    }
    public static void normalize(PlayerData data) {
        data.refreshDerivedResources();
        if (com.bleachmod.Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) {
            if (!TransformationsHelper.isUnlocked(data, "zanpakuto", data.getCharacter().getActiveForm()))
                data.getCharacter().setActiveForm("zanpakuto","sealed");
            if (!TransformationsHelper.isSelectable(data,"zanpakuto",data.getCharacter().getSelectedForm()))
                data.getCharacter().setSelectedForm("zanpakuto","sealed");
        } else if (com.bleachmod.Reference.RACE_QUINCY.equals(data.getCharacter().getRace())) {
            if (com.bleachmod.Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getActiveFormGroup())) {
                data.getCharacter().setActiveForm("", "");
            }
            if (com.bleachmod.Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getSelectedFormGroup())) {
                data.getCharacter().setSelectedForm("", "");
            }
        }
        data.getResources().setActionCharge(0);
        data.getStatus().clearTransformationState();
    }
    public static void normalize(ServerPlayer player, PlayerData data) {
        normalize(data);
        applyVitality(player, data);
    }
    public static void applyVitality(ServerPlayer player, PlayerData data) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        boolean wasFull = player.getHealth() >= player.getMaxHealth();
        maxHealth.removeModifier(VITALITY_MODIFIER_ID);
        double amount = Math.min(1004.0D, CombatBalance.HEALTH_PER_VITALITY_RANK
                * data.getAttributes().level(AttributeData.VITALITY));
        if (amount > 0) {
            maxHealth.addTransientModifier(new AttributeModifier(VITALITY_MODIFIER_ID,
                    "bleachmod.vitality", amount, AttributeModifier.Operation.ADDITION));
        }
        if (wasFull || player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }
    public static void sync(ServerPlayer player,PlayerData data) {
        normalize(player, data); SyncHelper.full(player); SyncHelper.appearance(player);
    }
}
