package com.bleachmod.common.visual;

/**
 * Pure, deterministic state machine mapping live player state to the 84 canonical animation clips
 * in {@code assets/bleachmod/animations/bleach_humanoid_v7.animation.json}:
 *  - 40 base humanoid v7 clips
 *  - 14 Shinigami Yari combat/locomotion clips
 *  - 15 Onda 3B clips (Katana 3-hit/guard/charge/dual-wield, Quincy bow/Vollständig/barrage, Reishi flight, reactions)
 *  - 15 Onda 3C individual Zanpakutō clips (Ryūjin Jakka, Benihime, Hyōrinmaru, Senbonzakura, Nozarashi)
 */
public final class HumanoidClipResolver {
    private HumanoidClipResolver() { }

    public enum WeaponKind {
        NONE,
        SHINIGAMI_YARI,
        SWORD,
        QUINCY_BOW,
        BOW,
        TRIDENT,
        PICKAXE,
        AXE,
        SHOVEL,
        HOE,
        ITEM
    }

    public record State(
            WeaponKind weapon,
            String zanpakutoId,
            String activeSkillKind,
            boolean dualWield,
            boolean guardActive,
            boolean guardBroken,
            boolean dodging,
            boolean charging,
            boolean hurt,
            boolean dying,
            boolean swinging,
            int comboStep,
            boolean usingItem,
            boolean bowJustReleased,
            boolean eating,
            boolean drinking,
            boolean fallFlying,
            boolean airFlying,
            boolean vollstandigActive,
            boolean quincyBarrageActive,
            boolean swimming,
            boolean inWater,
            boolean crouching,
            boolean sprinting,
            boolean moving,
            boolean onGround,
            double verticalVel,
            boolean justLanded
    ) {
        /** Backward-compatible 27-arg constructor (defaults activeSkillKind to empty). */
        public State(WeaponKind weapon, String zanpakutoId, boolean dualWield, boolean guardActive, boolean guardBroken,
                     boolean dodging, boolean charging, boolean hurt, boolean dying, boolean swinging,
                     int comboStep, boolean usingItem, boolean bowJustReleased, boolean eating,
                     boolean drinking, boolean fallFlying, boolean airFlying, boolean vollstandigActive,
                     boolean quincyBarrageActive, boolean swimming, boolean inWater, boolean crouching,
                     boolean sprinting, boolean moving, boolean onGround, double verticalVel, boolean justLanded) {
            this(weapon, zanpakutoId, "", dualWield, guardActive, guardBroken, dodging, charging, hurt, dying, swinging,
                    comboStep, usingItem, bowJustReleased, eating, drinking, fallFlying, airFlying,
                    vollstandigActive, quincyBarrageActive, swimming, inWater, crouching, sprinting,
                    moving, onGround, verticalVel, justLanded);
        }

        /** Backward-compatible 26-arg constructor (defaults zanpakutoId & activeSkillKind to empty). */
        public State(WeaponKind weapon, boolean dualWield, boolean guardActive, boolean guardBroken,
                     boolean dodging, boolean charging, boolean hurt, boolean dying, boolean swinging,
                     int comboStep, boolean usingItem, boolean bowJustReleased, boolean eating,
                     boolean drinking, boolean fallFlying, boolean airFlying, boolean vollstandigActive,
                     boolean quincyBarrageActive, boolean swimming, boolean inWater, boolean crouching,
                     boolean sprinting, boolean moving, boolean onGround, double verticalVel, boolean justLanded) {
            this(weapon, "", "", dualWield, guardActive, guardBroken, dodging, charging, hurt, dying, swinging,
                    comboStep, usingItem, bowJustReleased, eating, drinking, fallFlying, airFlying,
                    vollstandigActive, quincyBarrageActive, swimming, inWater, crouching, sprinting,
                    moving, onGround, verticalVel, justLanded);
        }

        /** Convenience constructor for simple locomotion/weapon queries (defaults combat reactions to false). */
        public static State simple(WeaponKind weapon, boolean guardActive, boolean swinging, int comboStep,
                                   boolean usingItem, boolean eating, boolean drinking, boolean fallFlying,
                                   boolean swimming, boolean inWater, boolean crouching, boolean sprinting,
                                   boolean moving, boolean onGround, double verticalVel, boolean justLanded) {
            return new State(weapon, "", "", false, guardActive, false, false, false, false, false,
                    swinging, comboStep, usingItem, false, eating, drinking, fallFlying, false, false, false,
                    swimming, inWater, crouching, sprinting, moving, onGround, verticalVel, justLanded);
        }
    }

    public record ClipSelection(String clipName, boolean loop, int transitionTicks) { }

    private static final String[] YARI_COMBOS = {
            "animation.humanoid.spear_combo_1_thrust",
            "animation.humanoid.spear_combo_2_sweep_cut",
            "animation.humanoid.spear_combo_3_rising_cut",
            "animation.humanoid.spear_combo_4_tornado",
            "animation.humanoid.spear_combo_5_overhead_slam"
    };

    private static final String[] KATANA_COMBOS = {
            "animation.humanoid.humanoid_basic_sword_swing",
            "animation.humanoid.humanoid_basic_sword_swing_2",
            "animation.humanoid.katana_combo_3_finisher"
    };

    private static final String[] DUAL_WIELD_COMBOS = {
            "animation.humanoid.dual_wield_slash",
            "animation.humanoid.dual_wield_combo_2_alt_horiz",
            "animation.humanoid.dual_wield_combo_3_twin_rising",
            "animation.humanoid.dual_wield_combo_4_cyclone_spin",
            "animation.humanoid.dual_wield_combo_5_twin_slam"
    };

    private static String zanpakutoPrefix(String id) {
        if (id == null || id.isEmpty()) return "";
        return switch (id) {
            case "ryujin_jakka" -> "zanpakuto_ryujin";
            case "ryujin_jakka_bankai" -> "zanpakuto_ryujin_bankai";
            case "benihime" -> "zanpakuto_benihime";
            case "hyorinmaru" -> "zanpakuto_hyorinmaru";
            case "senbonzakura" -> "zanpakuto_senbonzakura";
            case "nozarashi" -> "zanpakuto_nozarashi";
            default -> "";
        };
    }

    private static String resolveSwordAttackClip(String zanpakutoId, int comboStep) {
        int step = Math.floorMod(comboStep, KATANA_COMBOS.length);
        String prefix = zanpakutoPrefix(zanpakutoId);
        if (!prefix.isEmpty()) {
            if (step == 0) return "animation.humanoid." + prefix + "_slash_1";
            if (step == 1) return "animation.humanoid." + prefix + "_slash_2";
            return "animation.humanoid." + prefix + "_slash_3";
        }
        return KATANA_COMBOS[step];
    }

    private static String resolveSwordIdleClip(String zanpakutoId) {
        String prefix = zanpakutoPrefix(zanpakutoId);
        if (!prefix.isEmpty()) {
            return "animation.humanoid." + prefix + "_idle";
        }
        return "animation.humanoid.humanoid_basic_sword_idle";
    }

    /** Maps any Zanpakutō technique, Quincy skill, or Shikai/Bankai release kind to its dedicated v7 IK clip. */
    public static String resolveSkillClip(String skillKind) {
        if (skillKind == null || skillKind.isEmpty()) return "";
        return switch (skillKind) {
            case "sealed_cut", "front_cut", "cane_draw", "brutal_cut" -> "animation.humanoid.skill_iaijutsu_draw";
            case "flame_barrage", "flame_fan", "flame_dash", "sealed_sweep" -> "animation.humanoid.skill_flame_barrage_cast";
            case "flame_tornado", "jokaku", "minami", "steam_cut" -> "animation.humanoid.skill_flame_pillar_slam";
            case "higashi" -> "animation.humanoid.skill_higashi_concentrate";
            case "nake", "dissection", "final_stitch" -> "animation.humanoid.skill_benihime_crimson_arc";
            case "shield", "shibari", "hiasobi", "reconstruction", "restructure", "path", "byakurai", "six_rods", "senju_koten_taiho" -> "animation.humanoid.skill_benihime_reconstruct";
            case "ryusenka", "ice_dragon", "hydra_assault" -> "animation.humanoid.skill_hyorinmaru_ryusenka";
            case "crescent_chain", "sennen", "glacial_zone", "ice_eruption", "frost_armor", "wide_cut", "duel_control" -> "animation.humanoid.skill_hyorinmaru_glacial_cast";
            case "petal_cut", "petal_stream", "petal_convergence", "petal_guard", "five_cuts", "floral_garden", "senkei" -> "animation.humanoid.skill_senbon_conductor";
            case "hakuteiken" -> "animation.humanoid.skill_senbon_hakuteiken";
            case "heilig_nova", "blut_lanze", "sprenger" -> "animation.humanoid.skill_quincy_heilig_nova";
            case "seele_schneider" -> "animation.humanoid.skill_quincy_seele_slash";
            case "bankai_ryujin_jakka", "bankai_ryujin" -> "animation.humanoid.skill_bankai_release_ryujin";
            case "bankai_benihime" -> "animation.humanoid.skill_bankai_release_benihime";
            case "bankai_hyorinmaru" -> "animation.humanoid.skill_bankai_release_hyorinmaru";
            case "bankai_senbonzakura" -> "animation.humanoid.skill_bankai_release_senbon";
            case "bankai_quincy" -> "animation.humanoid.skill_bankai_release_quincy";
            case "shikai_release" -> "animation.humanoid.skill_shikai_release_generic";
            default -> "";
        };
    }

    public static ClipSelection resolve(State s) {
        if (s == null) return new ClipSelection("animation.humanoid.humanoid_idle", true, 4);

        // 1. Critical combat reactions (death, guard break, dodge)
        if (s.dying()) return new ClipSelection("animation.humanoid.death_collapse", false, 2);
        if (s.guardBroken()) return new ClipSelection("animation.humanoid.guard_break_stagger", true, 2);
        if (s.dodging()) return new ClipSelection("animation.humanoid.dodge_dash", false, 1);

        // 1.5 Active Shikai/Bankai Release & Technique Skill Animations (runs natively on Articulated v7!)
        String skillClip = resolveSkillClip(s.activeSkillKind());
        if (!skillClip.isEmpty()) {
            return new ClipSelection(skillClip, false, 2);
        }

        // 2. High-priority aerial/fluid states
        if (s.fallFlying()) return new ClipSelection("animation.humanoid.humanoid_elytra_glide", true, 5);
        if (s.swimming()) return new ClipSelection("animation.humanoid.humanoid_swim_loop", true, 5);
        if (s.inWater() && !s.onGround() && !s.airFlying()) {
            return new ClipSelection("animation.humanoid.humanoid_water_tread", true, 5);
        }

        // 3. Quincy bow & barrage animations
        if (s.quincyBarrageActive()) return new ClipSelection("animation.humanoid.quincy_barrage_cast", true, 2);
        if (s.usingItem() && (s.weapon() == WeaponKind.QUINCY_BOW || s.weapon() == WeaponKind.BOW)) {
            return new ClipSelection("animation.humanoid.quincy_bow_aim", true, 3);
        }
        if (s.bowJustReleased() && (s.weapon() == WeaponKind.QUINCY_BOW || s.weapon() == WeaponKind.BOW)) {
            return new ClipSelection("animation.humanoid.quincy_bow_release", false, 1);
        }

        // 4. Reiatsu charging stance (R)
        if (s.charging()) return new ClipSelection("animation.humanoid.katana_charge_stance", true, 3);

        // 5. Shinigami Yari dedicated 14-clip suite
        if (s.weapon() == WeaponKind.SHINIGAMI_YARI) {
            if (s.guardActive()) return new ClipSelection("animation.humanoid.spear_guard_idle", true, 2);
            if (s.swinging()) {
                int idx = Math.floorMod(s.comboStep(), YARI_COMBOS.length);
                return new ClipSelection(YARI_COMBOS[idx], false, 1);
            }
            if (s.hurt()) return new ClipSelection("animation.humanoid.hurt_recoil", false, 1);
            if (s.airFlying()) {
                return s.sprinting() && s.moving()
                        ? new ClipSelection("animation.humanoid.air_sprint", true, 4)
                        : new ClipSelection("animation.humanoid.air_hover_idle", true, 5);
            }
            if (!s.onGround()) {
                return s.verticalVel() > 0.08
                        ? new ClipSelection("animation.humanoid.spear_jump_start", false, 2)
                        : new ClipSelection("animation.humanoid.spear_fall_loop", true, 4);
            }
            if (s.justLanded() && !s.sprinting() && !s.moving()) {
                return new ClipSelection("animation.humanoid.spear_land", false, 2);
            }
            if (s.sprinting() && s.moving()) return new ClipSelection("animation.humanoid.spear_run_loop", true, 4);
            if (s.moving()) return new ClipSelection("animation.humanoid.spear_walk_loop", true, 4);
            return new ClipSelection("animation.humanoid.spear_guard_idle", true, 5);
        }

        // 6. Active guard (X) on Katana / Sword / Bare hands — stays seamlessly on v7!
        if (s.guardActive()) {
            return new ClipSelection("animation.humanoid.katana_guard_idle", true, 2);
        }

        // 7. Consumables & active attacks / tool swings
        if (s.usingItem()) {
            if (s.drinking()) return new ClipSelection("animation.humanoid.humanoid_drink_potion", true, 3);
            if (s.eating()) return new ClipSelection("animation.humanoid.humanoid_eat", true, 3);
            if (s.weapon() == WeaponKind.TRIDENT) return new ClipSelection("animation.humanoid.humanoid_basic_trident_throw", false, 2);
        }
        if (s.swinging()) {
            if (s.dualWield()) {
                int idx = Math.floorMod(s.comboStep(), DUAL_WIELD_COMBOS.length);
                return new ClipSelection(DUAL_WIELD_COMBOS[idx], false, 1);
            }
            return switch (s.weapon()) {
                case SWORD -> new ClipSelection(resolveSwordAttackClip(s.zanpakutoId(), s.comboStep()), false, 1);
                case TRIDENT -> new ClipSelection("animation.humanoid.humanoid_basic_trident_throw", false, 1);
                case PICKAXE -> new ClipSelection("animation.humanoid.humanoid_mine_pickaxe", false, 2);
                case AXE -> new ClipSelection("animation.humanoid.humanoid_chop_axe", false, 2);
                case SHOVEL -> new ClipSelection("animation.humanoid.humanoid_dig_shovel", false, 2);
                case HOE -> new ClipSelection("animation.humanoid.humanoid_till_hoe", false, 2);
                default -> new ClipSelection("animation.humanoid.humanoid_punch_bare", false, 2);
            };
        }

        // 8. Hurt recoil (when not swinging/blocking)
        if (s.hurt()) return new ClipSelection("animation.humanoid.hurt_recoil", false, 1);

        // 9. Spiritual / Vollständig Air Flight
        if (s.airFlying() || (s.vollstandigActive() && !s.onGround())) {
            if (s.sprinting() && s.moving()) return new ClipSelection("animation.humanoid.air_sprint", true, 4);
            if (s.verticalVel() < -0.15) return new ClipSelection("animation.humanoid.air_descend", true, 4);
            if (s.vollstandigActive()) return new ClipSelection("animation.humanoid.quincy_vollstandig_hover", true, 5);
            return new ClipSelection("animation.humanoid.air_hover_idle", true, 5);
        }

        // 10. Ground & Jump Locomotion (smooth crossfades, no sprint-hop stutter!)
        if (!s.onGround()) {
            return s.verticalVel() > 0.08
                    ? new ClipSelection("animation.humanoid.humanoid_jump_start", false, 2)
                    : new ClipSelection("animation.humanoid.humanoid_fall_loop", true, 4);
        }
        if (s.justLanded() && !s.sprinting() && !s.moving()) {
            return new ClipSelection("animation.humanoid.humanoid_land", false, 2);
        }
        if (s.crouching()) {
            return s.moving()
                    ? new ClipSelection("animation.humanoid.humanoid_crouch_walk", true, 4)
                    : new ClipSelection("animation.humanoid.humanoid_crouch_idle", true, 4);
        }
        if (s.sprinting() && s.moving()) return new ClipSelection("animation.humanoid.humanoid_run_loop", true, 4);
        if (s.moving()) return new ClipSelection("animation.humanoid.humanoid_walk_loop", true, 4);

        // 11. Idle stances tailored by held item & individual Zanpakutō identity
        if (s.dualWield()) return new ClipSelection("animation.humanoid.dual_wield_idle", true, 5);
        return switch (s.weapon()) {
            case SWORD -> new ClipSelection(resolveSwordIdleClip(s.zanpakutoId()), true, 5);
            case QUINCY_BOW -> new ClipSelection("animation.humanoid.quincy_bow_idle", true, 5);
            case TRIDENT -> new ClipSelection("animation.humanoid.humanoid_basic_trident_idle", true, 5);
            case NONE -> new ClipSelection("animation.humanoid.humanoid_idle", true, 5);
            default -> new ClipSelection("animation.humanoid.humanoid_hold_item", true, 5);
        };
    }
}
