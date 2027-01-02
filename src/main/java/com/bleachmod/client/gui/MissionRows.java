package com.bleachmod.client.gui;

import com.bleachmod.client.gui.mission.MissionPaper;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestLine;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.quest.rewards.QuestReward;
import com.bleachmod.common.quest.rewards.TpsReward;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The lines of a mission parchment that the journal and the NPC talk screen write the same way. */
final class MissionRows {
    private MissionRows() {}

    /** {@code color} is the text colour; 0 keeps the ink. */
    static MissionPaper.Item objective(Quest q, QuestProgress p, QuestStatus status, int i, int color) {
        var o = q.getObjectives().get(i);
        int done = p == null ? 0 : p.getObjectiveProgress(i);
        int required = p == null ? o.getRequired() : p.getRequired(i, o.getRequired());
        boolean complete = status == QuestStatus.SUCCESS || done >= required;
        Component text = required > 1 ? o.describe().copy().append(" [" + Math.min(done, required) + "/" + required + "]") : o.describe();
        return new MissionPaper.Item(MissionPaper.Kind.OBJECTIVE, text,
                complete ? 1 : status == QuestStatus.FAILED && done < required ? 2 : 0, color);
    }

    /** The rewards of the catalog, marked when already claimed. A mutable list. */
    static List<MissionPaper.Item> prizes(Quest q, QuestProgress p) {
        List<MissionPaper.Item> items = new ArrayList<>();
        for (int i = 0; i < q.getRewards().size(); i++) {
            QuestReward reward = q.getRewards().get(i);
            boolean sp = reward instanceof TpsReward;
            Component text = sp ? Component.translatable("screen.bleachmod.character.sp", MenuTabs.number(((TpsReward) reward).getAmount()))
                    : reward.describe();
            items.add(new MissionPaper.Item(sp ? MissionPaper.Kind.SP : MissionPaper.Kind.TEXT,
                    claimed(text, p != null && p.isRewardClaimed(i)), 0));
        }
        return items;
    }

    /** Without a prize the mission says what it opens. */
    static MissionPaper.Item noPrize(Quest q) {
        return MissionPaper.Item.text(Component.translatable("screen.bleachmod.journal."
                + (q.getLine() == QuestLine.MAIN ? "advances" : "no_reward")));
    }

    static Component claimed(Component text, boolean claimed) {
        return claimed ? text.copy().append(" · ").append(Component.translatable("screen.bleachmod.journal.claimed")) : text;
    }
}
