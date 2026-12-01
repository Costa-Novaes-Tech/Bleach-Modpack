package com.bleachmod.common;

import com.bleachmod.client.gui.ShaderProfileService;
import com.bleachmod.client.gui.layout.GuiLayoutParser;
import com.bleachmod.common.data.GuardData;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Dependency-free regression checks for Onda 2B (Items 9, 10, 11). */
public final class Onda2bRegression {
    private Onda2bRegression() { }

    private static void yes(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void perfectParryWindowAndCounterContract() {
        GuardData guard = new GuardData();
        yes(guard.request(100L), "Guard should activate");
        // Tick 0 (same tick as raise): normal guard (preserves legacy GuardGameTests contract)
        yes(!guard.isPerfectParryWindow(100L), "Tick 0 must remain normal guard");
        // Ticks 1..6 after raise: active Perfect Parry window (300 ms)
        yes(guard.isPerfectParryWindow(101L), "Tick +1 must be inside parry window");
        yes(guard.isPerfectParryWindow(106L), "Tick +6 must be inside parry window");
        yes(!guard.isPerfectParryWindow(107L), "Tick +7 must be outside parry window");

        guard.absorb(30.0F);
        yes(Math.abs(guard.posture() - 70.0F) < 0.01F, "Posture should drop to 70");
        yes(guard.isPerfectParryWindow(103L), "Tick +3 should allow perfect parry");
        guard.onPerfectParry(103L);
        yes(Math.abs(guard.posture() - 85.0F) < 0.01F, "Perfect parry must restore +15 posture");
        yes(!guard.isPerfectParryWindow(104L), "Parry window must be consumed after triggering");
        yes(guard.hasParryCounter(133L), "Counter bonus must remain active for 30 ticks");
        yes(!guard.hasParryCounter(134L), "Counter bonus must expire after 30 ticks");
        yes(guard.consumeParryCounter(115L), "Counter bonus must be consumable once");
        yes(!guard.consumeParryCounter(116L), "Counter bonus must not trigger twice");
    }

    public static void combatInputBufferWindowAndConsumption() {
        CombatInputBuffer buf = new CombatInputBuffer();
        buf.queue(CombatInputBuffer.Action.TECHNIQUE_2, 1, -1, 1000L);
        yes(buf.hasPending(1100L), "Buffer must stay pending within 220 ms");
        yes(!buf.pollIfReady(false, 1100L).present(), "Must not fire while busy");
        CombatInputBuffer.Buffered polled = buf.pollIfReady(true, 1220L);
        yes(polled.present(), "Must fire on boundary tick 220 ms");
        yes(polled.action() == CombatInputBuffer.Action.TECHNIQUE_2, "Action mismatch");
        yes(polled.forward() == 1 && polled.left() == -1, "Direction mismatch");
        yes(!buf.hasPending(1220L), "Buffer must clear after poll");

        buf.queue(CombatInputBuffer.Action.DODGE, 0, 1, 2000L);
        yes(!buf.pollIfReady(true, 2221L).present(), "Buffer must expire past 220 ms");
    }

    public static void shaderProfileAndGraphicsMenuLayout() {
        try {
            Path tmpDir = Files.createTempDirectory("bleach_shader_cfg_test");
            Path cfg = tmpDir.resolve("BleachPrototype-G2.5.txt");
            try {
                Properties props = ShaderProfileService.load(cfg);
                yes(ShaderProfileService.Preset.LIGHT.displayName.equals(ShaderProfileService.detectPresetLabel(props)),
                        "Default preset should detect as LIGHT");

                ShaderProfileService.applyPreset(props, ShaderProfileService.Preset.BALANCED);
                yes(ShaderProfileService.Preset.BALANCED.displayName.equals(ShaderProfileService.detectPresetLabel(props)),
                        "Preset should detect as BALANCED");
                yes(ShaderProfileService.getBool(props, "BLEACH_BLOOM", false), "BALANCED enables bloom");
                yes(ShaderProfileService.save(cfg, props), "Save should succeed");

                Properties reloaded = ShaderProfileService.load(cfg);
                yes("1024".equals(reloaded.getProperty("shadowMapResolution")), "Shadow resolution persisted");
                yes("0.45".equals(reloaded.getProperty("BLEACH_BLOOM_STRENGTH")), "Bloom strength persisted");

                ShaderProfileService.toggleBool(reloaded, "BLEACH_BLOOM", true);
                yes(!ShaderProfileService.getBool(reloaded, "BLEACH_BLOOM", true), "Bloom toggle off");
                yes("0.00".equals(reloaded.getProperty("BLEACH_BLOOM_STRENGTH")), "Bloom strength cleared");
                yes("Personalizado".equals(ShaderProfileService.detectPresetLabel(reloaded)), "Custom preset label");
            } finally {
                Files.deleteIfExists(cfg);
                Files.deleteIfExists(tmpDir);
            }

            // Verify graphics_menu.json parses cleanly through GuiLayoutParser
            Path layoutFile = Path.of("src/main/resources/assets/bleachmod/gui_layouts/graphics_menu.json");
            if (Files.isRegularFile(layoutFile)) {
                var layout = GuiLayoutParser.parse("graphics_menu", Files.readString(layoutFile));
                yes(layout != null && !layout.elements().isEmpty(), "graphics_menu.json must parse with elements");
            }
        } catch (Exception e) {
            throw new AssertionError("ShaderProfile/Layout test failed: " + e.getMessage(), e);
        }
    }

    public static void vfxBurstPacketValidationBounds() {
        VfxBurstS2C ok = new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST, ReiatsuVfxPalette.Palette.RYUJIN_SOLAR,
                new Vec3(1.0, 64.0, -3.0), 4.2F, 1.3F);
        yes(ok.valid(), "Valid VFX burst rejected");
        yes(!new VfxBurstS2C(0, 0, 0, 0, 0, 99.0F, 1.0F).valid(), "Oversized radius accepted");
        yes(!new VfxBurstS2C(0, 0, Double.NaN, 0, 0, 2.0F, 1.0F).valid(), "NaN coord accepted");
    }
}
