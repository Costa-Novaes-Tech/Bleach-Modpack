package com.bleachmod.common.technique;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.MissionDifficultyService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;
import java.util.function.BooleanSupplier;

/**
 * Whether what hurts right now is steel, a weapon or a bare hand that touches the body (R-3). The damage source alone does not say it: techniques that throw fire or petals from afar use the one of a plain blow.
 * So a technique is judged by its name, and one that nobody judged counts as power that travels: the still blade stops what touches it, and only holds a part of the rest.
 */
public final class Contact {
    /** The blade or the body of who attacks reaches the other. */
    public static final Set<String> TOUCH = Set.of(
            "sealed_cut", "sealed_sweep", "ikkotsu", "sokotsu", "flame_dash", "higashi",
            "front_cut", "wide_cut", "ryusenka",
            "single_cut", "senka", "tendon_cut", "hakuteiken",
            "brutal_cut", "kendo", "berserk_charge", "fury",
            "cane_draw");
    /** Fire, ice, petals, Kido, waves and whatever else leaves who attacks; here only so that no technique is left unjudged. */
    public static final Set<String> POWER = Set.of(
            "flame_barrage", "flame_fan", "flame_tornado", "jokaku", "minami", "steam_cut",
            "ice_dragon", "crescent_chain", "sennen", "glacial_zone", "hydra_assault", "ice_eruption",
            "petal_cut", "petal_stream", "petal_convergence", "five_cuts", "floral_garden", "senkei",
            "nozarashi_cut", "crushing_leap", "drink_nozarashi", "roar", "world_cleaver",
            "byakurai", "senju_koten_taiho", "nake", "shibari", "hiasobi", "dissection", "final_stitch");
    /** They hurt nobody. */
    public static final Set<String> HARMLESS = Set.of("frost_armor", "duel_control", "still_blade", "petal_guard", "spiritual_pressure", "eyepatch", "battle_thirst", "six_rods", "shield", "reconstruction", "path");
    private static final ThreadLocal<Boolean> POWERED = new ThreadLocal<>();
    private Contact() { }

    /** For a creature whose blow is no touch: a beam, a cry, a bomb or the ground that jumps. */
    public static boolean power(BooleanSupplier blow) { var before = POWERED.get(); POWERED.set(true); try { return blow.getAsBoolean(); } finally { if (before == null) POWERED.remove(); else POWERED.set(before); } }
    /** Asked while the damage is being dealt. */
    public static boolean touches(DamageSource source) {
        if (POWERED.get() != null || !(source.getEntity() instanceof LivingEntity who) || source.getDirectEntity() != who || source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) return false;
        if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK) && !source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) && !source.is(DamageTypes.STING) && !source.is(MissionDifficultyService.MISSION_ATTACK)) return false;
        if (!MasteryPracticeService.isTechniqueDamage()) return true; int slot = MasteryPracticeService.techniqueSlot(); // a plain blow, with a sword or a fist
        return who instanceof ServerPlayer p && PlayerCapability.get(p).map(d -> !com.bleachmod.common.quincy.QuincyTechniqueService.isQuincy(d) && TechniqueDefinitions.find(d.getCharacter().getZanpakutoIdentity(), d.getCharacter().getActiveForm(), slot).map(t -> TOUCH.contains(t.id())).orElse(false)).orElse(false);
    }
}
