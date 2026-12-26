package com.bleachmod.common.technique;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.data.StatusData;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.PostureService;
import com.bleachmod.common.quincy.QuincyTechniqueService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.Optional;

/** Single entry for slot presses, with a one-place queue for presses that came a moment early. */
public final class TechniqueInput {
    public static final int QUEUE_TICKS = 6;
    private TechniqueInput() { }

    /** The hand, form and posture at press time; any change drops the request. */
    public record Pending(int slot, int forward, int left, long tick, int selected, Item item, String form,
                          CombatPosture posture) { }

    public static void request(ServerPlayer player, PlayerData data, int slot, int forward, int left) {
        if (slot < 1 || slot > 4) return;
        StatusData status = data.getStatus();
        status.setPendingTechnique(null);
        long now = player.level().getGameTime();
        int cooldown = cooldown(status, slot);
        if ((cooldown > 0 && cooldown <= QUEUE_TICKS) || retry(player, data, slot) || !status.allowAction(now)) {
            status.setPendingTechnique(new Pending(slot, forward, left, now, player.getInventory().selected,
                    player.getMainHandItem().getItem(), data.getCharacter().getActiveForm(), PostureService.of(player, data)));
            return;
        }
        execute(player, data, slot, forward, left);
    }

    /** Runs the queued press once, as soon as it can, through the normal path. */
    public static void tick(ServerPlayer player, PlayerData data) {
        StatusData status = data.getStatus();
        Pending pending = status.getPendingTechnique();
        if (pending == null) return;
        if (!player.isAlive() || player.isSpectator() || pending.selected() != player.getInventory().selected
                || !player.getMainHandItem().is(pending.item()) || !pending.form().equals(data.getCharacter().getActiveForm())
                || pending.posture() != PostureService.of(player, data)) {
            status.setPendingTechnique(null);
            return;
        }
        long now = player.level().getGameTime();
        int cooldown = cooldown(status, pending.slot());
        if (now - pending.tick() > QUEUE_TICKS) {
            status.setPendingTechnique(null);
            var refusal = refusal(player, data, pending.slot());
            if (refusal.isPresent())
                TechniqueRefusal.send(player, pending.slot(), refusal.get().reason(), refusal.get().value());
            else if (cooldown > 0)
                TechniqueRefusal.send(player, pending.slot(), TechniqueRefusal.Reason.COOLDOWN, (cooldown + 19) / 20);
            return;
        }
        if (cooldown > 0 || retry(player, data, pending.slot()) || !status.allowAction(now)) return;
        status.setPendingTechnique(null);
        execute(player, data, pending.slot(), pending.forward(), pending.left());
    }

    public static Optional<TechniqueRefusal.Refusal> refusal(ServerPlayer player, PlayerData data, int slot) {
        return QuincyTechniqueService.isQuincy(data) ? QuincyTechniqueService.refusal(player, data, slot)
                : TechniqueProgression.refusal(player, data, slot);
    }

    private static boolean retry(ServerPlayer player, PlayerData data, int slot) {
        return refusal(player, data, slot).map(r -> TechniqueRefusal.retryable(r.reason())).orElse(false);
    }

    private static void execute(ServerPlayer player, PlayerData data, int slot, int forward, int left) {
        if (QuincyTechniqueService.isQuincy(data)) QuincyTechniqueService.executeSlot(player, data, slot, forward, left);
        else TechniqueService.executeSlot(player, data, slot);
    }

    private static int cooldown(StatusData status, int slot) {
        return switch (slot) {
            case 1 -> status.getTechniqueSlot1CooldownTicks();
            case 2 -> status.getTechniqueSlot2CooldownTicks();
            case 3 -> status.getTechniqueSlot3CooldownTicks();
            default -> status.getTechniqueSlot4CooldownTicks();
        };
    }
}
