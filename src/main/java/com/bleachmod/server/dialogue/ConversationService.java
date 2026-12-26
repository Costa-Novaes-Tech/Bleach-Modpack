package com.bleachmod.server.dialogue;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.ConversationS2C;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Conversations on the screen, one line at a time, for spirits and NPCs alike. The server says every line and decides what
 * an answer does; the client only shows the line and sends back its number with the answer picked, so a line can be answered
 * once, while its speaker is near. Nothing is saved: whoever closes the box talks to the speaker again.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class ConversationService {
    public static final double REACH = 8;
    public static final int MAX_REPLIES = 3;
    /** The answer to a line that offers none: hear the rest. */
    public static final int CONTINUE = -1;

    public record Reply(Component text, Runnable then) {}

    private record Open(int token, ServerPlayer player, Entity speaker, List<Reply> replies, Runnable next) {}

    private static final Map<UUID, Open> OPEN = new ConcurrentHashMap<>();
    private static int tokens;

    private ConversationService() {}

    /**
     * Says one line. With {@code replies} the player has to pick one; without them {@code next} runs when they go on, and a
     * null {@code next} makes this the last line.
     */
    public static void say(ServerPlayer player, Entity speaker, Component name, Component text,
                           List<Reply> replies, Runnable next) {
        if (replies.size() > MAX_REPLIES) throw new IllegalArgumentException("At most " + MAX_REPLIES + " replies fit the screen");
        int token = ++tokens;
        if (replies.isEmpty() && next == null) OPEN.remove(player.getUUID());
        else OPEN.put(player.getUUID(), new Open(token, player, speaker, List.copyOf(replies), next));
        NetworkHandler.sendToPlayer(new ConversationS2C(token, speaker.getId(), name, text,
                replies.stream().map(Reply::text).toList(), next != null), player);
    }

    /** What the client picked for the line it was shown. False, with nothing changed, when that line is not waiting for it. */
    public static boolean answer(ServerPlayer player, int token, int choice) {
        Open open = OPEN.get(player.getUUID());
        if (open == null || open.token != token) return false;
        if (open.player != player || !player.isAlive() || open.speaker.isRemoved() || open.speaker.level() != player.level()
                || open.speaker.distanceToSqr(player) > REACH * REACH) {
            OPEN.remove(player.getUUID());
            return false;
        }
        Runnable then = open.replies.isEmpty() ? choice == CONTINUE ? open.next : null
                : choice >= 0 && choice < open.replies.size() ? open.replies.get(choice).then : null;
        if (then == null) return false;
        OPEN.remove(player.getUUID());
        then.run();
        return true;
    }

    /** The line waiting for this player, or 0. */
    public static int waiting(ServerPlayer player) {
        Open open = OPEN.get(player.getUUID());
        return open == null ? 0 : open.token;
    }

    public static void forget(ServerPlayer player) { OPEN.remove(player.getUUID()); }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) forget(player);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { OPEN.clear(); }
}
