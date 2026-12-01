package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quincy.QuincyBowItem;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Third-person RPG Bow / Quincy Spirit Bow ADS Aim Reticle + Charge Ring.
 * Renders a crisp shader-proof 2D crosshair & dynamic charge arc whenever drawing a bow
 * in 3rd-person free camera so the player always has exact aiming reference!
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class QuincyAimHud {
    private QuincyAimHud() { }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        if (mc.options.getCameraType() == CameraType.FIRST_PERSON) return;

        ItemStack held = mc.player.getMainHandItem();
        boolean isQuincyBow = held.getItem() instanceof QuincyBowItem;
        boolean isBow = isQuincyBow || held.getItem() instanceof BowItem;
        if (!isBow) return;

        boolean drawing = mc.player.isUsingItem() && !mc.player.getUseItem().isEmpty()
                && mc.player.getUseItem().getItem() == held.getItem();
        float charge = 0.0F;
        if (drawing) {
            int used = held.getUseDuration() - mc.player.getUseItemRemainingTicks();
            float fullTicks = isQuincyBow ? Math.max(1.0F, QuincyBowItem.chargeTicks(mc.player)) : 20.0F;
            charge = Mth.clamp(used / fullTicks, 0.0F, 1.0F);
        }

        boolean crimson = isQuincyBow && PlayerCapability.get(mc.player).map(d -> d.getQuincy().isCrimsonKit()).orElse(false);
        float cr = crimson ? 1.0F : (isQuincyBow ? 0.35F : 0.95F);
        float cg = crimson ? 0.28F : (isQuincyBow ? 0.88F : 0.95F);
        float cb = crimson ? 0.36F : (isQuincyBow ? 1.0F : 0.95F);

        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int cy = mc.getWindow().getGuiScaledHeight() / 2;
        Matrix4f mat = event.getGuiGraphics().pose().last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        // Dark contrast halo + bright precision center dot (always readable against bright sky!)
        drawRect(mat, cx - 2.0F, cy - 2.0F, cx + 2.0F, cy + 2.0F, 0.02F, 0.03F, 0.06F, drawing ? 0.72F : 0.48F);
        drawRect(mat, cx - 1.0F, cy - 1.0F, cx + 1.0F, cy + 1.0F, 1.0F, 1.0F, 1.0F, drawing ? 1.0F : 0.72F);

        if (!drawing) {
            // Clean subtle 4-way ready reticle while bow is equipped in 3rd-person
            drawRect(mat, cx - 7.5F, cy - 1.0F, cx - 3.5F, cy + 1.0F, cr, cg, cb, 0.65F);
            drawRect(mat, cx + 3.5F, cy - 1.0F, cx + 7.5F, cy + 1.0F, cr, cg, cb, 0.65F);
            drawRect(mat, cx - 1.0F, cy - 7.5F, cx + 1.0F, cy - 3.5F, cr, cg, cb, 0.55F);
            drawRect(mat, cx - 1.0F, cy + 3.5F, cx + 1.0F, cy + 7.5F, cr, cg, cb, 0.55F);
            RenderSystem.disableBlend();
            return;
        }

        // Dynamic contracting ADS crosshair arms with dark outline (tighten as bow charges 0% -> 100%)
        float gap = Mth.lerp(charge, 11.0F, 4.5F);
        float len = Mth.lerp(charge, 6.5F, 8.5F);
        boolean full = charge >= 0.98F;
        float ar = full ? 1.0F : cr;
        float ag = full ? (crimson ? 0.85F : 0.98F) : cg;
        float ab = full ? (crimson ? 0.35F : 1.0F) : cb;

        // Dark 1px outline behind crosshair ticks for daylight legibility
        drawRect(mat, cx - gap - len - 1, cy - 1.75F, cx - gap + 1, cy + 1.75F, 0.02F, 0.03F, 0.06F, 0.65F);
        drawRect(mat, cx + gap - 1, cy - 1.75F, cx + gap + len + 1, cy + 1.75F, 0.02F, 0.03F, 0.06F, 0.65F);
        drawRect(mat, cx - 1.75F, cy - gap - len - 1, cx + 1.75F, cy - gap + 1, 0.02F, 0.03F, 0.06F, 0.65F);
        drawRect(mat, cx - 1.75F, cy + gap - 1, cx + 1.75F, cy + gap + len + 1, 0.02F, 0.03F, 0.06F, 0.65F);

        // 4 glowing crosshair ticks
        drawRect(mat, cx - gap - len, cy - 1.0F, cx - gap, cy + 1.0F, ar, ag, ab, 0.96F);
        drawRect(mat, cx + gap, cy - 1.0F, cx + gap + len, cy + 1.0F, ar, ag, ab, 0.96F);
        drawRect(mat, cx - 1.0F, cy - gap - len, cx + 1.0F, cy - gap, ar, ag, ab, 0.96F);
        drawRect(mat, cx - 1.0F, cy + gap, cx + 1.0F, cy + gap + len, ar, ag, ab, 0.96F);

        // Charge arc ring around crosshair (24 segments)
        float radius = 14.0F;
        int totalSegs = 24;
        int litSegs = Math.round(totalSegs * charge);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < totalSegs; i++) {
            float a0 = (float) (-Math.PI / 2.0 + (i / (float) totalSegs) * Math.PI * 2.0);
            float a1 = (float) (-Math.PI / 2.0 + ((i + 0.85F) / (float) totalSegs) * Math.PI * 2.0);
            float rIn = radius - 1.1F;
            float rOut = radius + 0.9F;
            boolean lit = i < litSegs;
            float rr = lit ? ar : 0.12F;
            float gg = lit ? ag : 0.14F;
            float bb = lit ? ab : 0.18F;
            float aa = lit ? 0.90F : 0.35F;

            float x0i = cx + Mth.cos(a0) * rIn, y0i = cy + Mth.sin(a0) * rIn;
            float x0o = cx + Mth.cos(a0) * rOut, y0o = cy + Mth.sin(a0) * rOut;
            float x1o = cx + Mth.cos(a1) * rOut, y1o = cy + Mth.sin(a1) * rOut;
            float x1i = cx + Mth.cos(a1) * rIn, y1i = cy + Mth.sin(a1) * rIn;

            buf.vertex(mat, x0i, y0i, 0).color(rr, gg, bb, aa).endVertex();
            buf.vertex(mat, x0o, y0o, 0).color(rr, gg, bb, aa).endVertex();
            buf.vertex(mat, x1o, y1o, 0).color(rr, gg, bb, aa).endVertex();
            buf.vertex(mat, x1i, y1i, 0).color(rr, gg, bb, aa).endVertex();
        }
        BufferUploader.drawWithShader(buf.end());
        RenderSystem.disableBlend();
    }

    private static void drawRect(Matrix4f mat, float x0, float y0, float x1, float y1,
                                 float r, float g, float b, float a) {
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(mat, x0, y1, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x1, y1, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x1, y0, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, x0, y0, 0).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(buf.end());
    }
}
