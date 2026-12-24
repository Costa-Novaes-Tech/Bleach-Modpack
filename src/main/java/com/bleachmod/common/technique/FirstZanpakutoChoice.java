package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.StoryToastS2C;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.init.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Phase 1.4 g, hybrid C: finishing MAIN-SUB-PREP-01 awakens the Asauchi and opens the Inner World, where the Shinigami
 * chooses the first real Zanpakuto. Nothing is offered or forced. The choice is unique and server-authoritative:
 * it binds the identity (sealed form), starts that Zanpakuto's stub questline and never discovers or buys its Shikai.
 * What was trained in the Asauchi stays stored under the Asauchi.
 */
public final class FirstZanpakutoChoice {
    private FirstZanpakutoChoice() {}

    /** The quest whose completion opens the Inner World. */
    public static final String OPENING_QUEST = "shinigami_substitute:9";

    /** One selectable Zanpakuto. Adding one (Zabimaru, ...) means adding one entry, its saga and a stub quest to the catalog. */
    public record Option(String identity, Supplier<? extends Item> sword, String questKey) {}

    // Swords are resolved lazily so quest visibility checks never force item registry class loading.
    public static final List<Option> OPTIONS = List.of(
            new Option(CharacterData.BENIHIME, () -> ModItems.BENIHIME.get(), "zanpakuto_benihime:1"),
            new Option(CharacterData.SENBONZAKURA, () -> ModItems.SENBONZAKURA.get(), "zanpakuto_senbonzakura:1"));

    /** Stub quest keys, kept item-free; a GameTest proves this equals the OPTIONS quest keys. */
    public static final Set<String> STUB_QUEST_KEYS = Set.of("zanpakuto_benihime:1", "zanpakuto_senbonzakura:1");

    public enum Result { OK, NOT_OPEN, ALREADY_CHOSEN, UNKNOWN_IDENTITY }

    public static Optional<Option> option(String identity) {
        return OPTIONS.stream().filter(o -> o.identity().equals(identity)).findFirst();
    }

    /** Stub questlines owned by this service: they are never offered by an NPC, the journal or the quest panel. */
    public static boolean isStubQuest(String questKey) {
        // B4: the later missions of a sword are started by the questline too.
        return STUB_QUEST_KEYS.contains(questKey) || com.bleachmod.common.quest.ZanpakutoQuestline.identity(questKey) != null;
    }

    /** A Shinigami with a created character who finished the opening quest. */
    public static boolean isOpen(PlayerData data) {
        return data != null && data.getStatus().hasCreatedCharacter()
                && Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())
                && data.getPlayerQuestData().isCompleted(OPENING_QUEST);
    }

    public static boolean isPending(PlayerData data) {
        return isOpen(data) && !data.getCharacter().isFirstZanpakutoChosen();
    }

    public static Result check(PlayerData data, String identity) {
        if (!isOpen(data)) return Result.NOT_OPEN;
        if (data.getCharacter().isFirstZanpakutoChosen()) return Result.ALREADY_CHOSEN;
        return option(identity).isPresent() ? Result.OK : Result.UNKNOWN_IDENTITY;
    }

    public static boolean canChoose(PlayerData data, String identity) { return check(data, identity) == Result.OK; }

    /** Data-only choice (GameTests, dev tools): validates, binds, marks the flag and accepts the stub quest. */
    public static Result choose(PlayerData data, String identity) {
        Result result = check(data, identity);
        if (result != Result.OK) return result;
        Option option = option(identity).orElseThrow();
        data.getCharacter().bindZanpakuto(identity);
        data.getCharacter().setFirstZanpakutoChosen(true);
        Quest quest = QuestRegistry.getQuest(option.questKey());
        if (quest != null && data.getPlayerQuestData().getStatus(option.questKey()) == QuestStatus.NOT_STARTED)
            data.getPlayerQuestData().acceptQuest(option.questKey(), quest);
        return Result.OK;
    }

    /** Player-facing choice: same rules, then tells the player and syncs the character. */
    public static Result choose(ServerPlayer player, PlayerData data, String identity) {
        Result result = choose(data, identity);
        if (result != Result.OK) return result;
        Option option = option(identity).orElseThrow();
        transformSword(player, option);
        player.displayClientMessage(Component.translatable("message.bleachmod.first_zanpakuto.chosen",
                Component.translatable(sword(option).getDescriptionId())), false);
        if (QuestRegistry.getQuest(option.questKey()) != null)
            NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.START, option.questKey(), -1, 0, 0), player);
        SyncHelper.full(player);
        SyncHelper.progression(player);
        SyncHelper.appearance(player);
        return result;
    }

    /**
     * The single server entry point that opens the Inner World. Today the K screen asks for it; a later trigger
     * (a Jinzen meditation) only has to call this method. Validates on the server, then sends the choice screen.
     */
    public static boolean openInnerWorld(ServerPlayer player) {
        PlayerData data = com.bleachmod.common.data.PlayerCapability.get(player).orElse(null);
        if (!isPending(data)) return false;
        NetworkHandler.sendToPlayer(new com.bleachmod.common.network.s2c.OpenFirstZanpakutoScreenS2C(), player);
        return true;
    }

    /** Called when a quest finishes: opening quest of a character that still has to choose. */
    public static void onQuestCompleted(ServerPlayer player, PlayerData data, String questKey) {
        if (OPENING_QUEST.equals(questKey) && isPending(data))
            player.displayClientMessage(Component.translatable("message.bleachmod.first_zanpakuto.open"), false);
    }

    public static Item sword(Option option) { return option.sword().get(); }

    /**
     * The Asauchi the player carries becomes the chosen Zanpakuto, in the same slot (main hand first, then off hand, then
     * the inventory). Only one Asauchi changes. A player who lost the Asauchi gets the new sword anyway: the soul formed it.
     */
    public static void transformSword(net.minecraft.world.entity.player.Player player, Option option) {
        Item asauchi = ModItems.ASAUCHI.get();
        net.minecraft.world.item.ItemStack sword = new net.minecraft.world.item.ItemStack(sword(option));
        var inventory = player.getInventory();
        int slot = -1;
        if (player.getMainHandItem().is(asauchi)) slot = inventory.selected;
        else if (player.getOffhandItem().is(asauchi)) {
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, sword);
            return;
        } else {
            for (int i = 0; i < inventory.items.size() && slot < 0; i++) if (inventory.items.get(i).is(asauchi)) slot = i;
        }
        if (slot >= 0) {
            net.minecraft.world.item.ItemStack old = inventory.items.get(slot);
            if (old.hasCustomHoverName()) sword.setHoverName(old.getHoverName());
            if (old.getCount() > 1) { old.shrink(1); if (!inventory.add(sword)) player.drop(sword, false); }
            else inventory.items.set(slot, sword);
            return;
        }
        if (!inventory.add(sword)) player.drop(sword, false);
    }
}
