package com.bleachmod.client.flow;

import com.bleachmod.Reference;
import com.bleachmod.client.flow.style.PetalStyle;
import com.bleachmod.common.network.s2c.*;
import com.bleachmod.common.visual.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Running flows of this client. The server owns target, damage and time; nothing here is ever sent back. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FlowClient {
    private static final int MAX_CASTS = 16, WARM_TICKS = 100;
    static final List<FlowCast> CASTS = new ArrayList<>();
    private static final Map<FlowTimeline, FlowStyle> STYLES = new EnumMap<>(FlowTimeline.class);
    private static FlowCast dummy; private static double dummyNow; private static int warmed;
    private FlowClient() { }

    private static FlowStyle style(FlowTimeline flow) { return STYLES.computeIfAbsent(flow, k -> switch (k) { case PETAL_STREAM -> new PetalStyle(); }); }

    public static void cast(FlowCastS2C m) {
        var level = Minecraft.getInstance().level; if (level == null || level.getEntity(m.owner()) == null) return;
        CASTS.removeIf(c -> c.message.owner() == m.owner()); if (CASTS.size() >= MAX_CASTS) CASTS.remove(0);
        CASTS.add(new FlowCast(m, style(m.timeline()), level.getGameTime(), false));
    }
    public static void task(FlowTaskS2C m) {
        var level = Minecraft.getInstance().level; if (level == null) return;
        if (m.task() == FlowTaskS2C.CANCEL) for (var c : CASTS) if (c.message.owner() == m.owner()) c.cancel(Math.max(0, level.getGameTime() - c.start));
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { CASTS.clear(); dummy = null; }
    @SubscribeEvent public static void respawn(ClientPlayerNetworkEvent.Clone e) { CASTS.clear(); }

    /**
     * The first cast of a session has to cost the same as the tenth, and Java only optimizes a loop after it ran many times.
     * Once per session, for five seconds after joining, the real loop runs twice per tick on an invisible cast and the vertices are thrown away.
     */
    @SubscribeEvent public static void warm(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || warmed >= WARM_TICKS || Minecraft.getInstance().level == null || !CASTS.isEmpty()) return;
        warmed++;
        for (int k = 0; k < 2; k++) {
            var flow = FlowTimeline.PETAL_STREAM;
            if (dummy == null || dummyNow > flow.pose) { dummy = new FlowCast(new FlowCastS2C(0, flow.ordinal(), FlowCastS2C.NO_TARGET, new Vec3(0, 1, 8), 1, 0), style(flow), 0, true); dummyNow = 0; }
            FlowRenderer.rehearse(dummy, dummyNow += 1.1);
        }
        if (warmed == WARM_TICKS) dummy = null;
    }
}
