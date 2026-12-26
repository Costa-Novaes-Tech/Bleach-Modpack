package com.bleachmod.client.hud.enemy;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.hud.StatusPanel;
import com.bleachmod.entity.*;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;

@Mod.EventBusSubscriber(modid=Reference.MOD_ID, value=Dist.CLIENT)
public final class EnemyHealthHud {
    private static final Int2ObjectOpenHashMap<Bar> tracked = new Int2ObjectOpenHashMap<>();
    private static final ArrayList<Bar> active = new ArrayList<>();
    private static final Bar[] visible = new Bar[6];
    private static final Matrix4f SLANT = new Matrix4f().m10(-1);
    private static final Matrix4f projection = new Matrix4f();
    private static final Vector4f head = new Vector4f(), feet = new Vector4f();
    private static Vec3 camera;
    private static ClientLevel world;
    private static int tick;

    private EnemyHealthHud() {}

    private static final class Bar {
        final LivingEntity mob;
        final EnemyHealthRules rules;
        float health, before, scale, alpha;
        long hit = -1, changed;
        int seen, nextSight, nameWidth;
        boolean clear, showing;
        double distance;
        String name;
        EnemyHealthRules.Placement position;

        Bar(LivingEntity mob) {
            this.mob = mob;
            rules = new EnemyHealthRules(mob instanceof StoryBossEntity || mob instanceof AcidwireEntity || mob instanceof HollowBossEntity);
            health = mob.getHealth();
        }

        float opacity(long now) {
            float elapsed = now - changed;
            return showing ? Math.min(1, alpha + elapsed / 100) : Math.max(0, alpha - elapsed / 250);
        }

        void update(Minecraft mc, long now, boolean aimed, boolean reduced) {
            boolean alive = mob.isAlive();
            float current = alive ? mob.getHealth() : 0;
            if (current < health && alive) { before = health; hit = now; }
            health = current;
            boolean wanted = alive && rules.visible(mob instanceof Enemy, aimed, hit < 0 ? -1 : now - hit);
            if (!wanted && !showing && opacity(now) == 0) return;
            if (tick >= nextSight) {
                clear = mc.player.hasLineOfSight(mob);
                nextSight = tick + 4;
            }
            if (!clear || mob.isInvisibleTo(mc.player)) {
                showing = false; alpha = 0;
                return;
            }
            if (wanted != showing) {
                alpha = opacity(now); changed = now; showing = wanted;
            }
            if (reduced) alpha = wanted ? 1 : 0;
            if (!wanted && opacity(now) == 0) return;
            name = mob.getName().getString();
            nameWidth = mc.font.width(name);
            active.add(this);
        }
    }

    private static void reset(ClientLevel level) {
        tracked.clear(); active.clear(); Arrays.fill(visible, null);
        world = level; camera = null;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(null); }

    private static boolean hidden(Minecraft mc) {
        return mc.player == null || mc.level == null || mc.options.hideGui || mc.options.renderDebug
                || mc.screen instanceof LayoutScreen || mc.player.isSpectator();
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) reset(mc.level);
        if (mc.player == null || world == null || mc.isPaused()) return;
        tick++;
        active.clear();
        Arrays.fill(visible, null);
        var player = mc.player;
        boolean hidden = hidden(mc);
        Vec3 eye = player.getEyePosition(), end = hidden ? eye : player.pick(24, 1, false).getLocation();
        double closest = eye.distanceToSqr(end);
        Entity aim = null;
        for (Entity e : world.entitiesForRendering()) {
            if (e == player || e.isRemoved()) continue;
            if (!hidden && e.distanceToSqr(player) <= 48 * 48 && e.isPickable() && !e.isSpectator() && !e.isInvisibleTo(player)) {
                var bounds = e.getBoundingBox().inflate(e.getPickRadius());
                Vec3 point = bounds.contains(eye) ? eye : bounds.clip(eye, end).orElse(null);
                if (point != null && eye.distanceToSqr(point) < closest) {
                    closest = eye.distanceToSqr(point); aim = e;
                }
            }
            if (!(e instanceof LivingEntity mob) || e instanceof IceDragonEntity
                    || !(mob instanceof Enemy || mob instanceof CampaignTrainingActor || mob instanceof ZanpakutoSpiritEntity)) continue;
            double distance = player.distanceTo(mob);
            if (distance > 48) continue;
            var key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            if (key == null || !Reference.MOD_ID.equals(key.getNamespace())) continue;
            Bar bar = tracked.get(e.getId());
            if (bar == null || bar.mob != mob) {
                if (!mob.isAlive()) continue;
                bar = new Bar(mob);
                tracked.put(e.getId(), bar);
            }
            bar.scale = bar.rules.scale(distance);
            if (bar.scale == 0) continue;
            bar.distance = distance;
            bar.seen = tick;
        }
        long now = Util.getMillis();
        boolean reduced = ClientVisualConfig.REDUCE_MOTION.get();
        var entries = tracked.values().iterator();
        while (entries.hasNext()) {
            Bar bar = entries.next();
            if (bar.seen != tick) entries.remove();
            else bar.update(mc, now, bar.mob == aim, reduced);
        }
        active.sort(Comparator.comparingDouble(b -> b.distance));
        Bar target = aim instanceof Enemy ? tracked.get(aim.getId()) : null;
        if (target != null && active.remove(target))
            active.add(0, target);
    }

    @SubscribeEvent public static void capture(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        camera = event.getCamera().getPosition();
        projection.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
    }

    private static boolean project(Bar b, float partial, int width, int height, int right, int bottom) {
        LivingEntity e = b.mob;
        float x = (float)(Mth.lerp(partial, e.xOld, e.getX()) - camera.x);
        float y = (float)(Mth.lerp(partial, e.yOld, e.getY()) - camera.y);
        float z = (float)(Mth.lerp(partial, e.zOld, e.getZ()) - camera.z);
        projection.transform(head.set(x, y + e.getBbHeight() + .08F, z, 1));
        // Clip a tall body against the top plane before dividing by w.
        if (head.y > head.w) {
            projection.transform(feet.set(x, y, z, 1));
            if (feet.y >= feet.w) return false;
            float excess = head.y - head.w;
            head.lerp(feet, excess / (excess + feet.w - feet.y));
        }
        if (head.w <= 0 || Math.abs(head.x) > head.w || head.y < -head.w) return false;
        float unit = unit(b);
        float cx = (1 + head.x / head.w) * width * .5F;
        float top = (1 - head.y / head.w) * height * .5F - (b.rules.boss() ? 8 : 7) * unit;
        float half = Math.max(b.rules.boss() ? 46 : 40, b.nameWidth * .5F + 5) * unit;
        b.position = b.rules.place(cx, top, half, 14 * unit, width, right, bottom);
        return true;
    }

    private static float unit(Bar b) { return b.scale * (b.rules.boss() ? 6 : 5) / 7F; }

    public static final IGuiOverlay OVERLAY = (gui, g, partial, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc) || world != mc.level || camera == null || active.isEmpty()) return;
        int right = StatusPanel.right(width, height), bottom = StatusPanel.bottom(width, height), count = 0;
        for (int i = 0; i < active.size() && count < visible.length; i++) {
            Bar b = active.get(i);
            if (b.mob.isRemoved() || b.mob.isInvisibleTo(mc.player) || !project(b, partial, width, height, right, bottom)) continue;
            int j = count++;
            while (j > 0 && visible[j-1].distance < b.distance) { visible[j] = visible[j-1]; j--; }
            visible[j] = b;
        }
        long now = Util.getMillis();
        boolean reduced = ClientVisualConfig.REDUCE_MOTION.get();
        int size = count;
        g.drawManaged(() -> {
            for (int i = 0; i < size; i++) draw(g, mc, visible[i], now, reduced);
        });
    };

    private static void draw(GuiGraphics g, Minecraft mc, Bar b, long now, boolean reduced) {
        int alpha = reduced ? (b.showing ? 255 : 0) : Math.round(255 * b.opacity(now));
        if (alpha < 4) return;
        int a = alpha << 24;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(b.position.x(), b.position.y(), 0);
        pose.scale(unit(b), unit(b), 1);
        int left = -b.nameWidth / 2;
        if (b.position.stuck()) g.fill(left-4, -13, left+b.nameWidth+4, -1, (alpha*215/255 << 24) | 0x0A0C1A);
        g.drawString(mc.font, b.name, left, -11, a | 0xFFFFFF, true);
        int w = b.rules.boss() ? 77 : 66, rows = b.rules.boss() ? 6 : 5;
        float ratio = w / Math.max(1F, b.mob.getMaxHealth());
        int red = Mth.clamp(Math.round(b.health * ratio), 0, w);
        float trail = b.health <= 0 ? 0 : b.rules.trail(b.health, b.before, now - b.hit, reduced);
        int cream = Mth.clamp(Math.round(trail * ratio), red, w);
        // Shear the whole gauge once so every separator and both outlines share the same slope.
        pose.translate((rows - w) * .5F, 0, 0);
        pose.mulPoseMatrix(SLANT);
        outline(g, w, rows, 2, a | 0x050914);
        outline(g, w, rows, 1, a | 0xF4F7FF);
        if (red > 0) {
            g.fill(0, 0, red, 1, a | 0xFF5A5A);
            g.fill(0, 1, red, 4, a | 0xE0142C);
            g.fill(0, 4, red, rows, a | 0x8E0A20);
        }
        if (cream > red) g.fill(red, 0, cream, rows, a | 0xFFE8C0);
        if (cream < w) g.fill(cream, 0, w, rows, a | 0x141A2C);
        for (int i = 1; i < 8; i++) {
            int cut = (w*i+4)/8;
            g.fill(cut, 0, cut+1, rows, a | 0x050914);
        }
        pose.popPose();
    }

    private static void outline(GuiGraphics g, int w, int h, int n, int color) {
        g.fill(-n, -n, w+n, 1-n, color);
        g.fill(-n, h+n-1, w+n, h+n, color);
        g.fill(-n, 1-n, 1-n, h+n-1, color);
        g.fill(w+n-1, 1-n, w+n, h+n-1, color);
    }
}
