package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.mojang.logging.LogUtils;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * The sculpted pieces of the Kido and of the sealed sword arts: small files, read once, kept as plain arrays. Each vertex has a place, a normal, a texture place and four channels: how hot it is, what of it is left last when it tears, how much it trembles, and how wide its outline is.
 * A mesh asked for before the file is read, or that is not in it, is empty: it draws nothing.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class KidoMesh {
    /** One for each Zanpakuto; a name belongs to one of them only. */
    private static final List<String> FILES = List.of("benihime", "senbonzakura", "hyorinmaru", "hyorinmaru_shikai", "hyorinmaru_bankai", "hyorinmaru_crescent", "hyorinmaru_dragon", "ryujin", "nozarashi"); private static final Map<String, KidoMesh> ALL = new HashMap<>(); static int largest = 1024;
    final String name; int vertices, quads; float[] at = {}, normal = {}, uv = {}, heat = {}, last = {}, flex = {}, ink = {}; int[] corners = {};
    private KidoMesh(String name) { this.name = name; }

    /** Always the same object for a name, so it may be kept in a constant: a reload of the resources fills it again. */
    public static KidoMesh of(String name) { return ALL.computeIfAbsent(name, KidoMesh::new); }
    /** A piece of its own, with the same faces, to be moved point by point: for what lies on the ground of one place. */
    KidoMesh copy() { var m = new KidoMesh(name); m.vertices = vertices; m.quads = quads; m.at = at.clone(); m.normal = normal; m.uv = uv; m.heat = heat; m.last = last.clone(); m.flex = flex; m.ink = ink; m.corners = corners; return m; }
    static KidoMesh[] of(String name, int many) { var all = new KidoMesh[many]; for (int i = 0; i < many; i++) all[i] = of(name + i); return all; }

    @SubscribeEvent public static void listen(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener(new SimplePreparableReloadListener<List<byte[]>>() {
            @Override protected List<byte[]> prepare(ResourceManager from, ProfilerFiller p) { var all = new ArrayList<byte[]>(); for (String file : FILES) try (var in = new GZIPInputStream(from.open(Reference.id("kido/" + file + ".kdm")))) { all.add(in.readAllBytes()); } catch (IOException error) { LogUtils.getLogger().warn("Kido meshes of {} unavailable", file, error); } return all; }
            @Override protected void apply(List<byte[]> all, ResourceManager from, ProfilerFiller p) { for (var data : all) try { read(data); } catch (IOException | RuntimeException error) { LogUtils.getLogger().warn("Kido meshes unreadable", error); } }
        });
    }
    private static void read(byte[] data) throws IOException {
        if (data.length == 0) return; var in = new DataInputStream(new ByteArrayInputStream(data)); if (in.readInt() != 0x4B444D31) throw new IOException("not a KDM1 file");
        for (int k = in.readUnsignedShort(); k > 0; k--) {
            var m = of(new String(in.readNBytes(in.readUnsignedByte()), java.nio.charset.StandardCharsets.US_ASCII)); int n = in.readUnsignedShort(), q = in.readUnsignedShort(); float[] low = new float[3], size = new float[3]; for (int i = 0; i < 3; i++) low[i] = in.readFloat(); for (int i = 0; i < 3; i++) size[i] = in.readFloat();
            float[] at = new float[n * 3], uv = new float[n * 2], normal = new float[n * 3], heat = new float[n], last = new float[n], flex = new float[n], ink = new float[n]; int[] corners = new int[q * 4];
            for (int i = 0; i < at.length; i++) at[i] = low[i % 3] + in.readUnsignedShort() / 65535F * size[i % 3]; for (int i = 0; i < uv.length; i++) uv[i] = in.readShort() / 1024F; for (int i = 0; i < normal.length; i++) normal[i] = in.readByte() / 127F;
            for (int i = 0; i < n; i++) { heat[i] = in.readUnsignedByte() / 255F; last[i] = in.readUnsignedByte() / 255F; flex[i] = in.readUnsignedByte() / 255F; ink[i] = in.readUnsignedByte() / 255F; } for (int i = 0; i < corners.length; i++) { corners[i] = in.readUnsignedShort(); if (corners[i] >= n) throw new IOException("corner out of " + m.name); }
            m.at = at; m.uv = uv; m.normal = normal; m.heat = heat; m.last = last; m.flex = flex; m.ink = ink; m.corners = corners; m.vertices = n; m.quads = q; largest = Math.max(largest, n);
        }
    }
}
