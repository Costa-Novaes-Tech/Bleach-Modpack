package com.bleachmod.client.spirit;

import com.bleachmod.entity.ZanpakutoSpiritEntity.Stance;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.*;

/** The two spirits as the renderer moves them, without a client: bones, textures, cloth that stays outside, and time that does not depend on the frames. */
public final class SpiritModelRegression {
    private SpiritModelRegression() { }
    private record Actor(SpiritMotion motion, SpiritMotion.Frame frame) { }
    private record Box(String name, Matrix4f model, Matrix4f inverse, float[] c) { }
    /** Pixels something that hangs may sink into something solid. A sixteenth of a block each. */
    private static final float SKIN_DEEP = 1.3F;
    /** The shoulder of the samurai turns in its joint, which is inside the trunk: that much of its armor is always in there, and no more in any stance. */
    private static final float JOINT_DEEP = 2.8F;

    private static Actor actor(boolean doll) {
        var pieces = (doll ? SpiritGeometry.benihime() : SpiritGeometry.senbonzakura()).bakeRoot(); var frame = new SpiritMotion.Frame(); frame.seed = 3; return new Actor(doll ? new BenihimeMotion(pieces) : new SenbonzakuraMotion(pieces), frame);
    }
    private static void at(Actor a, double time, Stance stance, double since, double walked) { var f = a.frame; f.time = 1000 + time; f.pose = stance; f.poseTime = (float) (time - since); f.z = walked; f.yaw = 0; a.motion.update(f); }

    public static void bonesAndTexturesExist() {
        for (boolean doll : new boolean[]{false, true}) {
            var motion = actor(doll).motion; for (String bone : doll ? SpiritGeometry.BENIHIME : SpiritGeometry.SENBONZAKURA) check(motion.part(bone.substring(bone.indexOf('/') + 1)) != null, bone);
            for (String bone : doll ? List.of("lock_r_2", "lock_l_2", "cava_r", "cava_l", "loop_r", "ear_l", "skirt_2", "thread_5", "sword") : List.of("tail_3", "sode_r", "sode_l", "sash_r_1", "sash_l_1", "crest", "sword")) motion.part(bone);
            String name = doll ? "benihime" : "senbonzakura"; var sheet = read(name); check(sheet.getWidth() == 128 && sheet.getHeight() == 64, name + " sheet size");
        }
    }
    /** Only face, neck, arms and hands, as in the manga: nothing below the collar has the color of porcelain. */
    private static final Set<String> BARE = Set.of("head", "body", "face", "lid_r", "lid_l", "arm_r", "arm_l", "fore_r", "fore_l", "fingers_r", "fingers_l", "tips_r", "tips_l", "thumb_r", "thumb_l");
    /** White stitches and gold hems, not skin. */
    private static final Set<String> STITCHED = Set.of("skirt_0", "skirt_1", "skirt_2", "sword", "bow", "bow_r", "bow_l");
    public static void dollIsDressed() {
        var sheet = read("benihime"); var boxes = SpiritGeometry.benihimeBoxes(); int seen = 0;
        for (var bone : boxes.entrySet()) { var b = bone.getValue(); for (int o = 0; o < b.length; o += SpiritMesh.STRIDE) {
            // Everything of this box in the sheet, from its first to its last column and row.
            int u0 = Math.round(b[o + 6] * 128), u1 = Math.round(b[o + 11] * 128), v0 = Math.round(b[o + 12] * 64), v1 = Math.round(b[o + 14] * 64); boolean pale = false;
            for (int y = v0; y < v1; y++) for (int x = u0; x < u1; x++) { int p = sheet.getRGB(x, y); int r = p >> 16 & 255, g = p >> 8 & 255, bl = p & 255; pale |= p >>> 24 > 0 && r > 190 && g > 165 && bl > 145 && bl < r; }
            // The trunk is open only at the throat: its top, and the first two rows of its front.
            if (bone.getKey().equals("body")) for (int y = Math.round(b[o + 13] * 64) + 2; y < v1; y++) for (int x = u0; x < u1; x++) { int p = sheet.getRGB(x, y); check(p >>> 24 == 0 || (p >> 8 & 255) < 150 || (p & 255) < 145, "the robe is open at " + x + " " + y); }
            if (pale) { seen++; check(BARE.contains(bone.getKey()) || STITCHED.contains(bone.getKey()), "bare skin on " + bone.getKey()); }
        } }
        check(seen > 8, "face and hands not found"); check(boxes.keySet().stream().noneMatch(n -> n.startsWith("leg")), "she has no legs to show"); for (String covered : List.of("body", "cava_r", "cava_l", "skirt_0", "skirt_1", "skirt_2")) check(boxes.get(covered).length > 0, "no " + covered); check(boxes.keySet().stream().noneMatch(n -> n.startsWith("bag")), "a sleeve on her bare arms");
        var a = actor(true); for (var stance : Stance.values()) for (double t = 0; t < 60; t += 1) { at(a, t, stance, 0, 0); for (int i = 0; i < 2; i++) { String s = i == 0 ? "r" : "l"; check(a.motion.part("arm_" + s).visible && a.motion.part("fore_" + s).visible, "arm missing"); check(a.motion.elbow[i].distance(a.motion.shoulder[i]) < SpiritMotion.UPPER + .01F && a.motion.elbow[i].distance(a.motion.hand[i]) < SpiritMotion.LOWER + .01F, "arm longer than its bones"); } }
    }
    public static void nothingHangsThroughTheBody() {
        for (boolean doll : new boolean[]{false, true}) for (var stance : Stance.values()) for (boolean reduced : new boolean[]{false, true}) {
            var a = actor(doll); a.frame.reduced = reduced; boolean walking = stance == Stance.WALK || stance == Stance.GUARD; int n = 0; double walked = 0;
            for (double t = 0; t < 130; t += .5) {
                var now = t < 20 ? Stance.IDLE : stance; double since = t < 20 ? 0 : 20; if (stance.ticks > 0 && t >= 20 + stance.ticks) { now = stance.next(); since = 20 + stance.ticks; } if (walking && t > 40 && t < 100) walked += .035;
                at(a, t, now, since, walked); if (n++ % 2 == 0) cross(a, doll, stance + (reduced ? " reduced" : "") + " at " + t);
            }
        }
    }
    private static void cross(Actor a, boolean doll, String when) {
        var solid = new ArrayList<Box>(); for (String name : doll ? List.of("body", "head", "back_0", "back_1", "lock_r_0", "lock_r_1", "lock_r_2", "lock_l_0", "lock_l_1", "lock_l_2", "skirt_0", "arm_r", "arm_l", "fore_r", "fore_l") : List.of("body", "head", "hips", "leg_r", "leg_l", "arm_r", "arm_l", "fore_r", "fore_l")) solid.addAll(boxes(a.motion.part(name), name, doll));
        for (String name : doll ? List.of("back_0", "back_1", "back_2", "lock_r_0", "lock_r_1", "lock_r_2", "lock_l_0", "lock_l_1", "lock_l_2", "arm_r", "arm_l", "fore_r", "fore_l") : List.of("tail_0", "tail_1", "tail_2", "tail_3", "lock_r_0", "lock_r_1", "lock_r_2", "lock_l_0", "lock_l_1", "lock_l_2", "ribbon_r_0", "ribbon_r_1", "ribbon_l_0", "ribbon_l_1", "sash_r_0", "sash_r_1", "sash_l_0", "sash_l_1", "sode_r", "sode_l"))
            for (var box : boxes(a.motion.part(name), name, doll)) for (int i = 0; i <= 2; i++) for (int j = 0; j <= 4; j++) for (int k = 0; k <= 2; k++) {
                var c = box.c; var p = box.model.transformPosition(new Vector3f(c[0] + (c[3] - c[0]) * i / 2, c[1] + (c[4] - c[1]) * j / 4, c[2] + (c[5] - c[2]) * k / 2).div(16));
                for (var s : solid) {
                    // Where it is sewn: the roots of the hair. Hair is measured against what is solid, bare arms against all but their own shoulder and elbow.
                    boolean arm = name.startsWith("arm_") || name.startsWith("fore_"), hair = s.name.startsWith("lock_") || s.name.startsWith("back_"), limb = s.name.startsWith("arm_") || s.name.startsWith("fore_"); if (!arm && hair || arm && limb && s.name.charAt(s.name.indexOf('_') + 1) == name.charAt(name.length() - 1) || name.startsWith("arm_") && s.name.startsWith("body/cava_" + name.charAt(4))) continue;
                    if (name.equals("tail_0") && s.name.contains("knot") || name.equals("back_0") && s.name.startsWith("head")) continue;
                    // The shoulder plates are worn by their own arm.
                    if (name.startsWith("sode") && (s.name.startsWith("arm_" + name.charAt(5)) || s.name.startsWith("fore_" + name.charAt(5)))) continue;
                    var q = s.inverse.transformPosition(new Vector3f(p)).mul(16); float deep = Math.min(Math.min(Math.min(q.x - s.c[0], s.c[3] - q.x), Math.min(q.y - s.c[1], s.c[4] - q.y)), Math.min(q.z - s.c[2], s.c[5] - q.z));
                    check(deep < (name.startsWith("sode") && s.name.startsWith("body") ? JOINT_DEEP : SKIN_DEEP), name + " is " + deep + " px inside " + s.name + ", " + when);
                }
            }
    }
    private static final Map<String, float[]> DOLL = SpiritGeometry.benihimeBoxes(), SAMURAI = SpiritGeometry.senbonzakuraBoxes();
    private static List<Box> boxes(ModelPart part, String name, boolean doll) { return boxes(part, name, doll, List.of("bow", "star")); }
    /** With the size that is drawn: a model part only keeps the whole pixels its texture was laid out for. */
    private static List<Box> boxes(ModelPart part, String name, boolean doll, List<String> but) {
        var all = new ArrayList<Box>(); part.visit(new PoseStack(), (pose, path, i, c) -> {
            if (but.stream().anyMatch(path::contains)) return; String whole = name + path, bone = whole.substring(whole.lastIndexOf('/') + 1); var b = (doll ? DOLL : SAMURAI).get(bone); int o = i * SpiritMesh.STRIDE; if (b[o + 16] > 1) return; // only the far body, or the mirror
            var m = new Matrix4f(pose.pose()); all.add(new Box(whole + "#" + i, m, new Matrix4f(m).invert(), Arrays.copyOfRange(b, o, o + 6)));
        }); return all;
    }
    /** Two sides in the same plane, one over the other, flicker in stripes. Looked for in every stance, where neither is covered by something else. Not in the thread: its pieces are one color. */
    public static void noTwoSidesShareAPlane() {
        for (boolean doll : new boolean[]{false, true}) for (var stance : Stance.values()) {
            var a = actor(doll); for (double t = 0; t < 60; t += .5) { at(a, t, t < 10 ? Stance.IDLE : stance, t < 10 ? 0 : 10, stance == Stance.WALK ? t * .035 : 0); if (t % 5 == 0) flat(boxes(a.motion.part(""), "", doll, List.of("thread")), (doll ? "benihime " : "senbonzakura ") + stance + " at " + t); }
        }
    }
    private static void flat(List<Box> all, String when) {
        for (var a : all) for (int side = 0; side < 6; side++) {
            int axis = side % 3, u = (axis + 1) % 3, v = (axis + 2) % 3; float way = side < 3 ? -1 : 1, plane = a.c[side]; var normal = a.model.transformDirection(new Vector3f().setComponent(axis, way));
            for (var b : all) {
                if (a == b) continue; var n = b.inverse.transformDirection(new Vector3f(normal)); int on = n.maxComponent(); if (Math.abs(n.get(on)) < .99999F) continue; float level = b.c[n.get(on) > 0 ? on + 3 : on];
                // A point of this side that is on the side of the other one as well, and in the open.
                for (int i = 1; i < 8; i++) for (int k = 1; k < 8; k++) {
                    var at = new Vector3f().setComponent(axis, plane).setComponent(u, a.c[u] + (a.c[u + 3] - a.c[u]) * i / 8).setComponent(v, a.c[v] + (a.c[v + 3] - a.c[v]) * k / 8); var p = a.model.transformPosition(new Vector3f(at).div(16)); var q = b.inverse.transformPosition(new Vector3f(p)).mul(16);
                    if (Math.abs(q.get(on) - level) > .02F || !inside(b, q, on)) continue; var out = new Vector3f(normal).mul(.03F / 16).add(p); if (all.stream().noneMatch(s -> inside(s, s.inverse.transformPosition(new Vector3f(out)).mul(16), -1))) throw new AssertionError(a.name + " and " + b.name + " share a side, " + when);
                }
            }
        }
    }
    private static boolean inside(Box box, Vector3f p, int but) { for (int i = 0; i < 3; i++) if (i != but && (p.get(i) < box.c[i] || p.get(i) > box.c[i + 3])) return false; return true; }
    /** The fast drawing puts every vertex where the model parts would. */
    public static void meshDrawsWhatThePartsWouldDraw() {
        for (boolean doll : new boolean[]{false, true}) {
            var a = actor(doll); for (double t = 0; t < 50; t += .5) at(a, t, t < 20 ? Stance.GUARD : Stance.ATTACK, t < 20 ? 0 : 20, 0); var pieces = a.motion.part("");
            var slow = new Drawn(); pieces.render(new PoseStack(), slow, 7, 9); var fast = new Drawn(); (doll ? SpiritGeometry.benihimeMesh(pieces) : SpiritGeometry.senbonzakuraMesh(pieces)).render(new PoseStack(), fast, 7, 9, false, false, false);
            var left = sorted(slow.vertices); var right = sorted(fast.vertices); check(left.size() == right.size() && left.size() > 1500, "vertex count " + left.size() + " " + right.size());
            for (int i = 0; i < left.size(); i++) for (int k = 0; k < 8; k++) check(Math.abs(left.get(i)[k] - right.get(i)[k]) < 2e-3F, "vertex " + i + " value " + k + ": " + left.get(i)[k] + " " + right.get(i)[k]);
            // Seen from three blocks away: about half of it, and every side that looks at the camera.
            var far = new PoseStack(); far.translate(.3, -1, -3); var whole = new Drawn(); pieces.render(far, whole, 7, 9); var seen = new Drawn(); (doll ? SpiritGeometry.benihimeMesh(pieces) : SpiritGeometry.senbonzakuraMesh(pieces)).render(far, seen, 7, 9, true, false, false);
            int looking = 0; for (int i = 0; i < whole.vertices.size(); i += 4) { var v = whole.vertices.get(i); if (v[0] * v[5] + v[1] * v[6] + v[2] * v[7] < -1e-3F) looking++; }
            check(seen.vertices.size() / 4 >= looking && seen.vertices.size() < whole.vertices.size() * .72, "sides seen: " + seen.vertices.size() / 4 + " of " + whole.vertices.size() / 4 + ", looking " + looking);
            // The body of the distance: far fewer boxes, but head, trunk, both hands, sword and every hanging silhouette are there.
            var plain = new Drawn(); (doll ? SpiritGeometry.benihimeMesh(pieces) : SpiritGeometry.senbonzakuraMesh(pieces)).render(new PoseStack(), plain, 7, 9, false, true, false); check(plain.vertices.size() < slow.vertices.size() * .6 && plain.vertices.size() > 400, "simple body: " + plain.vertices.size() + " of " + slow.vertices.size());
        }
    }
    /** Sides by sides: a side is its four vertices in order, and sides are matched by their place in the texture and in space. */
    private static List<float[]> sorted(List<float[]> vertices) {
        var sides = new ArrayList<List<float[]>>(); for (int i = 0; i < vertices.size(); i += 4) sides.add(vertices.subList(i, i + 4));
        Comparator<List<float[]>> order = Comparator.comparingInt(s -> 0); for (int c : new int[]{3, 4, 0, 1, 2}) { int k = c; order = order.thenComparingInt(s -> Math.round(s.stream().map(v -> v[k]).reduce(0F, Float::sum) * 500)); }
        sides.sort(order); return sides.stream().flatMap(List::stream).toList();
    }
    private static final class Drawn implements com.mojang.blaze3d.vertex.VertexConsumer {
        final List<float[]> vertices = new ArrayList<>(); private float[] v;
        @Override public com.mojang.blaze3d.vertex.VertexConsumer vertex(double x, double y, double z) { v = new float[8]; v[0] = (float) x; v[1] = (float) y; v[2] = (float) z; return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer color(int r, int g, int b, int a) { check(r == 255 && a == 255, "color"); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer uv(float a, float b) { v[3] = a; v[4] = b; return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer overlayCoords(int a, int b) { check(a == 9, "overlay"); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer uv2(int a, int b) { check(a == 7, "light"); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer normal(float x, float y, float z) { v[5] = x; v[6] = y; v[7] = z; return this; }
        @Override public void endVertex() { vertices.add(v); }
        @Override public void defaultColor(int r, int g, int b, int a) { }
        @Override public void unsetDefaultColor() { }
    }
    /** Whoever arrives in the middle of an attack sees the same arm and the same blade. */
    public static void lateObserverSeesTheSameMoment() {
        for (boolean doll : new boolean[]{false, true}) for (var stance : List.of(Stance.GUARD, Stance.ATTACK, Stance.NAME)) {
            var early = actor(doll); for (double t = 0; t <= 42; t += .25) at(early, t, t < 30 ? Stance.IDLE : stance, t < 30 ? 0 : 30, 0); var late = actor(doll); at(late, 42, stance, 30, 0);
            check(early.motion.hand[0].distance(late.motion.hand[0]) < .7F && early.motion.hand[1].distance(late.motion.hand[1]) < .7F && Math.abs(early.motion.sword.dot(late.motion.sword)) > .998F, doll + " " + stance + " differs for a late observer: " + early.motion.hand[0].distance(late.motion.hand[0]) + " " + early.motion.hand[1].distance(late.motion.hand[1]));
        }
    }
    public static void movementDoesNotDependOnFrames() {
        for (boolean doll : new boolean[]{false, true}) {
            var slow = actor(doll); var fast = actor(doll); for (int i = 0; i <= 80; i++) at(slow, i, i < 40 ? Stance.GUARD : Stance.ATTACK, i < 40 ? 0 : 40, 0); for (int i = 0; i <= 640; i++) at(fast, i / 8.0, i < 320 ? Stance.GUARD : Stance.ATTACK, i < 320 ? 0 : 40, 0);
            for (String bone : doll ? List.of("lock_r_2", "back_2", "fore_l", "skirt_0", "head") : List.of("tail_3", "sash_r_1", "sode_r", "head")) { var p = slow.motion.part(bone); var q = fast.motion.part(bone); double far = Math.sqrt(Math.pow(p.x - q.x, 2) + Math.pow(p.y - q.y, 2) + Math.pow(p.z - q.z, 2)); check(far < 2 && Double.isFinite(far), bone + " is " + far + " px away at 20 frames per second"); }
        }
    }
    private static BufferedImage read(String name) { try (var in = SpiritModelRegression.class.getResourceAsStream("/assets/bleachmod/textures/entity/spirit/" + name + ".png")) { check(in != null, name + ".png is missing"); return ImageIO.read(in); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } }
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
}
