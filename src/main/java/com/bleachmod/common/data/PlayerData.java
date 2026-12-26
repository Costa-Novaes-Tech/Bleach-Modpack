package com.bleachmod.common.data;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.PlayerQuestData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public class PlayerData {
    private final CharacterData character = new CharacterData();
    private final ResourcesData resources = new ResourcesData();
    private final SkillsData skills = new SkillsData();
    private final StatusData status = new StatusData();
    private final GuardData guard = new GuardData();
    public GuardData getGuard() { return guard; }
    private final com.bleachmod.common.appearance.AppearanceData appearance = new com.bleachmod.common.appearance.AppearanceData();
    public com.bleachmod.common.appearance.AppearanceData getAppearance() { return appearance; }
    private final PlayerQuestData playerQuestData = new PlayerQuestData();
    private boolean dataLoaded;
    private final AttributeData attributes = new AttributeData();
    private final com.bleachmod.common.quincy.QuincyData quincy = new com.bleachmod.common.quincy.QuincyData();

    public com.bleachmod.common.quincy.QuincyData getQuincy() { return quincy; }

    private final com.bleachmod.common.order.OrderData orders = new com.bleachmod.common.order.OrderData();

    public com.bleachmod.common.order.OrderData getOrders() { return orders; }
    private final InnerWorldData innerWorld = new InnerWorldData();
    public InnerWorldData getInnerWorld() { return innerWorld; }

    public AttributeData getAttributes() { return attributes; }

    /** Maximum Reiatsu each level of Reserve adds. */
    public static final int REIATSU_PER_RESERVE = 20;

    /** Up to where an attribute can be bought now. Quincy have no campaign yet, so nothing would ever raise theirs. */
    public int attributeCap() {
        return Reference.RACE_QUINCY.equals(character.getRace()) ? AttributeData.NO_CAP : AttributeData.cap(character.getPersonalEra());
    }

    public void refreshDerivedResources() {
        resources.setMaxStamina(com.bleachmod.common.StaminaPolicy.maximum(attributes.points(AttributeData.RESISTANCE)));
        boolean wasFull = resources.isReiatsuFull();
        double derived = Reference.BASE_REIATSU + REIATSU_PER_RESERVE * com.bleachmod.common.CombatBalance.level(attributes.points(AttributeData.RESERVE));
        resources.setMaxReiatsu((float)Math.min(Float.MAX_VALUE, derived));
        if (wasFull) resources.fillReiatsu();
    }

    public double getBattlePower() {
        return attributes.total() / (double) com.bleachmod.common.CombatBalance.POINTS_PER_LEVEL * (resources.getMaxReiatsu() / 10.0D);
    }

    public CharacterData getCharacter() {
        return character;
    }

    public ResourcesData getResources() {
        return resources;
    }

    public SkillsData getSkills() {
        return skills;
    }

    public StatusData getStatus() {
        return status;
    }

    public PlayerQuestData getPlayerQuestData() {
        return playerQuestData;
    }

    public boolean isDataLoaded() {
        return dataLoaded;
    }

    public void setDataLoaded(boolean dataLoaded) {
        this.dataLoaded = dataLoaded;
    }

    public void updateTransformationSkillLimits(String race) {
        if (Reference.RACE_SHINIGAMI.equals(race) || race == null || race.isBlank()) {
            skills.registerOrUpdate(Reference.SKILL_ZANPAKUTO, Reference.ZANPAKUTO_MAX_LEVEL);
        }
    }

    public void initializeQuincy() {
        guard.reset();
        character.setRace(Reference.RACE_QUINCY);
        character.setActiveForm("", "");
        character.setSelectedForm("", "");
        status.setHasCreatedCharacter(true);
        updateTransformationSkillLimits(Reference.RACE_QUINCY);
        resources.setMaxReiatsu(Reference.BASE_REIATSU);
        resources.setCurrentReiatsu(Reference.BASE_REIATSU);
        resources.setActionCharge(0);
        status.clearTransientState();
        quincy.resetTransientState();
        resources.fillStamina();
    }

    public void initializeShinigami() {
        guard.reset();
        character.initializeShinigami();
        status.setHasCreatedCharacter(true);
        updateTransformationSkillLimits(Reference.RACE_SHINIGAMI);
        resources.setMaxReiatsu(Reference.BASE_REIATSU);
        resources.setCurrentReiatsu(Reference.BASE_REIATSU);
        resources.setActionCharge(0);
        status.clearTransientState();
        resources.fillStamina();
    }

    public void resetTransientState() {
        guard.release();
        resources.setActionCharge(0);
        status.clearTransientState();
        quincy.resetTransientState();
    }

    /** Leaving a level ends combat and drops what was bound to it, but cooldowns travel with the player. */
    public void resetLevelBoundState() {
        guard.release();
        resources.setActionCharge(0);
        status.clearTransformationState();
        status.clearCombat();
        quincy.resetTransientState();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schemaVersion", 16);
        tag.put("guard", guard.save());
        tag.put("attributes", attributes.save());
        tag.put("quincy", quincy.save());
        tag.put("character", character.save());
        tag.put("appearance", appearance.save());
        tag.put("resources", resources.save());
        tag.put("skills", skills.save());
        tag.put("status", status.save());
        tag.put("playerQuestData", playerQuestData.save());
        tag.put("orders", orders.save());
        tag.put("innerWorld", innerWorld.save());
        return tag;
    }

    /** Marks a network packet that carries only some sections: it is current data, never an old save to migrate. */
    public static final String PARTIAL_SYNC = "partialSync";

    public void load(CompoundTag tag) {
        boolean partial = tag.getBoolean(PARTIAL_SYNC);
        if (tag.contains("guard")) guard.load(tag.getCompound("guard"));
        else if (tag.contains("schemaVersion")) guard.reset(); // Legacy saves start with full posture.
        if (tag.contains("character")) {
            character.load(tag.getCompound("character"));
        }
        // Saves before schema 9 have no appearance and keep the player's own Minecraft skin.
        if (tag.contains("appearance")) appearance.load(tag.getCompound("appearance"));
        if (tag.contains("resources")) {
            resources.load(tag.getCompound("resources"));
        }
        if (tag.contains("skills")) {
            skills.load(tag.getCompound("skills"));
        }
        if (tag.contains("status")) {
            status.load(tag.getCompound("status"));
        }
        if (tag.contains("playerQuestData")) {
            playerQuestData.load(tag.getCompound("playerQuestData"));
        }
        if (tag.contains("attributes")) attributes.load(tag.getCompound("attributes"));
        if (tag.contains("orders")) orders.load(tag.getCompound("orders")); else if (!partial) orders.load(new CompoundTag());
        if (tag.contains("innerWorld")) innerWorld.load(tag.getCompound("innerWorld")); else if (!partial) innerWorld.load(new CompoundTag());
        if (tag.contains("quincy")) quincy.load(tag.getCompound("quincy"));
        if (tag.contains("attributes") || tag.contains("schemaVersion"))
            resources.setMaxStamina(com.bleachmod.common.StaminaPolicy.maximum(attributes.points(AttributeData.RESISTANCE)));
        updateTransformationSkillLimits(character.getRace());
        if (!partial && tag.contains("character") && !tag.getCompound("character").contains("unlockedForms")
                && CharacterData.RYUJIN.equals(character.getZanpakutoIdentity())) {
            character.unlockForm("sealed");
            if (skills.getLevel("zanpakuto") >= 1 || character.getMastery("zanpakuto", "shikai") > 0) character.unlockForm("shikai");
            if (skills.getLevel("zanpakuto") >= 2 || character.getMastery("zanpakuto", "bankai") > 0) character.unlockForm("bankai");
        }
        if(tag.contains("schemaVersion") && tag.getInt("schemaVersion")<9 && tag.contains("status")) {
            status.setIgnitionActive(false); // Retired sealed toggle must not survive the repertory migration.
        }
        dataLoaded = true;
        if (partial) return;
        if (tag.getInt("schemaVersion") < 5 && tag.contains("character") && status.hasCreatedCharacter()) character.preserveLegacyTechniques();
        // Schema 10 (phase 1.4 a): Shikai/Bankai bought per Zanpakuto and techniques bought per slot.
        if (tag.contains("character") && tag.getInt("schemaVersion") < 10) character.migrateLegacyPurchases(skills.getLevel("zanpakuto"));
        // Schema 11 (phase 1.4 e): personal era from completed sagas; Bankai already discovered or bought stays exempt from the gate.
        if (tag.contains("character") && tag.getInt("schemaVersion") < 11)
            character.migrateEra(com.bleachmod.common.progression.PersonalEra.fromCompletedSagas(playerQuestData));
        // Schema 12 (phase 1.4 g): the Asauchi release is gone for new characters; owners keep it, dev-bound saves count as chosen.
        if (tag.contains("character") && tag.getInt("schemaVersion") < 12) character.migrateFirstChoice();
        // Schema 13 (M14-05D): mission difficulty. Older saves need nothing written: PlayerQuestData reads NORMAL and
        // "not chosen" (the choice shows on the next journal opening) and accepted attempts without one stay on NORMAL.
        // Schema 14 (Denreishinki orders): the "orders" tag is new; an older save reads an empty OrderData, nothing is taken away.
        // Schema 15 (B4, Inner Worlds): the "innerWorld" tag is new; an older or damaged one reads "not inside".
    }

    public void copyFrom(PlayerData other) {
        load(other.save());
    }

    public static Optional<PlayerData> get(ServerPlayer player) {
        return player.getCapability(PlayerCapability.INSTANCE).resolve();
    }
}
