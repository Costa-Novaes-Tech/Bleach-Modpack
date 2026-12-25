package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutRenderer;
import com.bleachmod.client.hud.posture.CombatBarHud;
import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Draws the status panel in the upper-left corner: life, Reiatsu and stamina, with the
 * transformation inside the orb. Vanilla hearts are hidden by VanillaHealthHider once a
 * character exists, so this HUD owns the player's HP visualization.
 */
public final class ReiatsuHud {
    private static float shownCharge;
    private static long previousRender;

    /** Box of the orb in the art of the panel. */
    private static final int ORB_X = 42, ORB_Y = 32, ORB = 52;
    private static final ResourceLocation RELEASE = Reference.id("textures/gui/hud/status_release.png"),
            ORB_RELEASE = Reference.id("textures/gui/hud/status_orb_release.png"),
            ORB_CHARGE = Reference.id("textures/gui/hud/status_orb_charge.png"),
            ORB_GLASS = Reference.id("textures/gui/hud/status_orb_glass.png");

    private ReiatsuHud() {
    }

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        PlayerCapability.get(mc.player).ifPresent(data -> {
            if (!data.isDataLoaded() || !data.getStatus().hasCreatedCharacter()) {
                return;
            }
            renderPanel(mc, graphics, screenWidth, screenHeight, data);
            GuardVisuals.hud(graphics, screenWidth, screenHeight, data);
        });
    };

    private static void renderPanel(Minecraft mc, GuiGraphics g,
                                    int screenWidth, int screenHeight, PlayerData data) {
        // Positions, sizes and colors live in assets/bleachmod/gui_layouts/hud_status.json;
        // this method only supplies the live values.
        var layout = StatusPanel.layout();
        if (layout == null) return;
        var resources = data.getResources();
        float charge = computeTransformRatio(data);
        LayoutContext context = new LayoutContext()
                .value("health", computeHealthRatio(mc, data))
                .value("reiatsu", resources.getCurrentReiatsu() / Math.max(1f, resources.getMaxReiatsu()))
                .value("stamina", resources.getStamina() / Math.max(1f, resources.getMaxStamina()))
                .flag("stamina_exhausted", resources.isStaminaExhausted())
                .painter("orb", (graphics, w, h) -> orb(graphics, charge, CombatBarHud.releaseColor(data)));
        LayoutRenderer.render(g, mc.font, layout, context, screenWidth, screenHeight, null);
    }

    /**
     * The orb of the panel: in a release it is full and, with its flames, takes the colour of the form;
     * a transformation being charged rises inside it.
     */
    private static void orb(GuiGraphics g, float charge, int release) {
        RenderSystem.enableBlend();
        if (release != 0) {
            g.setColor((release >> 16 & 255) / 255F, (release >> 8 & 255) / 255F, (release & 255) / 255F, 1);
            g.blit(RELEASE, 0, 0, 0, 0, 112, 118, 112, 118);
            g.blit(ORB_RELEASE, ORB_X, ORB_Y, 0, 0, ORB, ORB, ORB, ORB);
            g.setColor(1, 1, 1, 1);
        }
        if (charge > 0) {
            boolean still = charge >= 1 || ClientVisualConfig.REDUCE_MOTION.get();
            double time = System.currentTimeMillis() % 100_000L / 160.0;
            for (int x = 0; x < ORB; x += 4) {
                int top = Math.round(ORB * (1 - charge) + (still ? 0 : (float) Math.sin(time + x * .28) * 2));
                top = Math.max(0, Math.min(ORB, top));
                if (top < ORB) g.blit(ORB_CHARGE, ORB_X + x, ORB_Y + top, x, top, 4, ORB - top, ORB, ORB);
            }
        }
        if (release != 0 || charge > 0) g.blit(ORB_GLASS, ORB_X, ORB_Y, 0, 0, ORB, ORB, ORB, ORB);
    }

    private static float computeHealthRatio(Minecraft mc, PlayerData data) {
        float max = computeMaxHealth(mc, data);
        if (max <= 0f) return 0f;
        return Math.max(0f, Math.min(1f, mc.player.getHealth() / max));
    }

    private static float computeMaxHealth(Minecraft mc, PlayerData data) {
        // Client-side: vanilla max HP plus the vitality bonus our server transient modifier adds.
        // The transient modifier is applied server-side only; mirror it locally so the bar matches
        // the real server HP.
        float base = (float) mc.player.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        int vitalityRank = Math.max(0, data.getAttributes().level(AttributeData.VITALITY));
        return base + vitalityRank * CombatBalance.HEALTH_PER_VITALITY_RANK;
    }

    private static float computeTransformRatio(PlayerData data) {
        int target = data.getResources().getActionCharge();
        if (data.getStatus().isActionCharging()) {
            long now = System.nanoTime();
            float seconds = previousRender == 0L ? 0f : Math.min(.1f, (now - previousRender) / 1_000_000_000f);
            previousRender = now;
            shownCharge += (target - shownCharge) * Math.min(1f, seconds * 18f);
        } else {
            shownCharge = target;
            previousRender = 0L;
        }
        return Math.max(0f, Math.min(1f, shownCharge / 100f));
    }
}
