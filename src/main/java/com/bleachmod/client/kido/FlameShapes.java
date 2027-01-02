package com.bleachmod.client.kido;

import com.bleachmod.client.light.OwnLight;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.*;

/** Who stands in the fire of Ryujin Jakka or before it, on this frame: a dark shape with a thread of fire around it, drawn by {@code flame_shape}. Never whoever the picture is seen through. */
final class FlameShapes {
    private static final int MOST = 6; private static final double FAR = 56; private record Shape(double x, double y, double z, double wide, double tall, double dark, double thread, double far) { }
    private static final List<Shape> ALL = new ArrayList<>();
    private FlameShapes() { }
    static boolean none() { return ALL.isEmpty() || FlameMaterial.shape == null || FlameMaterial.plain(); }
    static void gather(Minecraft mc, double now, float partial, Vec3 cam) {
        ALL.clear(); int eyes = FlameArts.eyes(mc); var seen = new HashSet<Integer>(); for (var t : FlameArts.TURNING.values()) { double[] at = t.was[Math.floorMod(t.ticks - 1, t.was.length)]; for (var who : mc.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at[0] - 11, at[1] - 3, at[2] - 11, at[0] + 11, at[1] + 11, at[2] + 11))) seen.add(who.getId()); } FlameFan.near(mc, seen); FlameLance.near(seen); seen.addAll(FlameBody.all()); seen.addAll(FlameBlade.all()); seen.remove(eyes);
        for (int id : seen) {
            if (!(mc.level.getEntity(id) instanceof LivingEntity who) || who.isInvisible() || who.isSpectator()) continue; double x = Mth.lerp(partial, who.xo, who.getX()) - cam.x, y = Mth.lerp(partial, who.yo, who.getY()) - cam.y, z = Mth.lerp(partial, who.zo, who.getZ()) - cam.z, far = Math.sqrt(x * x + y * y + z * z); if (far > FAR) continue;
            double burns = FlameBody.burns(id, now), ring = FlameBody.ring(who, now), owner = Math.max(FlameBlade.stands(id, now), FlameArts.stands(id, now)), dark = Math.max(Math.max(.80 * burns, .84 * ring), .86 * owner), thread = Math.max(Math.max(burns, ring), owner) * (1 - less(far)); if (dark < .02) continue;
            ALL.add(new Shape(x, y, z, who.getBbWidth() * .5 + .85, who.getBbHeight() + .55, dark, thread, far));
        }
        ALL.sort(Comparator.comparingDouble(Shape::far)); if (ALL.size() > MOST) ALL.subList(MOST, ALL.size()).clear();
    }
    private static double less(double far) { return .6 * com.bleachmod.common.visual.TaimatsuPath.smooth((far - 24) / (FAR - 24)); }
    /** After the light of our own. {@code depth}: the copy that was made before it. */
    static void render(int depth, Matrix4f back, float tan, double now) {
        int own = OwnLight.own(); if (none() || own <= 0) return; var with = FlameMaterial.shape; with.setSampler("Depth", depth); with.setSampler("Own", own); with.setSampler("Veins", FlameMaterial.veins()); with.safeGetUniform("Back").set(back); with.safeGetUniform("Time").set((float) (now % 24000)); with.safeGetUniform("Thread").set(.030F * tan); with.safeGetUniform("Many").set(ALL.size());
        for (int i = 0; i < MOST; i++) { var s = i < ALL.size() ? ALL.get(i) : null; with.safeGetUniform("Who" + i).set(s == null ? 0F : (float) s.x, s == null ? 0F : (float) s.y, s == null ? 0F : (float) s.z, s == null ? 0F : (float) s.wide); with.safeGetUniform("How" + i).set(s == null ? 0F : (float) s.tall, s == null ? 0F : (float) s.dark, s == null ? 0F : (float) s.thread, 0F); }
        OwnLight.sheet(with, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
    }
}
