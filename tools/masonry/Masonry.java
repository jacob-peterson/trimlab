import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.stream.IntStream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.FileImageOutputStream;

public class Masonry {
    static final double WIDE = 128, TALL = 96;
    static final int OUT = 12, OVER = 2, PPI = OUT * OVER, BORDER = 16;
    static final int W = (int) (WIDE * PPI), H = (int) (TALL * PPI);

    record Stone(double x, double y, double w, double h, int id) {}

    static final class Hit { double height; double r, g, b; double rough = 1; }

    interface Material { void at(double x, double y, Hit out); }

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0]);
        Set<String> only = new HashSet<>(Arrays.asList(a).subList(1, a.length));
        Map<String, Material> all = new LinkedHashMap<>();
        all.put("red_brick", new Brick(Brick.Look.RED));
        all.put("whitewashed_brick", new Brick(Brick.Look.WHITEWASHED));
        all.put("painted_brick", new Brick(Brick.Look.PAINTED));
        all.put("stacked_stone", new Stacked());
        all.put("fieldstone", new Field());
        all.put("limestone", new Lime());
        for (var e : all.entrySet())
            if (only.isEmpty() || only.contains(e.getKey()))
            {
                BufferedImage full = render(e.getValue());
                save(full, new File(dir, e.getKey() + ".jpg"));
                save(halved(full), new File(dir, e.getKey() + "_small.jpg"));
                System.out.println(e.getKey() + " averages " + average(full));
            }
    }

    static BufferedImage halved(BufferedImage full) {
        BufferedImage half = new BufferedImage(full.getWidth() / 2, full.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < half.getHeight(); y++) for (int x = 0; x < half.getWidth(); x++) {
            int rgb = 0;
            for (int shift = 16; shift >= 0; shift -= 8) {
                double sum = 0;
                for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++) sum += linear((full.getRGB(2 * x + i, 2 * y + j) >> shift & 255) / 255.);
                rgb |= (int) Math.round(255 * srgb(sum / 4)) << shift;
            }
            half.setRGB(x, y, rgb);
        }
        return half;
    }

    static String average(BufferedImage image) {
        double[] sum = new double[3];
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++)
            for (int k = 0; k < 3; k++) sum[k] += image.getRGB(x, y) >> 16 - 8 * k & 255;
        int n = image.getWidth() * image.getHeight();
        return String.format("%02X%02X%02X", Math.round(sum[0] / n), Math.round(sum[1] / n), Math.round(sum[2] / n));
    }

    static void save(BufferedImage image, File file) throws Exception {
        var writer = ImageIO.getImageWritersByFormatName("jpg").next();
        var quality = writer.getDefaultWriteParam();
        quality.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        quality.setCompressionQuality(.86f);
        try (var out = new FileImageOutputStream(file)) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), quality);
        }
    }

    static BufferedImage render(Material m) {
        float[] h = new float[W * H];
        float[][] c = new float[3][W * H];
        IntStream.range(0, H).parallel().forEach(py -> {
            Hit hit = new Hit();
            for (int px = 0; px < W; px++) {
                m.at((px + .5) / PPI, (py + .5) / PPI, hit);
                int i = py * W + px;
                h[i] = (float) hit.height;
                c[0][i] = (float) hit.r; c[1][i] = (float) hit.g; c[2][i] = (float) hit.b;
            }
        });
        float[] near = blur(h, (int) (PPI * .16)), far = blur(h, (int) (PPI * .7));
        float[][] lit = new float[3][W * H];
        double lx = -.38, ly = -.62, lz = .69;
        IntStream.range(0, H).parallel().forEach(y -> {
            for (int x = 0; x < W; x++) {
                int i = y * W + x;
                double dx = (at(h, x + 1, y) - at(h, x - 1, y)) * PPI / 2, dy = (at(h, x, y + 1) - at(h, x, y - 1)) * PPI / 2;
                double n = 1 / Math.sqrt(dx * dx + dy * dy + 1);
                double diffuse = Math.max(0, (-dx * lx - dy * ly + lz) * n) / lz;
                double shadow = 0;
                for (int k = 1; k <= PPI; k += 1 + k / 8) {
                    double rise = at(h, x + (int) Math.round(lx / -ly * k), y - k) - h[i] - k * 1.05 / PPI;
                    shadow = Math.max(shadow, clamp(rise * 9));
                }
                double open = 1 - clamp((near[i] - h[i]) * 1.9) * .55;
                open *= 1 - clamp((far[i] - h[i]) * 1.1) * .5;
                double light = open * .5 + Math.min(1.75, diffuse) * (1 - shadow * .85) * .5 * (.55 + .45 * open);
                for (int k = 0; k < 3; k++) lit[k][i] = (float) (c[k][i] * light);
            }
        });
        int w = W / OVER, t = H / OVER;
        BufferedImage img = new BufferedImage(w + 2 * BORDER, t + 2 * BORDER, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
            int sx = Math.floorMod(x - BORDER, w) * OVER, sy = Math.floorMod(y - BORDER, t) * OVER, rgb = 0;
            for (int k = 0; k < 3; k++) {
                double sum = 0;
                for (int j = 0; j < OVER; j++) for (int i = 0; i < OVER; i++) sum += lit[k][(sy + j) * W + sx + i];
                rgb = rgb << 8 | (int) Math.round(255 * srgb(clamp(sum / OVER / OVER)));
            }
            img.setRGB(x, y, rgb);
        }
        return img;
    }

    static float at(float[] f, int x, int y) { return f[Math.floorMod(y, H) * W + Math.floorMod(x, W)]; }

    static float[] blur(float[] f, int r) {
        float[] a = f;
        for (int pass = 0; pass < 2; pass++) {
            float[] in = a, mid = new float[W * H], out = new float[W * H];
            IntStream.range(0, H).parallel().forEach(y -> {
                double s = 0;
                for (int k = -r; k <= r; k++) s += at(in, k, y);
                for (int x = 0; x < W; x++) { mid[y * W + x] = (float) (s / (2 * r + 1)); s += at(in, x + r + 1, y) - at(in, x - r, y); }
            });
            IntStream.range(0, W).parallel().forEach(x -> {
                double s = 0;
                for (int k = -r; k <= r; k++) s += at(mid, x, k);
                for (int y = 0; y < H; y++) { out[y * W + x] = (float) (s / (2 * r + 1)); s += at(mid, x, y + r + 1) - at(mid, x, y - r); }
            });
            a = out;
        }
        return a;
    }

    static double hash(long a, long b, long s) {
        long v = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ s * 0x165667B19E3779F9L;
        v ^= v >>> 32; v *= 0xD6E8FEB86659FD93L; v ^= v >>> 32; v *= 0xD6E8FEB86659FD93L; v ^= v >>> 32;
        return (v >>> 11) * 0x1.0p-53;
    }
    static double noise(double x, double y, int nx, int ny, long seed) {
        x = x / WIDE * nx; y = y / TALL * ny;
        long ix = (long) Math.floor(x), iy = (long) Math.floor(y);
        double fx = x - ix, fy = y - iy, u = fx * fx * fx * (fx * (fx * 6 - 15) + 10), v = fy * fy * fy * (fy * (fy * 6 - 15) + 10);
        double a = grad(ix, iy, nx, ny, seed, fx, fy), b = grad(ix + 1, iy, nx, ny, seed, fx - 1, fy);
        double c = grad(ix, iy + 1, nx, ny, seed, fx, fy - 1), d = grad(ix + 1, iy + 1, nx, ny, seed, fx - 1, fy - 1);
        return 1.5 * (a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v);
    }
    static double grad(long ix, long iy, int nx, int ny, long seed, double fx, double fy) {
        double t = 2 * Math.PI * hash(Math.floorMod(ix, (long) nx), Math.floorMod(iy, (long) ny), seed);
        return Math.cos(t) * fx + Math.sin(t) * fy;
    }
    static double fbm(double x, double y, double size, double stretch, int octaves, long seed) {
        double sum = 0, amp = 1, total = 0;
        for (int o = 0; o < octaves; o++) {
            sum += amp * noise(x, y, Math.max(1, (int) Math.round(WIDE / size / stretch * (1 << o))), Math.max(1, (int) Math.round(TALL / size * (1 << o))), seed + o * 101);
            total += amp; amp *= .55;
        }
        return sum / total;
    }
    static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static double step(double a, double b, double v) { v = clamp((v - a) / (b - a)); return v * v * (3 - 2 * v); }
    static double srgb(double v) { return v <= .0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - .055; }
    static double linear(double v) { return v <= .04045 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4); }
    static double[] rgb(int hex) { return new double[] {linear((hex >> 16 & 255) / 255.), linear((hex >> 8 & 255) / 255.), linear((hex & 255) / 255.)}; }
    static double[][] palette(int... hex) { return Arrays.stream(hex).mapToObj(Masonry::rgb).toArray(double[][]::new); }
    static void set(Hit o, double[] c) { o.r = c[0]; o.g = c[1]; o.b = c[2]; }
    static void mix(Hit o, double[] c, double t) { t = clamp(t); o.r += (c[0] - o.r) * t; o.g += (c[1] - o.g) * t; o.b += (c[2] - o.b) * t; }
    static void scale(Hit o, double s) { o.r *= s; o.g *= s; o.b *= s; }
    static double inside(double x, double y, double w, double h, double r) {
        double qx = Math.abs(x) - w / 2 + r, qy = Math.abs(y) - h / 2 + r;
        return r - Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) - Math.min(Math.max(qx, qy), 0);
    }
    static double wrap(double d, double period) { return d - period * Math.rint(d / period); }

    static void mortar(Hit o, double x, double y, double[] color, double depth) {
        double sand = fbm(x, y, .16, 1, 2, 900), soft = fbm(x, y, 1.6, 1, 3, 910);
        set(o, color);
        scale(o, 1 + sand * .22 + soft * .28);
        o.height = -depth + sand * .03 + soft * .06;
    }

    static final class Brick implements Material {
        enum Look { RED, WHITEWASHED, PAINTED }
        static final double LONG = 8, COURSE = 8 / 3.;
        final Look look;
        final double[][] clay = palette(0x8F5444, 0x96594A, 0x86493C, 0x9C6350, 0x7D473C, 0x935445, 0x8A5243, 0xA36C58, 0x744239, 0x8E5848);
        final double[] char_ = rgb(0x4B3833), pale = rgb(0xB98E78), grout = rgb(0xB9AE9E), wash = rgb(0xEFEBE3), white = rgb(0xF4F4F4);
        Brick(Look look) { this.look = look; }

        public void at(double x, double y, Hit o) {
            double wx = x + fbm(x, y, 1.1, 1, 3, 11) * .1, wy = y + fbm(x, y, 1.1, 1, 3, 12) * .08 + fbm(x, y, 30, 1, 1, 13) * .1;
            int row = (int) Math.floor(wy / COURSE);
            double shift = Math.floorMod(row, 2) * LONG / 2;
            int col = (int) Math.floor((wx - shift) / LONG);
            int r = Math.floorMod(row, 36), c = Math.floorMod(col, 16);
            double cx = (col + .5) * LONG + shift + (hash(c, r, 1) - .5) * .12, cy = (row + .5) * COURSE + (hash(c, r, 2) - .5) * .08;
            double w = LONG - .4 - hash(c, r, 3) * .14, t = COURSE - .4 - hash(c, r, 4) * .1, lean = (hash(c, r, 5) - .5) * .016;
            double bx = wx - cx, by = wy - cy + bx * lean;
            double chip = Math.max(0, fbm(x, y, .7, 1, 3, 14) - .18) * .5;
            double d = inside(bx, by, w, t, .16) - chip;
            mortar(o, x, y, grout, .27);
            double face = step(-.02, .1, d);
            if (face <= 0 && look == Look.RED) return;
            double mh = o.height;
            double grit = fbm(x, y, .22, 1, 3, 21), lumps = fbm(x, y, 1.3, 1.6, 4, 22 + r % 5);
            double pits = step(.34, .56, fbm(x, y, .34, 1.5, 2, 23));
            double top = (hash(c, r, 6) - .5) * .07 + bx * (hash(c, r, 7) - .5) * .012 + lumps * .075 + grit * .022 - pits * .06;
            double[] m = {o.r, o.g, o.b};
            set(o, clay[(int) (hash(c, r, 8) * clay.length)]);
            scale(o, .88 + hash(c, r, 9) * .26);
            mix(o, char_, (hash(c, r, 10) > .9 ? .6 : .16) * step(-.25, .5, fbm(x, y, 3, 1.5, 3, 24)) + pits * (look == Look.WHITEWASHED ? .15 : .4));
            mix(o, pale, step(-.35, .75, fbm(x + col * 3.1, y, 2.6, 1.6, 5, 25)) * .42 + step(.3, .5, grit) * .16);
            scale(o, 1 + lumps * .35 + grit * .22);
            mix(o, m, 1 - face);
            o.height = mh + (top - mh) * step(-.03, .17, d);
            if (look == Look.PAINTED) {
                set(o, white);
                scale(o, 1 + fbm(x, y, 5, 1, 3, 31) * .05);
                o.height = -.12 + (o.height + .12) * .75;
            }
            if (look == Look.WHITEWASHED) {
                double thin = fbm(x, y, 5.5, 1.3, 4, 41) * .55 + fbm(x, y, .9, 2.2, 3, 42) * .55 + (hash(c, r, 12) - .5) * .42;
                double cover = .7 - thin * .75 - pits * .08 + (1 - face) * .3;
                mix(o, wash, Math.min(.95, Math.max(.24, cover)));
            }
        }
    }

    static abstract class Laid implements Material {
        static final int CELLS = 4;
        final List<Stone>[] near;
        @SuppressWarnings("unchecked") Laid(List<Stone> stones) {
            near = new List[(int) (WIDE * TALL) / CELLS / CELLS];
            int nx = (int) WIDE / CELLS, ny = (int) TALL / CELLS;
            for (int i = 0; i < near.length; i++) near[i] = new ArrayList<>();
            for (Stone s : stones)
                for (int j = (int) Math.floor((s.y - .6) / CELLS); j <= Math.floor((s.y + s.h + .6) / CELLS); j++)
                    for (int i = (int) Math.floor((s.x - .6) / CELLS); i <= Math.floor((s.x + s.w + .6) / CELLS); i++) {
                        var cell = near[Math.floorMod(j, ny) * nx + Math.floorMod(i, nx)];
                        if (!cell.contains(s)) cell.add(s);
                    }
        }
        List<Stone> around(double x, double y) {
            int nx = (int) WIDE / CELLS, ny = (int) TALL / CELLS;
            return near[Math.floorMod((int) Math.floor(y / CELLS), ny) * nx + Math.floorMod((int) Math.floor(x / CELLS), nx)];
        }
    }

    static final class Stacked extends Laid {
        final double[][] tones = palette(0x8D857A, 0x9A9084, 0x7F776D, 0xA59A8B, 0x736C64, 0xAFA392, 0x8B7F71, 0x86807A, 0x97886F, 0x6B645D);
        final double[] rust = rgb(0x8E7156), pale = rgb(0xC2B7A6), gap = rgb(0x35302B);
        Stacked() { super(lay()); }
        static List<Stone> lay() {
            Random g = new Random(7);
            List<Stone> out = new ArrayList<>();
            List<Double> bands = new ArrayList<>();
            double left = TALL;
            while (left > 0) { double b = left < 6.5 ? left : 2.6 + g.nextDouble() * 2.6; if (left - b < 2.6 && left - b > 0) b = left / 2; bands.add(b); left -= b; }
            double y = 0;
            for (double band : bands) {
                double start = g.nextDouble() * 20, x = start;
                while (x < start + WIDE - .01) {
                    double run = 9 + g.nextDouble() * 15, rest = start + WIDE - x;
                    if (rest - run < 9) run = rest;
                    int layers = band < 3.2 ? (g.nextDouble() < .3 ? 1 : 2) : g.nextDouble() < .16 ? 1 : g.nextDouble() < .7 || band < 4.2 ? 2 : 3;
                    double[] cut = new double[layers + 1];
                    for (int i = 1; i < layers; i++) cut[i] = band * (i + (g.nextDouble() - .5) * .45) / layers;
                    cut[layers] = band;
                    for (int i = 0; i < layers; i++) {
                        double sx = x, end = x + run;
                        while (sx < end - .01) {
                            double len = 4.5 + g.nextDouble() * 11;
                            if (end - sx - len < 4) len = end - sx;
                            out.add(new Stone(sx, y + cut[i], len, cut[i + 1] - cut[i], out.size()));
                            sx += len;
                        }
                    }
                    x += run;
                }
                y += band;
            }
            return out;
        }
        public void at(double x, double y, Hit o) {
            double wx = x + fbm(x, y, 1.4, 1, 3, 51) * .13, wy = y + fbm(x, y, 2.2, 2, 3, 52) * .16;
            set(o, gap); o.height = -.75;
            double best = -9; Stone s = null; double sx = 0, sy = 0;
            for (Stone t : around(wx, wy)) {
                double bx = wrap(wx - t.x - t.w / 2, WIDE), by = wrap(wy - t.y - t.h / 2, TALL);
                double d = inside(bx, by, t.w - .1, t.h - .09, .14);
                if (d > best) { best = d; s = t; sx = bx; sy = by; }
            }
            if (s == null || best < -.05) return;
            int id = s.id;
            double off = hash(id, 0, 61) * 40;
            double split = fbm(x + off, y, 2.6, 2.4, 5, 62), ridge = 1 - Math.abs(fbm(x, y + off, 1.3, 3, 4, 63)) * 2.4, grit = fbm(x, y, .2, 1, 3, 64);
            double tilt = sx * (hash(id, 1, 61) - .5) * .05 + sy * (hash(id, 2, 61) - .5) * .22;
            double top = hash(id, 3, 61) * .85 + tilt + split * .46 + ridge * .14 + grit * .03;
            o.height = -.75 + (top + .75) * step(-.04, .13, best) - .1 * (1 - step(.05, .4, best));
            set(o, tones[(int) (hash(id, 4, 61) * tones.length)]);
            scale(o, .84 + hash(id, 5, 61) * .34);
            mix(o, rust, step(.05, .6, fbm(x + off, y, 4, 1.6, 4, 65)) * (hash(id, 6, 61) > .62 ? .6 : .14));
            mix(o, pale, step(-.3, .8, fbm(x, y + off, 2.2, 2.8, 5, 66)) * .42);
            scale(o, 1 + split * .3 + grit * .3 + ridge * .08);
        }
    }

    static final class Lime extends Laid {
        final double[][] tones = palette(0xD6CCBA, 0xDCD3C2, 0xD0C5B1, 0xD3CABB, 0xCCBFA9, 0xDACFBC, 0xCFC7B9, 0xD5C8B1);
        final double[] stain = rgb(0xB7A485), pale = rgb(0xE9E2D4), grout = rgb(0xCBC1B0);
        Lime() { super(lay()); }
        static List<Stone> lay() {
            Random g = new Random(20);
            int nx = 32, ny = 24;
            boolean[][] used = new boolean[ny][nx];
            List<Stone> out = new ArrayList<>();
            int[][] sizes = {{5, 3}, {4, 3}, {6, 2}, {5, 2}, {4, 2}, {3, 2}, {4, 2}, {5, 2}, {3, 1}, {4, 1}, {2, 1}, {2, 2}, {3, 3}};
            for (int y = 0; y < ny; y++) for (int x = 0; x < nx; x++) {
                if (used[y][x]) continue;
                int[] pick = null;
                for (int tries = 0; tries < 60 && pick == null; tries++) {
                    int[] s = sizes[g.nextInt(sizes.length)];
                    if (free(used, x, y, s) && !slivers(used, x, y, s)) pick = s;
                }
                if (pick == null) { pick = new int[] {1, 1}; while (pick[0] < 4 && free(used, x, y, new int[] {pick[0] + 1, 1})) pick[0]++; }
                for (int j = 0; j < pick[1]; j++) for (int i = 0; i < pick[0]; i++) used[(y + j) % ny][(x + i) % nx] = true;
                out.add(new Stone(x * 4, y * 4, pick[0] * 4, pick[1] * 4, out.size()));
            }
            return out;
        }
        static boolean free(boolean[][] used, int x, int y, int[] s) {
            for (int j = 0; j < s[1]; j++) for (int i = 0; i < s[0]; i++) if (used[(y + j) % used.length][(x + i) % used[0].length]) return false;
            return true;
        }
        static boolean slivers(boolean[][] used, int x, int y, int[] s) {
            int nx = used[0].length, after = (x + s[0]) % nx;
            return !used[y][after] && used[y][(after + 1) % nx];
        }
        public void at(double x, double y, Hit o) {
            double wx = x + fbm(x, y, 1.6, 1, 3, 71) * .11, wy = y + fbm(x, y, 1.6, 1, 3, 72) * .11;
            mortar(o, x, y, grout, .3);
            double best = -9, sx = 0, sy = 0; Stone s = null;
            for (Stone t : around(wx, wy)) {
                double bx = wrap(wx - t.x - t.w / 2, WIDE), by = wrap(wy - t.y - t.h / 2, TALL);
                double d = inside(bx, by, t.w - .42, t.h - .42, .22);
                if (d > best) { best = d; s = t; sx = bx; sy = by; }
            }
            best -= Math.max(0, fbm(x, y, .8, 1, 3, 73) - .15) * .5;
            double face = step(-.03, .1, best);
            if (face <= 0) return;
            int id = s.id;
            double off = hash(id, 0, 81) * 50, mh = o.height;
            double rock = fbm(x + off, y, 3.2, 1.3, 5, 82), grit = fbm(x, y, .24, 1, 3, 83), bed = fbm(x + off, y + off, 1.5, 7, 3, 84);
            double pits = step(.32, .55, fbm(x, y, .5, 1.6, 3, 85));
            double top = hash(id, 1, 81) * .12 + rock * .34 + grit * .025 - pits * .07 + sy * (hash(id, 2, 81) - .5) * .025;
            double[] m = {o.r, o.g, o.b};
            set(o, tones[(int) (hash(id, 3, 81) * tones.length)]);
            scale(o, .88 + hash(id, 4, 81) * .2);
            mix(o, stain, step(.02, .6, fbm(x + off, y, 5, 1.4, 4, 86)) * (hash(id, 5, 81) > .55 ? .42 : .14) + step(.15, .5, bed) * .2);
            mix(o, pale, step(-.35, .75, fbm(x, y + off, 3, 1.4, 5, 87)) * .5);
            scale(o, 1 + rock * .16 + grit * .16 - pits * .12);
            mix(o, m, 1 - face);
            o.height = mh + (top - mh) * step(-.03, .34, best);
        }
    }

    static final class Field implements Material {
        static final double FLAT = 1.5, SPREAD = 10.5;
        final double[][] tones = palette(0x918A80, 0xA2988A, 0x7E786F, 0xABA08F, 0x968774, 0x77716A, 0xB4A998, 0x8A7F72, 0x8D8882, 0x9A846E, 0x98918A);
        final double[] pale = rgb(0xCBC4B6), dark = rgb(0x57524D), rust = rgb(0x937659), grout = rgb(0xAFA492);
        final double[][] at;
        Field() {
            Random g = new Random(31);
            List<double[]> kept = new ArrayList<>();
            for (int tries = 0; tries < 60000; tries++) {
                double[] p = {g.nextDouble() * WIDE, g.nextDouble() * TALL, g.nextDouble()};
                double size = SPREAD * (.52 + .68 * p[2] * p[2]);
                boolean clear = true;
                for (double[] q : kept) {
                    double dx = wrap(p[0] - q[0], WIDE) / FLAT, dy = wrap(p[1] - q[1], TALL), need = (size + SPREAD * (.52 + .68 * q[2] * q[2])) / 2;
                    if (dx * dx + dy * dy < need * need) { clear = false; break; }
                }
                if (clear) kept.add(p);
            }
            at = kept.toArray(double[][]::new);
        }
        public void at(double x, double y, Hit o) {
            double wx = x + fbm(x, y, 4.5, 1, 4, 91) * 1.3, wy = y + fbm(x, y, 4.5, 1, 4, 92) * 1.1;
            int first = -1; double f = 1e9;
            double[] px = new double[at.length], py = new double[at.length];
            for (int i = 0; i < at.length; i++) {
                px[i] = wrap(wx - at[i][0], WIDE) / FLAT; py[i] = wrap(wy - at[i][1], TALL);
                double w = px[i] * px[i] + py[i] * py[i] - weight(i);
                if (w < f) { f = w; first = i; }
            }
            double soft = 0;
            for (int i = 0; i < at.length; i++) {
                if (i == first) continue;
                double ex = px[first] - px[i], ey = py[first] - py[i], len = Math.hypot(ex, ey);
                if (len > 32) continue;
                double w = px[i] * px[i] + py[i] * py[i] - weight(i);
                soft += Math.exp(-(w - f) / (2 * len) * 3.2);
            }
            double d = -Math.log(soft) / 3.2 - .17;
            mortar(o, x, y, grout, .5);
            d -= Math.max(0, fbm(x, y, .9, 1, 3, 93) - .1) * .4;
            double face = step(-.04, .1, d);
            if (face <= 0) return;
            int id = first;
            double off = hash(id, 0, 95) * 60, mh = o.height;
            double rock = fbm(x + off, y, 3.4, 1.3, 5, 96), facets = Math.abs(fbm(x, y + off, 4.4, 1.2, 3, 97)), grit = fbm(x, y, .2, 1, 3, 98);
            double dome = 1 - Math.exp(-Math.max(0, d) * 1.5);
            double top = .1 + dome * .62 + hash(id, 1, 95) * .16 + rock * .42 + facets * .3 + grit * .03;
            double[] m = {o.r, o.g, o.b};
            set(o, tones[(int) (hash(id, 2, 95) * tones.length)]);
            scale(o, .84 + hash(id, 3, 95) * .32);
            mix(o, rust, step(0, .6, fbm(x + off, y, 4, 1.2, 4, 99)) * (hash(id, 4, 95) > .7 ? .55 : .12));
            mix(o, pale, step(-.3, .75, fbm(x, y + off, 2.8, 1.8, 5, 100)) * .5);
            mix(o, dark, step(.2, .6, fbm(x + off, y + off, 1.1, 1.4, 4, 101)) * .4);
            scale(o, 1 + rock * .22 + grit * .34);
            mix(o, m, 1 - face);
            o.height = mh + (top - mh) * step(-.04, .22, d);
        }
        double weight(int i) { double s = SPREAD * (.52 + .68 * at[i][2] * at[i][2]) / 2; return s * s; }
    }
}
