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
    /** Side of an emblem in the art of the panel, and how long it takes to settle after a release. */
    private static final int EMBLEM = 38, EMBLEM_MS = 320;

    private static final int SEALED_CORE = 0x74818F;

    private static float shownCharge;
    private static ReleaseMark shownRelease;
    private static long releasedAt;
    private static long previousRender;

    /** Box of the orb in the art of the panel. */
    private static final int ORB_X = 42, ORB_Y = 32, ORB = 52;
    private static final ResourceLocation RELEASE = Reference.id("textures/gui/hud/status_release.png"),
            CROWN = Reference.id("textures/gui/hud/status_crown.png"),
            SEALED = Reference.id("textures/gui/hud/status_sealed.png"),
            ORB_RELEASE = Reference.id("textures/gui/hud/status_orb_mark.png"),
            ORB_RING = Reference.id("textures/gui/hud/status_orb_ring.png"),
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
                .painter("orb", (graphics, w, h) -> orb(graphics, charge, CombatBarHud.release(data), CombatBarHud.restingEmblem(data)));
        LayoutRenderer.render(g, mc.font, layout, context, screenWidth, screenHeight, null);
    }

    /**
     * The orb of the panel: in a release it is full, with the colours and the emblem of the Zanpakuto and form;
     * a transformation being charged rises inside it. Sealed, all of it is steel; a Quincy has no seal and keeps the panel's blue.
     */
    private static void orb(GuiGraphics g, float charge, ReleaseMark release, ResourceLocation resting) {
        if (release != shownRelease) {
            shownRelease = release;
            releasedAt = System.currentTimeMillis();
        }
        RenderSystem.enableBlend();
        if (release != null) {
            if (release.second() != 0) tinted(g, CROWN, release.second(), 0, 0, 112, 118);
            tinted(g, RELEASE, release.color(), 0, 0, 112, 118);
            tinted(g, ORB_RELEASE, release.color(), ORB_X, ORB_Y, ORB, ORB);
        } else if (resting != null) {
            if (resting != ReleaseMark.QUINCY) {
                g.blit(SEALED, 0, 0, 0, 0, 112, 118, 112, 118);
                tinted(g, ORB_RELEASE, SEALED_CORE, ORB_X, ORB_Y, ORB, ORB);
            }
            g.blit(resting, ORB_X + (ORB - EMBLEM) / 2, ORB_Y + (ORB - EMBLEM) / 2, 0, 0, EMBLEM, EMBLEM, EMBLEM, EMBLEM);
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
        if (release != null && release.second() != 0) tinted(g, ORB_RING, release.second(), ORB_X, ORB_Y, ORB, ORB);
        else if (release != null || charge > 0) g.blit(ORB_GLASS, ORB_X, ORB_Y, 0, 0, ORB, ORB, ORB, ORB);
        if (release != null) emblem(g, release);
    }

    /** It lands in the orb when the release starts. */
    private static void emblem(GuiGraphics g, ReleaseMark release) {
        float in = ClientVisualConfig.REDUCE_MOTION.get() ? 1 : Math.min(1F, (System.currentTimeMillis() - releasedAt) / (float) EMBLEM_MS);
        float scale = 1 + (1 - in) * (1 - in) * .5F;
        g.pose().pushPose();
        g.pose().translate(ORB_X + ORB / 2F, ORB_Y + ORB / 2F, 0);
        g.pose().scale(scale, scale, 1);
        g.setColor(1, 1, 1, in);
        g.blit(release.emblem(), -EMBLEM / 2, -EMBLEM / 2, 0, 0, EMBLEM, EMBLEM, EMBLEM, EMBLEM);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    private static void tinted(GuiGraphics g, ResourceLocation texture, int color, int x, int y, int w, int h) {
        g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
        g.blit(texture, x, y, 0, 0, w, h, w, h);
        g.setColor(1, 1, 1, 1);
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
