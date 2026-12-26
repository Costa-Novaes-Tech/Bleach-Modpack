package com.bleachmod.client.flow;

import com.bleachmod.common.visual.*;
import java.util.Random;

/** One flow: its path and its pieces, in flat arrays so a frame allocates nothing. */
final class FlowBody {
    final FlowPath path; final double radius, length, born, shedRate; double lastShed, lastRest = -1e9; final int count;
    final float[] q, cos, sin, rad, slip, spin, phase, size, skip; final byte[] sprite;

    FlowBody(FlowStage.Body plan, Random r) {
        path = plan.path(); radius = plan.radius(); length = plan.length(); count = plan.pieces(); born = lastShed = path.t0; shedRate = radius * 3;
        q = new float[count]; cos = new float[count]; sin = new float[count]; rad = new float[count]; slip = new float[count]; spin = new float[count]; phase = new float[count]; size = new float[count]; skip = new float[count]; sprite = new byte[count];
        for (int i = 0; i < count; i++) { // three braided strands plus loose filling; the core fills the inside, so pieces live on the shell
            q[i] = r.nextFloat(); boolean strand = r.nextFloat() < .55F; double a = strand ? r.nextInt(3) * 2.094 + r.nextGaussian() * .36 : r.nextFloat() * 6.283;
            cos[i] = (float) Math.cos(a); sin[i] = (float) Math.sin(a); rad[i] = strand ? .7F + .34F * r.nextFloat() : .5F + .68F * (float) Math.sqrt(r.nextFloat());
            slip[i] = .0035F + .006F * r.nextFloat(); spin[i] = (r.nextFloat() - .5F) * .9F; phase[i] = r.nextFloat() * 6.283F; size[i] = .8F + .55F * r.nextFloat(); skip[i] = r.nextFloat(); sprite[i] = (byte) r.nextInt(4);
        }
    }
}
