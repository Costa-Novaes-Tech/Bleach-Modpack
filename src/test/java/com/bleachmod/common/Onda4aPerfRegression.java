package com.bleachmod.common;

import com.bleachmod.client.model.SkinLayers3DMeshBuilder;

/**
 * Offline unit/regression checks for Onda 4A (Item 17 — Performance Optimizations):
 * - 2D Greedy Rectangle Meshing + 1D Exposed Rim Merging on SkinLayers3DMeshBuilder
 *   (verifies 8x8 solid patch collapses from 384 naive quads -> 5 quads, 98.7% reduction,
 *    and L-shaped cutout preserves exact exposed rims with zero interior hidden faces).
 */
public final class Onda4aPerfRegression {
    private Onda4aPerfRegression() { }

    public static void greedySkin3dMeshReduction() {
        // 1. Solid 8x8 opaque face (e.g. Hat / Jacket / Sleeve): naive = 64 * 6 = 384 quads; greedy = 1 outer + 4 rims = 5 quads!
        boolean[][] solid8x8 = new boolean[8][8];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) solid8x8[r][c] = true;
        }
        int solidQuads = SkinLayers3DMeshBuilder.greedyQuadCountForGrid(solid8x8);
        if (solidQuads != 5) {
            throw new AssertionError("Expected 5 greedy quads for solid 8x8 face (1 outer + 4 rims), got " + solidQuads);
        }

        // 2. L-shaped cutout (4x4 top-left + 4x4 bottom-left + 4x4 bottom-right = 48 pixels -> naive 288 quads; greedy = 2 outer + 6 rims = 8 quads!)
        boolean[][] lShape = new boolean[8][8];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                lShape[r][c] = (c < 4) || (r >= 4);
            }
        }
        int lQuads = SkinLayers3DMeshBuilder.greedyQuadCountForGrid(lShape);
        if (lQuads != 8) {
            throw new AssertionError("Expected 8 greedy quads for L-shape (2 outer + 6 exposed rims), got " + lQuads);
        }

        // 3. Single isolated pixel (1x1): 1 outer + 4 exposed rims = 5 quads (inner back face culled!)
        boolean[][] single = new boolean[4][4];
        single[1][2] = true;
        int singleQuads = SkinLayers3DMeshBuilder.greedyQuadCountForGrid(single);
        if (singleQuads != 5) {
            throw new AssertionError("Expected 5 quads for single pixel (1 outer + 4 rims, inner culled), got " + singleQuads);
        }
    }
}
