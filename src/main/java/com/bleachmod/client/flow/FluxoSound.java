package com.bleachmod.client.flow;

import com.mojang.logging.LogUtils;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.SOFTHRTF;
import org.lwjgl.openal.SOFTLoopback;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The sound of the recordings. The game's own mixer renders exactly one video frame of sound at a time, so it stays in step
 * with the virtual clock; nothing reaches the speakers and the volume of the computer does not matter.
 */
public final class FluxoSound {
    static final int RATE = 48000;
    private static volatile long device;
    private static OutputStream out; private static Path raw;
    private static double owed; private static long written, loudest;
    private static short[] mix = new short[0];
    private FluxoSound() { }

    public static long open() {
        long d = SOFTLoopback.alcLoopbackOpenDeviceSOFT((CharSequence) null);
        if (d == 0) LogUtils.getLogger().error("FLUXO sound: this OpenAL has no loopback device");
        return d;
    }

    public static long context(long d) {
        long c = ALC10.alcCreateContext(d, new int[]{SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT, SOFTLoopback.ALC_STEREO_SOFT,
                SOFTLoopback.ALC_FORMAT_TYPE_SOFT, SOFTLoopback.ALC_SHORT_SOFT, ALC10.ALC_FREQUENCY, RATE, SOFTHRTF.ALC_HRTF_SOFT, ALC10.ALC_FALSE, 0});
        device = c == 0 ? 0 : d;
        LogUtils.getLogger().info("FLUXO sound {} at {} Hz", c == 0 ? "FAILED" : "in memory", RATE);
        return c;
    }

    static boolean on() { return device != 0; }

    /** Between cases: time passes for the sounds, so none is left over for the next recording. */
    static void discard(double seconds) { render(seconds); }

    static void begin(Path file) throws IOException {
        if (!on()) return;
        raw = file; out = new BufferedOutputStream(Files.newOutputStream(file), 1 << 16); owed = 0; written = 0; loudest = 0;
    }

    static void frame(double seconds) {
        int n = render(seconds); if (out == null || n == 0) return;
        byte[] b = new byte[n * 4]; ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(mix, 0, n * 2);
        for (int i = 0; i < n * 2; i++) loudest = Math.max(loudest, Math.abs(mix[i]));
        try { out.write(b); written += n; } catch (IOException e) { LogUtils.getLogger().error("FLUXO sound", e); }
    }

    /** Joins the sound to the finished video, without encoding the picture again. */
    static void end(Path video, String name) throws IOException, InterruptedException {
        if (out == null) return;
        out.close(); out = null; Path whole = video.resolveSibling(name + ".som.mp4");
        int code = new ProcessBuilder(List.of("ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-i", video.toString(), "-f", "s16le", "-ar", "" + RATE, "-ac", "2", "-i", raw.toString(),
                "-map", "0:v", "-map", "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", whole.toString())).inheritIO().start().waitFor();
        if (code == 0) { Files.move(whole, video, java.nio.file.StandardCopyOption.REPLACE_EXISTING); Files.delete(raw); }
        LogUtils.getLogger().info("FLUXO sound {} seconds={} peak={} joined={}", name, String.format(java.util.Locale.ROOT, "%.2f", written / (double) RATE), loudest, code == 0);
    }

    private static int render(double seconds) {
        if (!on()) return 0;
        owed += seconds * RATE; int n = (int) owed; owed -= n; if (n <= 0) return 0;
        if (mix.length < n * 2) mix = new short[n * 2];
        SOFTLoopback.alcRenderSamplesSOFT(device, mix, n); return n;
    }
}
