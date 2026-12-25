package com.bleachmod.client.gui.mission;

import com.bleachmod.common.quest.QuestTimeline;
import net.minecraft.network.chat.Component;

/**
 * One mission on a line, ready to draw. {@code x}/{@code y} are the centre in art pixels inside the canvas.
 *
 * @param key    quest key, or empty for a point that cannot be chosen ("?")
 * @param number what the point shows ("6", "S", "?")
 * @param side   a filler or original mission off the main line (diamond instead of orb)
 * @param label  where the name goes
 */
public record MissionNode(String key, String number, Component name, QuestTimeline.State state, boolean side, int x, int y, Label label) {
    /** BELOW_LOW is the second row of names, so that neighbours do not touch. */
    public enum Label { BELOW, BELOW_LOW, ABOVE }

    /** Half the clickable box of a point. */
    public static final int REACH = 26;

    public boolean contains(double px, double py) { return Math.abs(px - x) <= REACH && Math.abs(py - y) <= REACH; }

    /** The one the flame marks: accepted, or finished with a reward waiting. */
    public boolean current() { return state == QuestTimeline.State.ACCEPTED || state == QuestTimeline.State.CLAIMABLE; }
}
