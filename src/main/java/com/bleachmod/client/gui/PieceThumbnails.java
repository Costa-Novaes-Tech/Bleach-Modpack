package com.bleachmod.client.gui;

import com.bleachmod.client.appearance.SkinCompositor;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Small flat fronts of catalog pieces, cut straight out of their layer textures (nothing is composed). Quads are gathered
 * and drawn once per texture; a texture is loaded when first shown and released with the screen.
 */
final class PieceThumbnails {
    /** Position in the front view, position in the 64x64 skin, size, all in skin pixels. */
    private record Part(int x, int y, int u, int v, int w, int h) {}

    private static final List<Part> HEAD = List.of(new Part(0, 0, 8, 8, 8, 8));
    private static final List<Part> HEAD_OUTER = List.of(new Part(0, 0, 40, 8, 8, 8));
    private static final List<Part> CHEST = List.of(new Part(4, 0, 20, 20, 8, 12), new Part(0, 0, 44, 20, 4, 12), new Part(12, 0, 36, 52, 4, 12));
    private static final List<Part> CHEST_OUTER = List.of(new Part(4, 0, 20, 36, 8, 12), new Part(0, 0, 44, 36, 4, 12), new Part(12, 0, 52, 52, 4, 12));

    private record Key(int order, ResourceLocation texture) implements Comparable<Key> {
        @Override
        public int compareTo(Key other) {
            return order != other.order ? Integer.compare(order, other.order) : texture.compareTo(other.texture);
        }
    }

    private record Quad(float x, float y, float w, float h, Part part, int rgb) {}

    private final Map<Key, List<Quad>> quads = new TreeMap<>();
    private final Set<ResourceLocation> loaded = new HashSet<>();

    /**
     * Queues the front of {@code look} inside the box: the chest with the outfit, or else the head.
     * Base layers go first and outer layers after all of them, as on the model.
     */
    void add(AppearanceCatalog catalog, AppearanceData look, boolean chest, float x, float y, float w, float h) {
        float unitX = w / (chest ? 16F : 8F), unitY = h / (chest ? 12F : 8F);
        int category = 0;
        for (String name : chest ? new String[]{"base", "outfit"} : new String[]{"base", "eyes", "mouth", "hair"}) {
            category++;
            var piece = catalog.piece(look.piece(name)).orElse(null);
            if (piece == null) continue;
            for (int layer = 0; layer < piece.layers().size(); layer++) {
                var data = piece.layers().get(layer);
                int tint = SkinCompositor.tint(data.tint(), look, piece.defaultColor());
                ResourceLocation texture = new ResourceLocation(data.texture());
                for (int outer = 0; outer < 2; outer++) {
                    var parts = chest ? outer == 0 ? CHEST : CHEST_OUTER : outer == 0 ? HEAD : HEAD_OUTER;
                    var list = quads.computeIfAbsent(new Key(outer * 1000 + category * 10 + layer, texture), k -> new ArrayList<>());
                    for (Part part : parts)
                        list.add(new Quad(x + part.x() * unitX, y + part.y() * unitY, part.w() * unitX, part.h() * unitY,
                                part, tint < 0 ? 0xFFFFFF : tint));
                }
            }
        }
    }

    /** Draws what was queued, in the coordinates of the current pose. */
    void draw(GuiGraphics g) {
        if (quads.isEmpty()) return;
        g.flush();
        Matrix4f pose = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        quads.forEach((key, list) -> {
            RenderSystem.setShaderTexture(0, key.texture());
            loaded.add(key.texture());
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            for (Quad q : list) {
                int r = q.rgb >> 16 & 255, green = q.rgb >> 8 & 255, b = q.rgb & 255;
                float u0 = q.part.u() / 64F, u1 = (q.part.u() + q.part.w()) / 64F;
                float v0 = q.part.v() / 64F, v1 = (q.part.v() + q.part.h()) / 64F;
                buffer.vertex(pose, q.x, q.y, 0).color(r, green, b, 255).uv(u0, v0).endVertex();
                buffer.vertex(pose, q.x, q.y + q.h, 0).color(r, green, b, 255).uv(u0, v1).endVertex();
                buffer.vertex(pose, q.x + q.w, q.y + q.h, 0).color(r, green, b, 255).uv(u1, v1).endVertex();
                buffer.vertex(pose, q.x + q.w, q.y, 0).color(r, green, b, 255).uv(u1, v0).endVertex();
            }
            Tesselator.getInstance().end();
        });
        quads.clear();
    }

    void release() {
        loaded.forEach(Minecraft.getInstance().getTextureManager()::release);
        loaded.clear();
    }
}
