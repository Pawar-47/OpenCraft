package dev.opencraft.world.gen;

import java.util.Random;

/**
 * Improved Perlin noise with 2D and 3D variants plus fractal (fBm) helpers.
 *
 * <p>Each generator instance owns a permutation table derived from its seed, so the same
 * world seed always produces the same terrain on every device.</p>
 */
public final class Noise {

    private final int[] perm = new int[512];

    public Noise(long seed) {
        int[] source = new int[256];
        for (int i = 0; i < 256; i++) source[i] = i;
        Random random = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = source[i];
            source[i] = source[j];
            source[j] = tmp;
        }
        for (int i = 0; i < 512; i++) perm[i] = source[i & 255];
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    private static double grad2(int hash, double x, double y) {
        switch (hash & 7) {
            case 0: return x + y;
            case 1: return x - y;
            case 2: return -x + y;
            case 3: return -x - y;
            case 4: return x;
            case 5: return -x;
            case 6: return y;
            default: return -y;
        }
    }

    private static double grad3(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    /** 2D Perlin noise in roughly [-1,1]. */
    public double noise2(double x, double y) {
        int xi = (int) Math.floor(x) & 255;
        int yi = (int) Math.floor(y) & 255;
        double xf = x - Math.floor(x);
        double yf = y - Math.floor(y);
        double u = fade(xf);
        double v = fade(yf);
        int aa = perm[perm[xi] + yi];
        int ab = perm[perm[xi] + yi + 1];
        int ba = perm[perm[xi + 1] + yi];
        int bb = perm[perm[xi + 1] + yi + 1];
        double x1 = lerp(grad2(aa, xf, yf), grad2(ba, xf - 1, yf), u);
        double x2 = lerp(grad2(ab, xf, yf - 1), grad2(bb, xf - 1, yf - 1), u);
        return lerp(x1, x2, v);
    }

    /** 3D Perlin noise in roughly [-1,1]. */
    public double noise3(double x, double y, double z) {
        int xi = (int) Math.floor(x) & 255;
        int yi = (int) Math.floor(y) & 255;
        int zi = (int) Math.floor(z) & 255;
        double xf = x - Math.floor(x);
        double yf = y - Math.floor(y);
        double zf = z - Math.floor(z);
        double u = fade(xf);
        double v = fade(yf);
        double w = fade(zf);
        int a = perm[xi] + yi;
        int aa = perm[a] + zi;
        int ab = perm[a + 1] + zi;
        int b = perm[xi + 1] + yi;
        int ba = perm[b] + zi;
        int bb = perm[b + 1] + zi;
        double x1 = lerp(grad3(perm[aa], xf, yf, zf), grad3(perm[ba], xf - 1, yf, zf), u);
        double x2 = lerp(grad3(perm[ab], xf, yf - 1, zf), grad3(perm[bb], xf - 1, yf - 1, zf), u);
        double y1 = lerp(x1, x2, v);
        x1 = lerp(grad3(perm[aa + 1], xf, yf, zf - 1), grad3(perm[ba + 1], xf - 1, yf, zf - 1), u);
        x2 = lerp(grad3(perm[ab + 1], xf, yf - 1, zf - 1), grad3(perm[bb + 1], xf - 1, yf - 1, zf - 1), u);
        double y2 = lerp(x1, x2, v);
        return lerp(y1, y2, w);
    }

    /** Fractal 2D noise; the result stays unscaled so callers pick their own amplitude. */
    public double fbm2(double x, double y, int octaves, double lacunarity, double gain) {
        double sum = 0;
        double amplitude = 1;
        double total = 0;
        double fx = x;
        double fy = y;
        for (int i = 0; i < octaves; i++) {
            sum += noise2(fx, fy) * amplitude;
            total += amplitude;
            amplitude *= gain;
            fx *= lacunarity;
            fy *= lacunarity;
        }
        return total == 0 ? 0 : sum / total;
    }

    public double fbm3(double x, double y, double z, int octaves, double lacunarity, double gain) {
        double sum = 0;
        double amplitude = 1;
        double total = 0;
        double fx = x;
        double fy = y;
        double fz = z;
        for (int i = 0; i < octaves; i++) {
            sum += noise3(fx, fy, fz) * amplitude;
            total += amplitude;
            amplitude *= gain;
            fx *= lacunarity;
            fy *= lacunarity;
            fz *= lacunarity;
        }
        return total == 0 ? 0 : sum / total;
    }

    /** Ridged noise, useful for mountain spines and cave tunnels. */
    public double ridged2(double x, double y, int octaves) {
        double sum = 0;
        double amplitude = 1;
        double total = 0;
        double fx = x;
        double fy = y;
        for (int i = 0; i < octaves; i++) {
            double n = 1 - Math.abs(noise2(fx, fy));
            sum += n * n * amplitude;
            total += amplitude;
            amplitude *= 0.5;
            fx *= 2;
            fy *= 2;
        }
        return total == 0 ? 0 : sum / total;
    }
}
