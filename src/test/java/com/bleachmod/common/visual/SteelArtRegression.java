package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.network.s2c.SenbonArtS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.stream.IntStream;

/** The wire of the sealed Senbonzakura. */
public final class SteelArtRegression {
    private SteelArtRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    public static void packets() {
        var at = new Vec3(1.5, 64, -3); var to = at.add(3, 0, 9);
        for (int task = SenbonArtS2C.CUT; task <= SenbonArtS2C.END; task++) {
            var m = new SenbonArtS2C(9, 4, task, 12, at, to, -97.5F, 1, List.of(3, 8)); yes(m.valid(), "Refused " + task);
            var b = new FriendlyByteBuf(Unpooled.buffer()); try { SenbonArtS2C.encode(m, b); yes(m.equals(SenbonArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + task); } finally { b.release(); }
            yes(m.state() == task <= SenbonArtS2C.STILL, "State or event " + task);
        }
        var many = IntStream.range(0, SenbonArtS2C.MAX_TARGETS).boxed().toList();
        yes(new SenbonArtS2C(1, 4, SenbonArtS2C.TENDON, 12, at, at, 0, 60, many).valid() && new SenbonArtS2C(1, 0, SenbonArtS2C.END, SenbonArtS2C.MAX_AGE, at, at.add(64, 0, 0), 180, 0, List.of()).valid(), "Refused the limits");
        for (var bad : List.of(new SenbonArtS2C(0, 4, 0, 0, at, at, 0, 0, List.of()), new SenbonArtS2C(1, -1, 0, 0, at, at, 0, 0, List.of()), new SenbonArtS2C(1, 4, -1, 0, at, at, 0, 0, List.of()),
                new SenbonArtS2C(1, 4, SenbonArtS2C.END + 1, 0, at, at, 0, 0, List.of()), new SenbonArtS2C(1, 4, 0, -1, at, at, 0, 0, List.of()), new SenbonArtS2C(1, 4, 0, SenbonArtS2C.MAX_AGE + 1, at, at, 0, 0, List.of()),
                new SenbonArtS2C(1, 4, 0, 0, at, at.add(65, 0, 0), 0, 0, List.of()), new SenbonArtS2C(1, 4, 0, 0, at, new Vec3(Double.NaN, 0, 0), 0, 0, List.of()), new SenbonArtS2C(1, 4, 0, 0, new Vec3(0, Double.POSITIVE_INFINITY, 0), at, 0, 0, List.of()),
                new SenbonArtS2C(1, 4, 0, 0, at, at, Float.NaN, 0, List.of()), new SenbonArtS2C(1, 4, 0, 0, at, at, 0, -1, List.of()), new SenbonArtS2C(1, 4, 0, 0, at, at, 0, 61, List.of()), new SenbonArtS2C(1, 4, 0, 0, at, at, 0, Float.NaN, List.of()),
                new SenbonArtS2C(1, 4, 0, 0, at, at, 0, 0, List.of(-1)), new SenbonArtS2C(1, 4, 0, 0, at, at, 0, 0, List.of(5, 5)), new SenbonArtS2C(1, 4, 0, 0, at, at, 0, 0, IntStream.range(0, SenbonArtS2C.MAX_TARGETS + 1).boxed().toList())))
            yes(!bad.valid(), "Accepted " + bad);
        var tooMany = new FriendlyByteBuf(Unpooled.buffer());
        try {
            SenbonArtS2C.encode(new SenbonArtS2C(1, 4, 0, 0, at, at, 0, 0, IntStream.range(0, SenbonArtS2C.MAX_TARGETS + 1).boxed().toList()), tooMany);
            boolean refused = false; try { SenbonArtS2C.decode(tooMany); } catch (io.netty.handler.codec.DecoderException e) { refused = true; } yes(refused, "Read more targets than the limit");
        } finally { tooMany.release(); }
    }

    /** All the sculpted pieces share one list: a name used twice would put the piece of one sword in the art of another. */
    public static void meshNames() {
        var seen = new java.util.HashMap<String, String>(); var folder = java.nio.file.Path.of("src/main/resources/assets/bleachmod/kido");
        try (var files = java.nio.file.Files.list(folder)) {
            for (var file : files.filter(f -> f.toString().endsWith(".kdm")).sorted().toList()) try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(new java.util.zip.GZIPInputStream(java.nio.file.Files.newInputStream(file)).readAllBytes()))) {
                yes(in.readInt() == 0x4B444D31, "Not a mesh file: " + file);
                for (int k = in.readUnsignedShort(); k > 0; k--) { var name = new String(in.readNBytes(in.readUnsignedByte()), java.nio.charset.StandardCharsets.US_ASCII); int points = in.readUnsignedShort(), faces = in.readUnsignedShort(); in.skipNBytes(24 + points * 17L + faces * 8L); var other = seen.put(name, file.getFileName().toString()); yes(other == null, name + " is in " + other + " and in " + file.getFileName()); }
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        yes(seen.size() > 50 && seen.containsKey("sb_fan"), "The pieces were not read: " + seen.size());
    }

    public static void warningMotif() {
        var circle = WarningArea.circle(5).between(-3, 3); var at = new Vec3(1.5, 64, -3);
        var steel = new AreaWarningS2C(7, 3, 8, circle, at, .3F, 0, 12, 0, 0, true); yes(AreaWarningS2C.STEEL == 8 && steel.valid(), "Refused the steel warning");
        var b = new FriendlyByteBuf(Unpooled.buffer()); try { AreaWarningS2C.encode(steel, b); yes(steel.equals(AreaWarningS2C.decode(b)) && b.readableBytes() == 0, "The warning changed on the way"); } finally { b.release(); }
        yes(!new AreaWarningS2C(7, 3, 9, circle, at, .3F, 0, 12, 0, 0, true).valid(), "Accepted an unknown motif");
    }
}
