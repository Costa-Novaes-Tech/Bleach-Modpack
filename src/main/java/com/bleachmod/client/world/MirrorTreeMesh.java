package com.bleachmod.client.world;

import com.bleachmod.common.world.mirror.MirrorWorld;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.*;
import java.util.Map;

/** A tree of the avenue turned into a mesh, with the very models, textures and shadows of its blocks: what is seen in the water, and what comes apart into petals. */
final class MirrorTreeMesh {
    private MirrorTreeMesh() { }

    /** The alpha of each face is its own number, from 0 to 1, by which it leaves. */
    static void build(int variant, VertexConsumer to) {
        var tree = MirrorWorld.tree(variant); var alone = new Alone(tree, Minecraft.getInstance().level); var faces = new Faces(tree, to); var pose = new PoseStack(); var random = RandomSource.create(); var blocks = Minecraft.getInstance().getBlockRenderer();
        tree.forEach((at, state) -> { faces.at = at; random.setSeed(state.getSeed(at)); blocks.renderBatched(state, at, alone, pose, faces, true, random); });
    }
    /** The tree in an empty world, lit like the real one. */
    private record Alone(Map<BlockPos, BlockState> tree, BlockAndTintGetter world) implements BlockAndTintGetter {
        @Override public float getShade(Direction way, boolean shade) { return world.getShade(way, shade); }
        @Override public LevelLightEngine getLightEngine() { return world.getLightEngine(); }
        @Override public int getBlockTint(BlockPos at, ColorResolver resolver) { return -1; }
        @Override public BlockEntity getBlockEntity(BlockPos at) { return null; }
        @Override public BlockState getBlockState(BlockPos at) { return tree.getOrDefault(at, Blocks.AIR.defaultBlockState()); }
        @Override public FluidState getFluidState(BlockPos at) { return Fluids.EMPTY.defaultFluidState(); }
        @Override public int getHeight() { return world.getHeight(); }
        @Override public int getMinBuildHeight() { return world.getMinBuildHeight(); }
    }
    private static final class Faces implements VertexConsumer {
        private final Map<BlockPos, BlockState> tree; private final VertexConsumer to; private BlockPos at; private int count;
        Faces(Map<BlockPos, BlockState> tree, VertexConsumer to) { this.tree = tree; this.to = to; }
        @Override public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] light, float r, float g, float b, int[] map, int overlay, boolean own) { put(quad, light); }
        @Override public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] light, float r, float g, float b, float a, int[] map, int overlay, boolean own) { put(quad, light); }
        private void put(BakedQuad quad, float[] light) {
            if (tree.containsKey(at.relative(quad.getDirection()))) return; // a face between two leaves is never seen from outside
            var data = quad.getVertices(); float own = ((++count * 0x9E3779B9) >>> 24) / 255F; int size = data.length / 4;
            for (int i = 0; i < 4; i++) { int o = i * size; to.vertex(at.getX() + Float.intBitsToFloat(data[o]), at.getY() + Float.intBitsToFloat(data[o + 1]), at.getZ() + Float.intBitsToFloat(data[o + 2])).color(light[i], light[i], light[i], own).uv(Float.intBitsToFloat(data[o + 4]), Float.intBitsToFloat(data[o + 5])).endVertex(); }
        }
        @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() { }
        @Override public void defaultColor(int r, int g, int b, int a) { }
        @Override public void unsetDefaultColor() { }
    }
}
