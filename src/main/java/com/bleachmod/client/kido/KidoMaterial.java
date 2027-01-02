package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.model.RyujinSolarShader;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What the Kido is made of: hard bands of colour by heat, light that runs along the shape, an outline of dry ink around it, and tears where it is born and where it ends; and the halo, in a second pass. One call per pass for everything on screen.
 * With a shader pack on, or if the program did not load, the same meshes go out in plain colours, worked out here: simpler, never missing.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class KidoMaterial {
    /** SOLID any closed shape; BAR and SPINDLE know how far to the side of their own axis each point is; SLAB is flat; INK is the outline, seen from inside; PEN loose strokes; STEEL takes the light of the place; BALL a bar seen from its point; DUST is a soft veil that takes the light of the place too; SPARK is hot metal, orange to white, with a light of its own; ICE is thick ice, lit by its own faces, with bands and veins that run inside: its heat is coded as (heat + .6) / 2, its strength is how white it is, and what is left last is how much of the dry strokes it takes. */
    static final int SOLID = 0, BAR = 1, SLAB = 2, INK = 3, HALO = 4, FLAT_HALO = 5, PEN = 6, STEEL = 7, SPINDLE = 8, AXIS_HALO = 9, BALL = 10, DUST = 11, SPARK = 12, ICE = 13;
    static final int WHITE = 0, RED = 1, YELLOW = 2, ROSE = 3, STRUCK = 4;
    /** In place of a row, white steel in other colours: frost and cold air, frost that lies on the ground (its border is lighter than ink), and lacquered wood. They take the light of the place too. */
    static final int FROST = 1 << 8, FLOOR = 2 << 8, LACQUER = 3 << 8;
    /** The ice of the Shikai, for {@link #ICE}, its outline and its halo. The three after it: the eye, its middle, and flat ink. */
    static final int ICY = 4 << 8, ICY_EYE = ICY | 1, ICY_HOT = ICY | 2, ICY_INK = ICY | 3;
    /** White steel in the warm colours of a dry brush on paper; earth thrown up, with a third of the colour of the ground there; and a bit of that ground itself. The last two take it from {@link #ground}. */
    static final int BRUSH = 5 << 8, EARTH = 6 << 8, STONE = 7 << 8;
    /** The reiatsu of Zaraki: lemon yellow without any orange, dark gold at its border and dark ink (ep. 39, 98, 201, 247). It has a light of its own: the place does not dim it. */
    static final int REIATSU = 8 << 8;
    /** The same thick ice in the violet of the flowers of the Bankai of Hyorinmaru, with its outline and its halo (ep. 60, 104, 120). */
    static final int PETAL = 9 << 8;
    /** The crystal of that Bankai, as in the anime of today: deep blue in the shade, cyan in the middle, almost white where an edge takes the light, with cracks and stains inside that move behind its faces. What is called tremble elsewhere is here how far across its face a corner is (see the sculpting script). */
    static final int SHARD = 10 << 8;
    /** The dragon of the Shikai, as the anime of today paints it: almost white above and navy below, with a torn and dry border between the two, and a white line on each cut edge. It reads flex as {@link #SHARD} does. */
    static final int WYRM = 11 << 8;
    /** Colour of the ground the next pieces of {@link #EARTH} and {@link #STONE} come from. They never tremble: it travels in that place. */ static int ground = 0x8A8A8A;
    private static ShaderInstance shader, picture, /** The same ice for what has no hole: then the card leaves out what is hidden behind it. */ solid, /** The same two, which also tell apart how much of it is light. */ shaderLit, solidLit; private static boolean lit, /** There is crystal with holes in it: its light is that of the whole piece, and its picture is not, so each has its own drawing. */ pierced;
    private KidoMaterial() { }

    @SubscribeEvent public static void register(RegisterShadersEvent e) {
        shader = null; try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("kido_energy"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Kido material unavailable; plain colours instead", error); }
        solid = null; try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("kido_whole"), DefaultVertexFormat.NEW_ENTITY), s -> solid = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Kido ice without holes unavailable; it goes with the rest", error); }
        shaderLit = solidLit = null; try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("kido_energy_lit"), DefaultVertexFormat.NEW_ENTITY), s -> shaderLit = s); e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("kido_whole_lit"), DefaultVertexFormat.NEW_ENTITY), s -> solidLit = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Kido with its light in one drawing unavailable; it is drawn twice", error); }
        picture = null; try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("kido_picture"), DefaultVertexFormat.POSITION_COLOR_TEX), s -> picture = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Painted pictures unavailable; they are left out", error); }
    }
    /** A painted picture that shines by itself, as position, colour and place on the picture; the alpha of each corner is how much a dot has to hold to be there. Of our own, because a shader pack puts its own in the place of any of the game. Null when it could not be read. */
    static RenderType picture(net.minecraft.resources.ResourceLocation of) { return picture == null ? null : PICTURES.computeIfAbsent(of, Types::picture); }
    private static final java.util.Map<net.minecraft.resources.ResourceLocation, RenderType> PICTURES = new java.util.HashMap<>();
    static final boolean PLAIN = Boolean.getBoolean("bleachmod.kidoPlain");
    static boolean plain() { return plain(false); }
    /** {@code late}: drawn after the shader pack has finished its picture, which leaves the material whole. */
    static boolean plain(boolean late) { return PLAIN || shader == null || !late && RyujinSolarShader.shaderPackActive(); }

    private static final class Types extends RenderType {
        private Types() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
        private static final EmptyTextureStateShard MAPS = MultiTextureStateShard.builder().add(Reference.id("textures/kido/kido_noise.png"), true, false).add(Reference.id("textures/kido/kido_ramp.png"), true, false).add(Reference.id("textures/kido/kido_ice.png"), true, false).build();
        /** It stains a bright sky and shines on a dark one: light is added, and a part of what is behind is covered. */
        private static final TransparencyStateShard STAIN = new TransparencyStateShard("bleachmod_kido_stain", () -> { RenderSystem.enableBlend(); RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE); }, () -> { RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc(); });
        static final RenderType BODY = create("bleachmod_kido_body", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(() -> lit ? shaderLit : shader)).setTextureState(MAPS).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType WHOLE = create("bleachmod_kido_whole", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(() -> lit ? solidLit : solid)).setTextureState(MAPS).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType GLOW = create("bleachmod_kido_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(() -> lit ? shaderLit : shader)).setTextureState(MAPS).setTransparencyState(STAIN).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        /** A veil that darkens what is behind it. */ static final RenderType PLAIN_SHADE = create("bleachmod_kido_plain_shade", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static RenderType picture(net.minecraft.resources.ResourceLocation of) { return create("bleachmod_kido_picture", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(() -> KidoMaterial.picture)).setTextureState(new TextureStateShard(of, false, false)).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false)); }
        static final RenderType PLAIN_BODY = create("bleachmod_kido_plain_body", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType PLAIN_GLOW = create("bleachmod_kido_plain_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    // ---- one frame ----
    private static BufferBuilder body, whole, glow, shade; private static boolean plain; /** What is drawn now as {@link #DUST} is dark and hides what is behind it: with a shader pack on, dust only adds light. Put it back. */ static boolean dark; static int quads; private static double cx, cy, cz;
    private static float[] X = {}, Y = {}, Z = {}, NX, NY, NZ, SIDE, /* before the outline or the halo leaves the shape */ BX, BY, BZ, /* how thin the bar is there */ THIN, /* how white the rail is there */ LIT; private static KidoMesh placed; private static boolean sided;
    static void begin(double camX, double camY, double camZ) { begin(camX, camY, camZ, false); }
    static void begin(double camX, double camY, double camZ, boolean late) {
        cx = camX; cy = camY; cz = camZ; quads = 0; near = 0; pierced = false; plain = plain(late); veil = leastVeil = 0; if (body == null) { body = new BufferBuilder(1 << 20); whole = new BufferBuilder(1 << 20); glow = new BufferBuilder(1 << 19); shade = new BufferBuilder(1 << 16); } if (X.length < KidoMesh.largest) { int n = KidoMesh.largest; X = new float[n]; Y = new float[n]; Z = new float[n]; NX = new float[n]; NY = new float[n]; NZ = new float[n]; SIDE = new float[n]; BX = new float[n]; BY = new float[n]; BZ = new float[n]; THIN = new float[n]; LIT = new float[n]; } placed = null;
        var format = plain ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.NEW_ENTITY; body.begin(VertexFormat.Mode.QUADS, format); whole.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY); glow.begin(VertexFormat.Mode.QUADS, format); dark = false; if (plain) shade.begin(VertexFormat.Mode.QUADS, format);
    }
    private static void shade() { if (plain) Types.PLAIN_SHADE.end(shade, VertexSorting.DISTANCE_TO_ORIGIN); }
    static void end() { var ice = whole.endOrDiscardIfEmpty(); if (ice != null) { Types.WHOLE.setupRenderState(); BufferUploader.drawWithShader(ice); Types.WHOLE.clearRenderState(); } (plain ? Types.PLAIN_BODY : Types.BODY).end(body, VertexSorting.DISTANCE_TO_ORIGIN); shade(); (plain ? Types.PLAIN_GLOW : Types.GLOW).end(glow, VertexSorting.DISTANCE_TO_ORIGIN); }

    private static VertexBuffer skin, hard, haze;
    /** As {@link #end}, and with it the light that leaks and falls around (see {@code client.light.OwnLight}): how much of each colour of what shines is light. One drawing gives both; where that cannot be, it is drawn once more only for its light, with half of the alpha to tell them so. */
    static void endShining(float red, float green, float blue) {
        if (skin == null) { skin = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); hard = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); haze = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); } var a = body.endOrDiscardIfEmpty(); var w = whole.endOrDiscardIfEmpty(); if (w != null) { hard.bind(); hard.upload(w); } var b = glow.endOrDiscardIfEmpty(); if (a != null) { skin.bind(); skin.upload(a); } if (b != null) { haze.bind(); haze.upload(b); } VertexBuffer.unbind();
        Runnable solids = () -> { if (w != null) send(Types.WHOLE, hard); if (a != null) send(plain ? Types.PLAIN_BODY : Types.BODY, skin); }, halos = () -> { if (b != null) send(plain ? Types.PLAIN_GLOW : Types.GLOW, haze); };
        if (!plain && !pierced && shaderLit != null && solidLit != null) { shaderLit.safeGetUniform("LightTint").set(red, green, blue, 1F); solidLit.safeGetUniform("LightTint").set(red, green, blue, 1F); lit = true; try { if (com.bleachmod.client.light.OwnLight.shineToo(() -> { solids.run(); halos.run(); })) return; } finally { lit = false; } }
        solids.run(); shade(); halos.run();
        float[] old = RenderSystem.getShaderColor().clone(); com.bleachmod.client.light.OwnLight.shine(() -> { RenderSystem.setShaderColor(red, green, blue, .5F); solids.run(); RenderSystem.setShaderColor(red, green, blue, 1); halos.run(); }); RenderSystem.setShaderColor(old[0], old[1], old[2], old[3]);
    }
    private static void send(RenderType type, VertexBuffer faces) { type.setupRenderState(); faces.bind(); faces.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader()); VertexBuffer.unbind(); type.clearRenderState(); }

    // ---- where the next pieces go ----
    private static double ox, oy, oz, ax, ay, az, bx, by, bz, dx, dy, dz, lx, ly, lz; private static boolean mirrored;
    /** A bar right by the eyes of who shoots is thin there: full width this far from it, measured from its start. 0: no. */
    static double pinch, along; /** More than 0: what is drawn now is seen through by that much around the way the camera looks ({@link #ahead}), so that it does not hide whom its owner fights. Put it back to 0. */ static double veil; /** And at least this much wherever it is: for what hangs close before the camera itself. */ static double leastVeil; /** That way, of length 1, in the world. */ static double aheadX, aheadY, aheadZ; private static final float INSIDE = (float) Math.cos(Math.toRadians(13)), OUTSIDE = (float) Math.cos(Math.toRadians(30)); /** How much of its picture a piece takes along and across, against what it was sculpted with: for one that is laid much shorter or thinner. Put them back to 1. */ static float wrapAlong = 1, wrapAcross = 1; /** A flat piece: it has no back to leave out. */ static boolean open; /** Nothing is drawn closer to the eyes than this. */ static double near; /** How much its middle leaves the straight line, per unit of its own length, squared. */ static double bendX, bendY, bendZ;
    /**
     * A way to lay a mesh along instead of three axes: its x, 0 to 1, runs from the first of these places to the last; there, y goes up and z to the side, in blocks times the two sizes. {@code thin}: what is left of the outline.
     * Places are in the world. The one who fills it may keep it for the next one: it is read at once.
     */
    static final class Rail {
        static final int MOST = 48; int n; final double[][] at = new double[MOST][3]; final float[][] up = new float[MOST][3], side = new float[MOST][3]; final float[] tall = new float[MOST], wide = new float[MOST], thin = new float[MOST]; /** Of ice only: how white it is there, for the place just added. */ final float[] lit = new float[MOST];
        void clear() { n = 0; }
        /** The next place, how big the mesh is there, up and to the side, and both directions, of length 1. */
        void add(double x, double y, double z, double tall, double wide, double thin, double ux, double uy, double uz, double sx, double sy, double sz) {
            if (n >= MOST) return; at[n][0] = x; at[n][1] = y; at[n][2] = z; up[n][0] = (float) ux; up[n][1] = (float) uy; up[n][2] = (float) uz; side[n][0] = (float) sx; side[n][1] = (float) sy; side[n][2] = (float) sz; this.tall[n] = (float) tall; this.wide[n] = (float) wide; lit[n] = 0; this.thin[n++] = (float) thin;
        }
    }
    private static Rail rail;
    static void along(Rail r) { rail = r; placed = null; double[] a = r.at[0], b = r.at[Math.min(1, r.n - 1)]; float[] u = r.up[0], s = r.side[0]; double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2]; mirrored = (y * u[2] - z * u[1]) * s[0] + (z * u[0] - x * u[2]) * s[1] + (x * u[1] - y * u[0]) * s[2] < 0; }
    private static void lay(KidoMesh m, Rail r) {
        int last = r.n - 1; float[] at = m.at, normal = m.normal; for (int i = 0, k = 0; i < m.vertices; i++, k += 3) {
            float px = Math.max(0, Math.min(1, at[k])) * last; int a = Math.min(last - 1, (int) px), b = a + 1; float f = px - a, g = 1 - f; double[] pa = r.at[a], pb = r.at[b]; float[] ua = r.up[a], ub = r.up[b], sa = r.side[a], sb = r.side[b]; float tall = r.tall[a] * g + r.tall[b] * f, wide = r.wide[a] * g + r.wide[b] * f, py = at[k + 1] * tall, pz = at[k + 2] * wide, ux = ua[0] * g + ub[0] * f, uy = ua[1] * g + ub[1] * f, uz = ua[2] * g + ub[2] * f, sx = sa[0] * g + sb[0] * f, sy = sa[1] * g + sb[1] * f, sz = sa[2] * g + sb[2] * f;
            float tx = (float) (pb[0] - pa[0]), ty = (float) (pb[1] - pa[1]), tz = (float) (pb[2] - pa[2]), tl = tx * tx + ty * ty + tz * tz; tl = tl < 1e-9F ? 0 : (float) (normal[k] / (tl * last)); float qy = normal[k + 1] / Math.max(1e-4F, tall), qz = normal[k + 2] / Math.max(1e-4F, wide), nx = tx * tl + ux * qy + sx * qz, ny = ty * tl + uy * qy + sy * qz, nz = tz * tl + uz * qy + sz * qz, l = nx * nx + ny * ny + nz * nz; l = l < 1e-12F ? 0 : (float) (1 / Math.sqrt(l)); NX[i] = nx * l; NY[i] = ny * l; NZ[i] = nz * l; THIN[i] = r.thin[a] * g + r.thin[b] * f; LIT[i] = r.lit[a] * g + r.lit[b] * f;
            BX[i] = (float) (pa[0] * g + pb[0] * f - cx) + ux * py + sx * pz; BY[i] = (float) (pa[1] * g + pb[1] * f - cy) + uy * py + sy * pz; BZ[i] = (float) (pa[2] * g + pb[2] * f - cz) + uz * py + sz * pz;
        }
    }
    static void at(double x, double y, double z) { rail = null; ox = x - cx; oy = y - cy; oz = z - cz; placed = null; }
    static double away(double x, double y, double z) { x -= cx; y -= cy; z -= cz; return Math.sqrt(x * x + y * y + z * z); }
    /** x of the mesh goes along the first axis, y along the second, z along the third, each with its own length. */
    static void axes(double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2) { ax = x0; ay = y0; az = z0; bx = x1; by = y1; bz = z1; dx = x2; dy = y2; dz = z2; measure(); }
    private static void measure() { placed = null; lx = Math.max(1e-9, ax * ax + ay * ay + az * az); ly = Math.max(1e-9, bx * bx + by * by + bz * bz); lz = Math.max(1e-9, dx * dx + dy * dy + dz * dz); mirrored = (ay * bz - az * by) * dx + (az * bx - ax * bz) * dy + (ax * by - ay * bx) * dz < 0; }
    /** Along a direction (one long), so long and so thick, turned by {@code roll} around it. */
    static void aim(double fx, double fy, double fz, double length, double thick, double roll) { aim(fx, fy, fz, length, thick, thick, roll); }
    static void aim(double fx, double fy, double fz, double length, double tall, double wide, double roll) {
        double rx = -fz, rz = fx, l = Math.sqrt(rx * rx + rz * rz); if (l < 1e-4) { rx = 1; rz = 0; l = 1; } rx /= l; rz /= l; double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy, c = Math.cos(roll), s = Math.sin(roll);
        axes(fx * length, fy * length, fz * length, (ux * c + rx * s) * tall, uy * c * tall, (uz * c + rz * s) * tall, (rx * c - ux * s) * wide, -uy * s * wide, (rz * c - uz * s) * wide);
    }
    /** Facing whoever looks: x to the right of the screen, y up, turned by {@code roll}. */
    static void face(double wide, double tall, double roll) {
        double d = Math.max(.01, Math.sqrt(ox * ox + oy * oy + oz * oz)), nx = -ox / d, ny = -oy / d, nz = -oz / d, rx = nz, rz = -nx, l = Math.max(1e-4, Math.sqrt(rx * rx + rz * rz)); rx /= l; rz /= l; double ux = ny * rz, uy = nz * rx - nx * rz, uz = -ny * rx, c = Math.cos(roll), s = Math.sin(roll);
        axes((rx * c + ux * s) * wide, uy * s * wide, (rz * c + uz * s) * wide, (ux * c - rx * s) * tall, uy * c * tall, (uz * c - rz * s) * tall, nx * wide, ny * wide, nz * wide);
    }
    /** Puts it a little closer to the eyes, along the line of sight. */
    static void nearer(double by) { double k = 1 - by / Math.max(by + .05, Math.sqrt(ox * ox + oy * oy + oz * oz)); ox *= k; oy *= k; oz *= k; placed = null; }

    /**
     * {@code torn}: 0 whole, 1.05 nothing left. {@code flow}: how far what is inside has run. {@code grow}: blocks the outline or the halo leaves the shape. {@code heat}: hotter or colder than sculpted. {@code lit}: light of the place for steel, strength for a halo. {@code tremble}: blocks.
     */
    static void put(KidoMesh m, int kind, int row, double torn, double flow, double grow, double heat, double lit, double tremble) {
        if (m.quads == 0 || torn >= 1.02) return; boolean halo = kind == HALO || kind == FLAT_HALO || kind == AXIS_HALO || kind == DUST, axis = kind == BAR || kind == SPINDLE || kind == AXIS_HALO, inside = kind == INK || kind == HALO || kind == AXIS_HALO, both = open || kind == FLAT_HALO || kind == DUST || torn > 0 && !inside; if (halo && lit < .02) return;
        pierced |= kind == ICE && (row >> 8 == 10 || row >> 8 == 11) && torn * 1024 >= 1; place(m, axis); float g = (float) grow; if (g <= 0) { System.arraycopy(BX, 0, X, 0, m.vertices); System.arraycopy(BY, 0, Y, 0, m.vertices); System.arraycopy(BZ, 0, Z, 0, m.vertices); }
        else for (int i = 0, k = 0; i < m.vertices; i++, k += 3) { float o = kind == INK ? g * m.ink[i] : kind == HALO && (row >> 8 == 4 || row >> 8 == 9) ? g * Math.max(0, m.ink[i] * 2 - 1) : kind == AXIS_HALO ? g * (.25F + .75F * Math.min(1, (float) Math.sqrt(m.at[k + 1] * m.at[k + 1] + m.at[k + 2] * m.at[k + 2]))) : g; o *= Math.max(.16F, THIN[i]); X[i] = BX[i] + NX[i] * o; Y[i] = BY[i] + NY[i] * o; Z[i] = BZ[i] + NZ[i] * o; }
        var out = halo ? plain && dark && kind == DUST ? shade : glow : !plain && solid != null && torn <= 0 && (kind == ICE || kind == INK) && (row >> 8 == 4 || row >> 8 == 9 || row >> 8 == 10 || row >> 8 == 11) && !seenThrough(m) ? whole : body; int overlay = (int) (Math.max(0, torn) * 1024) | (kind * 8 + row) << 16, light = (int) Math.max(-32000, Math.min(32000, flow * 512)) & 0xFFFF | (row >> 8 == 6 || row >> 8 == 7 ? (ground >> 8 & 0xF800) | (ground >> 5 & 0x7E0) | (ground >> 3 & 0x1F) : (int) Math.min(32000, tremble * 4096)) << 16; float add = (float) heat, power = (float) lit; int[] c = m.corners; double close = near * near; if (close > 0 && m.quads < 100) for (int i = 0; i < m.vertices; i++) if (BX[i] * BX[i] + BY[i] * BY[i] + BZ[i] * BZ[i] < close) return; // a small piece goes whole: without its near side only its outline would be left
        for (int q = 0; q < c.length; q += 4) {
            int i0 = c[q], i1 = c[q + 1], i2 = c[q + 2], i3 = c[q + 3]; if (close > 0 && (eyes(i0) < close || eyes(i1) < close || eyes(i2) < close || eyes(i3) < close)) continue; if (!both) { float ex = X[i2] - X[i0], ey = Y[i2] - Y[i0], ez = Z[i2] - Z[i0], hx = X[i3] - X[i1], hy = Y[i3] - Y[i1], hz = Z[i3] - Z[i1], face = (ey * hz - ez * hy) * X[i0] + (ez * hx - ex * hz) * Y[i0] + (ex * hy - ey * hx) * Z[i0]; if (face < 0 == (inside ^ mirrored)) continue; }
            if (plain && veil > 0 && veiled(i0) > .5F) continue; if (plain) { fade = clamp((float) torn); plain(out, m, i0, i1, i2, i3, kind, row, torn, add, power); continue; }
            corner(out, m, i0, kind, overlay, light, add, power); corner(out, m, i1, kind, overlay, light, add, power); corner(out, m, i2, kind, overlay, light, add, power); corner(out, m, i3, kind, overlay, light, add, power); quads++;
        }
    }
    private static double eyes(int i) { return X[i] * X[i] + Y[i] * Y[i] + Z[i] * Z[i]; }
    /** Every vertex in its place, once for the skin, its outline and its halo. */
    private static void place(KidoMesh m, boolean axis) {
        if (placed == m && (sided || !axis)) return; if (rail != null) { placed = m; sided = true; lay(m, rail); return; } boolean known = placed == m; placed = m; sided = axis; int n = m.vertices;
        if (!known) { float fox = (float) ox, foy = (float) oy, foz = (float) oz, ux = (float) (ax / lx), uy = (float) (ay / lx), uz = (float) (az / lx), vx = (float) (bx / ly), vy = (float) (by / ly), vz = (float) (bz / ly), wx = (float) (dx / lz), wy = (float) (dy / lz), wz = (float) (dz / lz), fax = (float) ax, fay = (float) ay, faz = (float) az, fbx = (float) bx, fby = (float) by, fbz = (float) bz, fdx = (float) dx, fdy = (float) dy, fdz = (float) dz, len = (float) Math.sqrt(lx), ex = (float) bendX, ey = (float) bendY, ez = (float) bendZ, start = (float) along, room = pinch > 0 ? (float) (1 / pinch) : 0; float[] at = m.at, normal = m.normal;
            for (int i = 0, k = 0; i < n; i++, k += 3) {
                float px = at[k], py = at[k + 1], pz = at[k + 2], qx = normal[k], qy = normal[k + 1], qz = normal[k + 2], thin = 1; if (room > 0) { thin = Math.max(.10F, Math.min(1, (start + px * len) * room)); py *= thin; pz *= thin; } THIN[i] = thin;
                float nx = qx * ux + qy * vx + qz * wx, ny = qx * uy + qy * vy + qz * wy, nz = qx * uz + qy * vz + qz * wz, l = nx * nx + ny * ny + nz * nz; l = l < 1e-12F ? 0 : (float) (1 / Math.sqrt(l)); NX[i] = nx * l; NY[i] = ny * l; NZ[i] = nz * l; float q = px * px;
                BX[i] = fox + px * fax + py * fbx + pz * fdx + ex * q; BY[i] = foy + px * fay + py * fby + pz * fdy + ey * q; BZ[i] = foz + px * faz + py * fbz + pz * fdz + ez * q;
            } }
        if (axis) { float fax = (float) ax, fay = (float) ay, faz = (float) az; for (int i = 0; i < n; i++) { float x = BX[i], y = BY[i], z = BZ[i], sx = fay * z - faz * y, sy = faz * x - fax * z, sz = fax * y - fay * x, s = (float) Math.sqrt(sx * sx + sy * sy + sz * sz); SIDE[i] = s < 1e-6F ? .5F : .5F + .5F * (NX[i] * sx + NY[i] * sy + NZ[i] * sz) / s; } }
    }
    private static boolean seenThrough(KidoMesh m) { if (veil > 0) for (int i = 0; i < m.vertices; i++) if (veiled(i) > .03F) return true; return false; }
    private static float veiled(int i) { float d = (X[i] * (float) aheadX + Y[i] * (float) aheadY + Z[i] * (float) aheadZ) / Math.max(.01F, (float) Math.sqrt(eyes(i))), k = clamp((d - OUTSIDE) / (INSIDE - OUTSIDE)); return Math.max((float) leastVeil, (float) veil * k * k * (3 - 2 * k)); }
    private static void corner(BufferBuilder out, KidoMesh m, int i, int kind, int overlay, int light, float add, float power) {
        if (veil > 0) overlay |= Math.round(veiled(i) * 15) << 11;
        float r = clamp(m.heat[i] + add), b = kind == ICE && rail != null ? Math.max(power, LIT[i]) : power; if (kind == BAR || kind == SPINDLE) b = SIDE[i]; else if (kind == AXIS_HALO) { r = power * Math.min(1, .10F + m.last[i] * 2.6F) * Math.min(1, .30F + (1 - m.last[i]) * 6); b = SIDE[i]; } out.vertex(X[i], Y[i], Z[i], r, m.last[i], clamp(b), m.flex[i], m.uv[i * 2] * wrapAlong, m.uv[i * 2 + 1] * wrapAcross, overlay, light, NX[i], NY[i], NZ[i]);
    }
    private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    // ---- without the program ----
    private static final int[][] TONES = {{0x5E6D85, 0x8494AB, 0xC9D3E2, 0xF6F9FF}, {0x8E0A1E, 0xC4142C, 0xF0384A, 0xFFB3B4}, {0xC99C1C, 0xF4D24A, 0xFFF0A0, 0xFFFCE4}, {0xA01C62, 0xE0348C, 0xF98FBC, 0xFFE9F1}}; private static final float[] STEPS = {0, .24F, .48F, .78F}; private static final int[] INKS = {0x1B2230, 0x3A0610, 0x6E5A18, 0x4A0A2C}, HALOS = {0x9FB0C8, 0xFF2A3C, 0xECF59A, 0xFF2F9C};
    private static void plain(BufferBuilder out, KidoMesh m, int i0, int i1, int i2, int i3, int kind, int row, double torn, float add, float power) {
        if (torn > 0 && kind != DUST && .23 + (m.last[i0] + m.last[i2]) * .27 + .16 * Math.sin(i0 * 12.9898 + i2 * 4.1) < torn) return; plain(out, m, i0, kind, row, add, power); plain(out, m, i1, kind, row, add, power); plain(out, m, i2, kind, row, add, power); plain(out, m, i3, kind, row, add, power); quads++;
    }
    private static void plain(BufferBuilder out, KidoMesh m, int i, int kind, int row, float add, float power) {
        int art = row & 3, tint = row >> 8, c; float a = 1; if (tint == 9 && (kind == ICE || kind == INK)) c = kind == INK ? 0x21144C : mix(violet((m.heat[i] + add) * 1.24F - .372F + .40F * (.5F + .5F * (NX[i] * -.42F + NY[i] * .86F + NZ[i] * -.30F)) - .06F), 0xFFFFFF, clamp(power)); else if ((tint == 4 || tint == 10 || tint == 11) && (kind == ICE || kind == INK)) c = kind == INK || art == 3 ? 0x122E47 : art == 1 ? 0xFF2B58 : art == 2 ? 0xFFD5DE : mix(ice((m.heat[i] + add) * 1.24F - .372F + .40F * (.5F + .5F * (NX[i] * -.42F + NY[i] * .86F + NZ[i] * -.30F)) - .06F), 0xFFFFFF, clamp(rail != null ? Math.max(power, LIT[i]) : power)); else if (kind == INK || kind == PEN) c = tint == 2 ? 0x2C4862 : tint == 8 ? 0x231C04 : tint > 4 ? 0x171310 : tint > 0 ? 0x14202E : INKS[art]; else { float x = X[i], y = Y[i], z = Z[i], facing = Math.abs(NX[i] * x + NY[i] * y + NZ[i] * z) / Math.max(.01F, (float) Math.sqrt(x * x + y * y + z * z)), across = kind == BAR || kind == SPINDLE || kind == AXIS_HALO ? 1 - Math.abs(SIDE[i] * 2 - 1) : 1 - (float) Math.sqrt(Math.max(0, 1 - facing * facing)), heat = m.heat[i] + add;
            if (kind == HALO || kind == AXIS_HALO) { c = tint == 8 ? 0xFBE94C : tint == 9 ? 0x8C7BE8 : tint > 0 ? 0xBFE4F7 : HALOS[art]; a = across * power * .8F; } else if (kind == FLAT_HALO) { c = HALOS[art]; a = m.heat[i] * m.heat[i] * power * .7F; } else if (kind == DUST) { c = tint > 0 ? 0xD5E6F2 : 0xB8B2A8; a = dark ? Math.min(.72F, m.heat[i] * 1.2F) * (1 - fade * fade) : m.heat[i] * .22F * (1 - fade); } else if (kind == SPARK) c = heat > .72F ? 0xFFF3D6 : heat > .4F ? 0xFFD27A : 0xFF8A2E; else { if (kind == BAR || kind == BALL) heat += (across - .42F) * 1.04F; else if (kind == SOLID || kind == SPINDLE) heat *= .3F + .7F * Math.min(1, across * 3); c = tint > 4 ? warm(tint, heat) : tint == 3 ? heat > .5F ? 0x4B8F84 : 0x26544F : tint > 0 ? heat > .62F ? 0xFBFDFF : heat > .36F ? 0xD5E6F2 : 0x93B0C6 : tone(art, clamp(heat)); } }
        float k = art == WHITE && tint != 4 && tint != 9 && tint != 10 && tint != 11 && kind != SPARK && kind != HALO && kind != FLAT_HALO ? power : 1; out.vertex(X[i], Y[i], Z[i]).color((c >> 16 & 255) / 255F * k, (c >> 8 & 255) / 255F * k, (c & 255) / 255F * k, clamp(a)).endVertex();
    }
    private static int warm(int tint, float heat) {
        if (tint == 8) return heat > .74F ? 0xFFFFE4 : heat > .38F ? 0xFBE94C : heat > .17F ? 0xCFAE1E : 0x6E570A;
        if (tint == 5) return heat > .62F ? 0xF6F2EA : heat > .36F ? 0xD9CDB6 : heat > .14F ? 0xA8957A : 0x4A4238; int shade = heat > .62F ? 0xE4DDD0 : heat > .36F ? 0xBDB4A6 : 0x7E766C; return tint == 6 ? mix(shade, mix(0, ground, heat > .62F ? 1 : heat > .36F ? .85F : .6F), .35F) : mix(0, ground, heat > .62F ? 1 : heat > .36F ? .78F : .55F);
    }
    private static int ice(float heat) { return heat < .30F ? 0x24506F : heat < .40F ? 0x4888AE : heat < .61F ? 0x86BCD4 : heat < .83F ? 0xBBDEEA : 0xF4FBFE; }
    private static int violet(float heat) { return heat < .30F ? 0x3F2A7D : heat < .45F ? 0x5C4AA9 : heat < .66F ? 0x7B6BD1 : heat < .86F ? 0xA5A4DF : 0xE9E6FF; }
    private static float fade;
    private static int mix(int a, int b, float f) { int c = 0; for (int s = 0; s <= 16; s += 8) c |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return c; }
    private static int tone(int art, float heat) { int k = 0; while (k < 3 && heat >= STEPS[k + 1]) k++; if (k == 3) return TONES[art][3]; return mix(TONES[art][k], TONES[art][k + 1], (heat - STEPS[k]) / (STEPS[k + 1] - STEPS[k])); }
}
