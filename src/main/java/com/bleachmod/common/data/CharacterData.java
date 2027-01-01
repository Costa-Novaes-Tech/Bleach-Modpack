package com.bleachmod.common.data;

import com.bleachmod.Reference;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CharacterData {
    private final java.util.Set<String> unlockedForms = new java.util.HashSet<>();
    public static final String RYUJIN = "ryujin_jakka";
    public static final String HYORINMARU = "hyorinmaru";
    public static final String SENBONZAKURA = "senbonzakura";
    public static final String BENIHIME = "benihime";
    public static final String NOZARASHI = "nozarashi";
    public static final String ASAUCHI = "asauchi";
    private String zanpakutoIdentity = ASAUCHI;
    private final java.util.Set<String> unlockedTechniques = new java.util.HashSet<>();
    /** Bought with SP (D3): same keys as unlockedForms / unlockedTechniques. Discovery alone no longer grants use. */
    private final java.util.Set<String> purchasedForms = new java.util.HashSet<>();
    private final java.util.Set<String> purchasedTechniques = new java.util.HashSet<>();
    private final Map<String, Double> techniqueMasteries = new HashMap<>();
    public static boolean knownIdentity(String identity) { return ASAUCHI.equals(identity) || RYUJIN.equals(identity) || HYORINMARU.equals(identity) || SENBONZAKURA.equals(identity) || BENIHIME.equals(identity) || NOZARASHI.equals(identity); }
    public boolean supportsForm(String form) { return knownIdentity(zanpakutoIdentity) && java.util.Set.of("sealed", "shikai", "bankai").contains(form); }
    private String techniqueKey(String form, int slot) { return techniqueKey(zanpakutoIdentity, form, slot); }
    private static String techniqueKey(String identity, String form, int slot) {
        String suffix=(RYUJIN.equals(identity) || HYORINMARU.equals(identity) || BENIHIME.equals(identity))
                ? com.bleachmod.common.technique.TechniqueDefinitions.find(identity,form,slot).map(d->d.id()).orElse("unavailable") : Integer.toString(slot);
        return identity + "|" + form + "|" + suffix;
    }
    private static String formKey(String identity, String form) { return RYUJIN.equals(identity) ? form : identity + "|" + form; }
    /**
     * Personal era (phase 1.4 e): the era of the campaign this character has lived through. New characters start at 1.
     * Completing a saga raises it; it never lowers except through the dev setter. It gates the DISCOVERY and the
     * PURCHASE of Bankai (see BankaiEraGate); a Bankai already bought is never re-gated.
     */
    private int personalEra = 1;
    /** Identities whose Bankai the character already had discovered or bought before era gating (schema 11): never gated. */
    private final java.util.Set<String> legacyBankaiExempt = new java.util.HashSet<>();
    /** Identities whose Bankai a quest reward tried to discover before the era allowed it; honored when the era rises. */
    private final java.util.Set<String> bankaiPending = new java.util.HashSet<>();
    private static final java.util.List<String> ALL_IDENTITIES = java.util.List.of(ASAUCHI, RYUJIN, HYORINMARU, SENBONZAKURA, BENIHIME, NOZARASHI);
    public int getPersonalEra() { return personalEra; }
    /** Raises the era, never lowers it. Returns whether it rose; a rise re-checks every pending Bankai discovery. */
    public boolean raisePersonalEra(int era) {
        if (era <= personalEra) return false;
        personalEra = Math.min(era, 1000);
        resolvePendingBankai();
        return true;
    }
    /** Dev only: sets the era exactly (minimum 1) and re-checks pending discoveries. Purchased Bankai stay owned. */
    public void setPersonalEra(int era) { personalEra = Math.max(1, Math.min(era, 1000)); resolvePendingBankai(); }
    public boolean isBankaiExempt(String identity) { return legacyBankaiExempt.contains(identity); }
    public boolean isBankaiDiscoveryPending(String identity) { return bankaiPending.contains(identity); }
    /** Quest rewards: discovers the bound Zanpakuto's Bankai if the era allows it, otherwise records it as pending. */
    public void discoverBankai() {
        if (com.bleachmod.common.progression.BankaiEraGate.allows(this, zanpakutoIdentity)) { unlockForm("bankai"); bankaiPending.remove(zanpakutoIdentity); }
        else bankaiPending.add(zanpakutoIdentity);
    }
    /** Discovers the Bankai of every Zanpakuto whose era gate is now open and whose discovery was pending (reward or Mastery 25). */
    private void resolvePendingBankai() {
        for (String id : ALL_IDENTITIES) {
            String bankai = formKey(id, "bankai");
            if (unlockedForms.contains(bankai)) { bankaiPending.remove(id); continue; }
            if (!com.bleachmod.common.progression.BankaiEraGate.allows(this, id)) continue;
            boolean masteryReady = unlockedForms.contains(formKey(id, "shikai"))
                    && getZanpakutoMastery(id, "shikai") >= com.bleachmod.common.technique.TechniqueProgression.BANKAI_MASTERY;
            if (bankaiPending.remove(id) || masteryReady) unlockedForms.add(bankai);
        }
    }
    /**
     * Save schema 11: era gating arrived after Bankai were discovered or bought. Never take access away: every
     * Zanpakuto with a discovered or purchased Bankai is exempt, and the era never starts below what sagas already completed.
     */
    public void migrateEra(int completedSagaEra) {
        personalEra = Math.max(1, Math.max(personalEra, completedSagaEra));
        for (String id : ALL_IDENTITIES) {
            String bankai = formKey(id, "bankai");
            if (unlockedForms.contains(bankai) || purchasedForms.contains(bankai)) legacyBankaiExempt.add(id);
        }
    }
    /** Phase 1.4 g: the one-time choice of the first Zanpakuto (Inner World) was made. Dev binds never touch it. */
    private boolean firstZanpakutoChosen;
    /** Phase 1.4 g: save from before the Asauchi release was removed; keeps and may still buy its Asauchi Shikai/Bankai. */
    private boolean asauchiReleaseLegacy;
    /** Phase 1.4 g2: the Jinzen focus test was passed once (or never needed). A chosen first Zanpakuto implies it. */
    private boolean innerWorldAwakened;
    public boolean isFirstZanpakutoChosen() { return firstZanpakutoChosen; }
    public void setFirstZanpakutoChosen(boolean value) { firstZanpakutoChosen = value; if (value) innerWorldAwakened = true; }
    public boolean isInnerWorldAwakened() { return innerWorldAwakened || firstZanpakutoChosen; }
    public void setInnerWorldAwakened(boolean value) { innerWorldAwakened = value; }
    public boolean isAsauchiReleaseLegacy() { return asauchiReleaseLegacy; }
    public void setAsauchiReleaseLegacy(boolean value) { asauchiReleaseLegacy = value; }
    /**
     * Save schema 12: the Asauchi release no longer exists for new characters. A character that already discovered or bought
     * an Asauchi Shikai/Bankai keeps it; a Shinigami already bound to another Zanpakuto (dev bind) counts as having chosen.
     */
    public void migrateFirstChoice() {
        for (String form : java.util.List.of("shikai", "bankai")) {
            String key = formKey(ASAUCHI, form);
            if (unlockedForms.contains(key) || purchasedForms.contains(key)) asauchiReleaseLegacy = true;
        }
        if (com.bleachmod.Reference.RACE_SHINIGAMI.equals(race) && !ASAUCHI.equals(zanpakutoIdentity)) firstZanpakutoChosen = true;
        if (firstZanpakutoChosen) innerWorldAwakened = true;
    }
    public boolean isFormPurchased(String form) { return supportsForm(form) && ("sealed".equals(form) || purchasedForms.contains(identityKey(form))); }
    // Raw storage: the rule that new characters cannot buy the Asauchi release lives in ProgressionService (phase 1.4 g).
    public void purchaseForm(String form) { if (supportsForm(form) && !"sealed".equals(form)) purchasedForms.add(identityKey(form)); }
    public boolean isTechniquePurchased(String form, int slot) { return slot >= 1 && slot <= 4 && purchasedTechniques.contains(techniqueKey(form, slot)); }
    public void purchaseTechnique(String form, int slot) { if (supportsForm(form) && !ASAUCHI.equals(zanpakutoIdentity) && slot >= 1 && slot <= 4) purchasedTechniques.add(techniqueKey(form, slot)); }
    /** Dev kits, QA worlds and tests: owns every form and technique of the bound identity. Discovery is untouched. */
    public void grantOwnedKit() {
        purchaseForm("shikai"); purchaseForm("bankai");
        for (var definition : com.bleachmod.common.technique.TechniqueDefinitions.all())
            if (definition.identity().equals(zanpakutoIdentity) && !definition.id().equals("unavailable"))
                purchasedTechniques.add(techniqueKey(zanpakutoIdentity, definition.form(), definition.slot()));
    }
    /** Techniques that did not exist while the old rules opened them for free: nobody had them, so an old save is not given them. */
    private static final java.util.Set<String> YOUNGER_THAN_SHOP = java.util.Set.of("ikkotsu", "sokotsu");
    /**
     * Save schema 10: Shikai/Bankai were bought once per player (skill "zanpakuto") and techniques were free.
     * Never take access away: every discovered form the old level covered, every discovered technique and every
     * technique the old mastery rule already opened becomes owned, per identity the character actually used.
     */
    public void migrateLegacyPurchases(int legacyZanpakutoLevel) {
        for (String id : java.util.List.of(ASAUCHI, RYUJIN, HYORINMARU, SENBONZAKURA, BENIHIME, NOZARASHI)) {
            boolean owned = id.equals(zanpakutoIdentity) || (RYUJIN.equals(id)
                    ? unlockedForms.stream().anyMatch(f -> !f.contains("|")) || formMasteries.keySet().stream().anyMatch(k -> k.startsWith("zanpakuto:"))
                    : unlockedForms.stream().anyMatch(f -> f.startsWith(id + "|")) || formMasteries.keySet().stream().anyMatch(k -> k.startsWith(id + "|")));
            if (!owned) continue;
            if (legacyZanpakutoLevel >= 1 && unlockedForms.contains(formKey(id, "shikai"))) purchasedForms.add(formKey(id, "shikai"));
            if (legacyZanpakutoLevel >= 2 && unlockedForms.contains(formKey(id, "bankai"))) purchasedForms.add(formKey(id, "bankai"));
            for (var definition : com.bleachmod.common.technique.TechniqueDefinitions.all()) {
                if (!definition.identity().equals(id) || definition.id().equals("unavailable") || YOUNGER_THAN_SHOP.contains(definition.id())) continue;
                String key = techniqueKey(id, definition.form(), definition.slot());
                if (unlockedTechniques.contains(key) || getZanpakutoMastery(id, definition.form()) >= definition.mastery()) purchasedTechniques.add(key);
            }
        }
    }
    public boolean isTechniqueDiscovered(String form, int slot) { return unlockedTechniques.contains(techniqueKey(form, slot)); }
    public void unlockTechnique(String form, int slot) { if (supportsForm(form) && !ASAUCHI.equals(zanpakutoIdentity) && slot >= 1 && slot <= 4) unlockedTechniques.add(techniqueKey(form, slot)); }
    public double getTechniqueMastery(String form, int slot) { return techniqueMasteries.getOrDefault(techniqueKey(form, slot), 0D); }
    public void addTechniqueMastery(String form, int slot, double amount) {
        if (Double.isFinite(amount) && amount > 0 && slot >= 1 && slot <= 4 && !ASAUCHI.equals(zanpakutoIdentity))
            techniqueMasteries.put(techniqueKey(form, slot), Math.min(100, getTechniqueMastery(form, slot) + amount));
    }
    public void preserveLegacyTechniques() {
        String active = zanpakutoIdentity;
        for (String id : java.util.List.of(RYUJIN, HYORINMARU)) {
            boolean owned = id.equals(active) || (RYUJIN.equals(id) ? unlockedForms.stream().anyMatch(f -> !f.contains("|"))
                    || formMasteries.keySet().stream().anyMatch(k -> k.startsWith("zanpakuto:"))
                    : unlockedForms.stream().anyMatch(f -> f.startsWith(id + "|")) || formMasteries.keySet().stream().anyMatch(k -> k.startsWith(id + "|")));
            if (owned) for (var definition:com.bleachmod.common.technique.TechniqueDefinitions.all())
                if(definition.identity().equals(id) && !definition.id().equals("unavailable")) unlockedTechniques.add(id+"|"+definition.form()+"|"+definition.id());
        }
    }
    private boolean iceArmorVisual;
    private int senbonBlade;
    public int getSenbonBlade() { return senbonBlade; }
    public void setSenbonBlade(int mode) { senbonBlade = Math.max(0, Math.min(2, mode)); }
    private int carryState;
    public int getCarryState() { return carryState; }
    public void setCarryState(int state) { carryState = state >= 0 && state <= 3 ? state : 0; }
    public boolean isIceArmorVisual() { return iceArmorVisual; }
    public void setIceArmorVisual(boolean active) { iceArmorVisual = active; }
    public String getZanpakutoIdentity() { return zanpakutoIdentity; }
    /** Operator prototype switch; each identity retains its own archived progress. */
    public void bindZanpakuto(String identity) {
        if (!knownIdentity(identity)) throw new IllegalArgumentException("Unknown zanpakuto");
        zanpakutoIdentity = identity;
        setSelectedForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
        setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
    }
    private String identityKey(String key) { return RYUJIN.equals(zanpakutoIdentity) ? key : zanpakutoIdentity + "|" + key; }
    public void unlockZanpakutoForm(String identity, String form) {
        unlockedForms.add(RYUJIN.equals(identity) ? form : identity + "|" + form);
    }
    public double getZanpakutoMastery(String identity, String form) {
        String key = Reference.GROUP_ZANPAKUTO + ":" + form;
        return formMasteries.getOrDefault(RYUJIN.equals(identity) ? key : identity + "|" + key, 0.0D);
    }
    public void setZanpakutoMastery(String identity, String form, double value) {
        String key = Reference.GROUP_ZANPAKUTO + ":" + form;
        formMasteries.put(RYUJIN.equals(identity) ? key : identity + "|" + key,
                Double.isFinite(value) ? Math.max(0, Math.min(100, value)) : 0);
    }
    public void unlockForm(String form) { unlockedForms.add(identityKey(form)); }
    public boolean isFormDiscovered(String form) { return supportsForm(form) && ("sealed".equals(form) || unlockedForms.contains(identityKey(form))); }
    private String race = "";
    private String selectedFormGroup = "";
    private String selectedForm = "";
    private String activeFormGroup = "";
    private String activeForm = "";
    private final Map<String, Double> formMasteries = new HashMap<>();

    public String getRace() {
        return race;
    }

    public void setRace(String race) {
        this.race = race == null ? "" : race.toLowerCase(Locale.ROOT);
    }

    public String getSelectedFormGroup() {
        return selectedFormGroup;
    }

    public String getSelectedForm() {
        return selectedForm;
    }

    public void setSelectedForm(String group, String form) {
        this.selectedFormGroup = group == null ? "" : group.toLowerCase(Locale.ROOT);
        this.selectedForm = form == null ? "" : form.toLowerCase(Locale.ROOT);
    }

    public String getActiveFormGroup() {
        return activeFormGroup;
    }

    public String getActiveForm() {
        return activeForm;
    }

    /** The form the next release goes to; the active form when nothing else was chosen. */
    public String getTargetForm() {
        return selectedForm.isEmpty() ? activeForm : selectedForm;
    }

    public boolean hasPendingTarget() {
        return !getTargetForm().equalsIgnoreCase(activeForm);
    }

    public void setActiveForm(String group, String form) {
        this.activeFormGroup = group == null ? "" : group.toLowerCase(Locale.ROOT);
        this.activeForm = form == null ? "" : form.toLowerCase(Locale.ROOT);
    }

    public boolean hasActiveForm() {
        return !activeForm.isEmpty();
    }

    public double getMastery(String group, String form) {
        return formMasteries.getOrDefault(masteryKey(group, form), 0.0D);
    }

    public void setMastery(String group, String form, double value) {
        formMasteries.put(masteryKey(group, form), Double.isFinite(value) ? Math.max(0.0D, Math.min(100.0D, value)) : 0.0D);
    }

    public void addMastery(String group, String form, double amount, double max) {
        double next = Math.min(max, getMastery(group, form) + amount);
        setMastery(group, form, next);
    }

    public void initializeShinigami() {
        zanpakutoIdentity = ASAUCHI;
        unlockForm("sealed");
        setRace(Reference.RACE_SHINIGAMI);
        setSelectedForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
        setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
    }

    public CompoundTag saveAppearance() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("senbonBlade", senbonBlade);
        tag.putInt("carryState", carryState);
        tag.putBoolean("iceArmorVisual", iceArmorVisual);
        tag.putString("race", race);
        tag.putString("zanpakutoIdentity", zanpakutoIdentity);
        tag.putString("activeFormGroup", activeFormGroup);
        tag.putString("activeForm", activeForm);
        return tag;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("techniqueRevision",5);
        tag.putString("race", race);
        tag.putString("zanpakutoIdentity", zanpakutoIdentity);
        tag.putString("selectedFormGroup", selectedFormGroup);
        tag.putString("selectedForm", selectedForm);
        tag.putString("activeFormGroup", activeFormGroup);
        tag.putString("activeForm", activeForm);
        CompoundTag masteries = new CompoundTag();
        formMasteries.forEach(masteries::putDouble);
        tag.put("formMasteries", masteries);
        CompoundTag unlocks = new CompoundTag();
        unlockedForms.forEach(form -> unlocks.putBoolean(form, true));
        tag.put("unlockedForms", unlocks);
        CompoundTag techniques = new CompoundTag(); unlockedTechniques.forEach(key -> techniques.putBoolean(key, true));
        tag.put("unlockedTechniques", techniques);
        CompoundTag boughtForms = new CompoundTag(); purchasedForms.forEach(key -> boughtForms.putBoolean(key, true));
        tag.put("purchasedForms", boughtForms);
        CompoundTag boughtTechniques = new CompoundTag(); purchasedTechniques.forEach(key -> boughtTechniques.putBoolean(key, true));
        tag.put("purchasedTechniques", boughtTechniques);
        tag.putInt("personalEra", personalEra);
        tag.putBoolean("firstZanpakutoChosen", firstZanpakutoChosen);
        tag.putBoolean("innerWorldAwakened", isInnerWorldAwakened());
        tag.putBoolean("asauchiReleaseLegacy", asauchiReleaseLegacy);
        CompoundTag exempt = new CompoundTag(); legacyBankaiExempt.forEach(key -> exempt.putBoolean(key, true)); tag.put("bankaiExempt", exempt);
        CompoundTag pending = new CompoundTag(); bankaiPending.forEach(key -> pending.putBoolean(key, true)); tag.put("bankaiPending", pending);
        CompoundTag mastery = new CompoundTag(); techniqueMasteries.forEach(mastery::putDouble); tag.put("techniqueMasteries", mastery);
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag.contains("senbonBlade")) setSenbonBlade(tag.getInt("senbonBlade"));
        if (tag.contains("carryState")) setCarryState(tag.getInt("carryState"));
        if (tag.contains("iceArmorVisual")) iceArmorVisual = tag.getBoolean("iceArmorVisual");
        // Legacy characters belong to Ryujin; never copy their mastery into Hyorinmaru.
        String identity = tag.getString("zanpakutoIdentity");
        zanpakutoIdentity = !tag.contains("zanpakutoIdentity") ? RYUJIN : knownIdentity(identity) ? identity : ASAUCHI;
        if (tag.contains("unlockedTechniques")) { unlockedTechniques.clear(); unlockedTechniques.addAll(tag.getCompound("unlockedTechniques").getAllKeys()); }
        // Key renames below predate purchases (schema 10), so purchasedTechniques never holds a retired key.
        if (tag.contains("purchasedForms")) { purchasedForms.clear(); purchasedForms.addAll(tag.getCompound("purchasedForms").getAllKeys()); }
        if (tag.contains("purchasedTechniques")) { purchasedTechniques.clear(); purchasedTechniques.addAll(tag.getCompound("purchasedTechniques").getAllKeys()); }
        if (tag.contains("personalEra")) personalEra = Math.max(1, Math.min(tag.getInt("personalEra"), 1000));
        if (tag.contains("firstZanpakutoChosen")) firstZanpakutoChosen = tag.getBoolean("firstZanpakutoChosen");
        if (tag.contains("innerWorldAwakened")) innerWorldAwakened = tag.getBoolean("innerWorldAwakened");
        if (tag.contains("asauchiReleaseLegacy")) asauchiReleaseLegacy = tag.getBoolean("asauchiReleaseLegacy");
        if (tag.contains("bankaiExempt")) { legacyBankaiExempt.clear(); legacyBankaiExempt.addAll(tag.getCompound("bankaiExempt").getAllKeys()); }
        if (tag.contains("bankaiPending")) { bankaiPending.clear(); bankaiPending.addAll(tag.getCompound("bankaiPending").getAllKeys()); }
        if (tag.contains("techniqueMasteries")) {
            techniqueMasteries.clear(); CompoundTag values = tag.getCompound("techniqueMasteries");
            for (String key : values.getAllKeys()) { double value = values.getDouble(key); techniqueMasteries.put(key, Double.isFinite(value) ? Math.max(0, Math.min(100, value)) : 0); }
        }
        if(tag.getInt("techniqueRevision")<2 && (tag.contains("techniqueMasteries") || tag.contains("unlockedTechniques")))migrateElementalTechniques();
        if(tag.getInt("techniqueRevision")<3){
            // Legacy Benihime used numeric slots. Resolve the OLD layout before adopting stable IDs.
            for(String form:java.util.List.of("shikai","bankai")){
                String[] ids=form.equals("bankai")?new String[]{"dissection","reconstruction","final_stitch","path"}:new String[]{"nake","shield","shibari","hiasobi"};
                for(int i=0;i<4;i++){
                    String old=BENIHIME+"|"+form+"|"+(i+1),replacement=BENIHIME+"|"+form+"|"+ids[i];
                    if(unlockedTechniques.contains(old))unlockedTechniques.add(replacement);
                    if(techniqueMasteries.containsKey(old))techniqueMasteries.merge(replacement,techniqueMasteries.get(old),Math::max);
                }
            }
        }
        if(tag.getInt("techniqueRevision")<4){
            for(String[] pair:java.util.List.of(new String[]{"bankai|ice_dragon","bankai|hydra_assault"},new String[]{"bankai|sennen","bankai|ice_eruption"},new String[]{"shikai|duel_control","shikai|sennen"})){
                String old=HYORINMARU+"|"+pair[0],next=HYORINMARU+"|"+pair[1];
                if(unlockedTechniques.contains(old))unlockedTechniques.add(next);
                if(techniqueMasteries.containsKey(old))techniqueMasteries.merge(next,techniqueMasteries.get(old),Math::max);
            }
        }
        if(tag.getInt("techniqueRevision")<5){
            for(String oldKey:java.util.List.of("sealed|gigai","sealed|4")){
                String old=BENIHIME+"|"+oldKey,next=BENIHIME+"|sealed|senju_koten_taiho";
                if(unlockedTechniques.contains(old))unlockedTechniques.add(next);
                if(techniqueMasteries.containsKey(old))techniqueMasteries.merge(next,techniqueMasteries.get(old),Math::max);
            }
        }
        if (tag.contains("unlockedForms")) { unlockedForms.clear(); unlockedForms.addAll(tag.getCompound("unlockedForms").getAllKeys()); }
        if (tag.contains("race")) {
            race = tag.getString("race");
        }
        if (tag.contains("selectedFormGroup")) {
            selectedFormGroup = tag.getString("selectedFormGroup");
        }
        if (tag.contains("selectedForm")) {
            selectedForm = tag.getString("selectedForm");
        }
        if (tag.contains("activeFormGroup")) {
            activeFormGroup = tag.getString("activeFormGroup");
        }
        if (tag.contains("activeForm")) {
            activeForm = tag.getString("activeForm");
        }
        if (tag.contains("formMasteries")) {
            formMasteries.clear();
            CompoundTag masteries = tag.getCompound("formMasteries");
            for (String key : masteries.getAllKeys()) {
                double value = masteries.getDouble(key); formMasteries.put(key, Double.isFinite(value) ? Math.max(0, Math.min(100, value)) : 0);
            }
        }
    }

    private String masteryKey(String group, String form) {
        String key = (group == null ? "" : group.toLowerCase(Locale.ROOT)) + ":"
                + (form == null ? "" : form.toLowerCase(Locale.ROOT));
        return Reference.GROUP_ZANPAKUTO.equalsIgnoreCase(group) ? identityKey(key) : key;
    }
    /** Preserve semantic attacks across slot moves; retired numeric keys remain archived. */
    private void migrateElementalTechniques(){
        for(String id:java.util.List.of(RYUJIN,HYORINMARU))for(String form:java.util.List.of("sealed","shikai","bankai"))for(int slot=1;slot<=4;slot++){
            String old=id+"|"+form+"|"+slot,next=null;
            if(id.equals(RYUJIN)){
                if(!form.equals("bankai") && slot==2)next=id+"|shikai|flame_barrage";
                if(form.equals("bankai"))next=switch(slot){case 1->id+"|bankai|flame_dash";case 2->id+"|shikai|flame_fan";case 3->id+"|shikai|flame_tornado";default->id+"|bankai|steam_cut";};
            }else{
                if(form.equals("sealed"))next=switch(slot){case 1->id+"|sealed|front_cut";case 2->id+"|sealed|wide_cut";case 4->id+"|sealed|duel_control";default->null;};
                else if(slot==1)next=id+"|"+form+"|ice_dragon";
                else if(slot==4)next=id+"|"+form+"|glacial_zone";
            }
            if(next==null)continue;
            if(unlockedTechniques.contains(old))unlockedTechniques.add(next);
            if(techniqueMasteries.containsKey(old))techniqueMasteries.merge(next,techniqueMasteries.get(old),Math::max);
        }
    }
}
