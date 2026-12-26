package agulha;
import com.bleachmod.client.world.sewn.*; import com.bleachmod.common.world.sewn.SewnScene; import java.util.*; import java.lang.Math;
/** What has to be true at every moment, measured on the same points that are drawn. */
final class Prova {
    public static void main(String[] a) throws Exception {
        Cena.doll = Cena.read(Cena.REPO + "entity/spirit/benihime.png");
        // The checks of the mod that depend on the clock.
        SewnScene.NOVO = true; String fail = ""; for (int i = SewnRoom.FLOOR_STITCHES; i < SewnRoom.STITCHES; i++) { var at = SewnRoom.stitch(i); double h = Math.asin(Math.min(1, (at[1] + .6) / 86)); for (int t = 0; t <= 80; t++) if (!(SewnScene.loose(i, SewnRoom.STITCHES, t) >= .99 || SewnRoom.opening(h, t) < .06)) fail += " ponto" + i + "@" + t; }
        for (int t = 0; t < 80; t++) if (SewnScene.lift(t + 1) - SewnScene.lift(t) >= .06) fail += " salto@" + t; System.out.println("regressoes do relogio:" + (fail.isEmpty() ? " ok" : fail));
        for (boolean novo : new boolean[]{false, true}) for (var kind : Cena.Kind.values()) {
            var c = new Cena(novo); var to = new Tela(8, 8, 0); to.look(0, 1.62, 1, 0, 8, -13, 70); c.room = c.floor = c.showDoll = false; int cross = 0, frames = 0, cloth = 0, samples = 0; double jump = 0, jumpAt = 0, eyeMove = 0, tip = 0; int most = 0, first = -1; double[] before = null; double minFoot = 9; StringBuilder when = new StringBuilder();
            double end = kind == Cena.Kind.ARRIVAL ? 124 : kind == Cena.Kind.NAME ? 80 : 130; for (double age = 0; age <= end; age += .5) {
                c.at(kind, age, age); c.draw(to); frames++; int bad = 0; var lines = c.strands; for (int i = 0; i < Math.min(2, lines.size()); i++) bad += Fio.crossing(lines.get(i), c.needle, .055); if (bad > 0) { cross++; samples += bad; if (when.length() < 60) when.append(age).append(' '); } most = Math.max(most, c.points);
                double[] eye = Fio.at(c.needle, 0, 17.3, 0), foot = Fio.at(c.needle, 0, 0, 0); if (before != null) { double d = Fio.dist(eye, before); if (d > jump) { jump = d; jumpAt = age; } } before = eye;
                if (kind == Cena.Kind.ARRIVAL && age < 124 && lines.size() > 1 && age > 28 && cloth(lines.get(0), age) > 0) { cloth++; if (novo) System.out.print(age + " "); }
            }
            System.out.printf("%s %s: quadros %d | fio dentro do aco em %d (%d amostras) %s | fio dentro do pano em %d | maior passo do olho %.3f em %.1f | pontos %d%n", novo ? "DEPOIS" : "ANTES ", kind, frames, cross, samples, when, cloth, jump, jumpAt, most);
        }
    }
    /** Whether a strand goes through a face of the real cloth. */
    static int cloth(double[][] p, double age) { double[] fist = p[p.length - 1];
        var quads = new ArrayList<double[][]>(); var q = new double[4][]; int[] n = {0}; new SewnCloth((x, y, z, c) -> { q[n[0]++] = new double[]{x + SewnScene.CLOTH_X, y, z + SewnScene.CLOTH_Z}; if (n[0] == 4) { n[0] = 0; quads.add(q.clone()); } }, SewnScene.tall(age), SewnScene.slit(age), 1, age, 1, 0, 9).build(); int hit = 0;
        for (int i = 1; i < p.length; i++) for (var f : quads) if (Fio.dist(p[i], fist) > .35 && (tri(p[i - 1], p[i], f[0], f[1], f[2]) || tri(p[i - 1], p[i], f[0], f[2], f[3]))) hit++; return hit;
    }
    static boolean tri(double[] o, double[] e, double[] a, double[] b, double[] c) { double[] d = sub(e, o), u = sub(b, a), v = sub(c, a), h = x(d, v); double k = dot(u, h); if (Math.abs(k) < 1e-12) return false; double[] s = sub(o, a); double m = dot(s, h) / k; if (m < 0 || m > 1) return false; double[] q = x(s, u); double w = dot(d, q) / k; if (w < 0 || m + w > 1) return false; double t = dot(v, q) / k; return t > 0 && t < 1; }
    static double[] sub(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; } static double[] x(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; } static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
}
