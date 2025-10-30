import java.util.*;

public final class Distributions {
    private Distributions() {}

    @FunctionalInterface
    public interface DoubleGenerator {
        double next(Random r);
    }

    // U[a,b]
    public static DoubleGenerator uniform(double a, double b) {
        if (!(b > a)) throw new IllegalArgumentException("b must be > a");
        double span = b - a;
        return (r) -> a + span * r.nextDouble();
    }

    // N(mu, sigma), clipped at |z| <= clipZ (no clipping if clipZ=0)
    public static DoubleGenerator gaussian(double mu, double sigma, double clipZ) {
        if (!(sigma > 0)) throw new IllegalArgumentException("sigma > 0");
        if (!(clipZ >= 0)) throw new IllegalArgumentException("clipZ >= 0");
        return (r) -> {
            while (true) {
                double z = r.nextGaussian();
                if (clipZ == 0 || Math.abs(z) <= clipZ) {
                    return mu + sigma * z;
                }
                // otherwise continue resampling
            }
        };
    }

    // Rayleigh(sigma) (randomly flip sign to spread in both directions)
    public static DoubleGenerator rayleigh(double sigma) {
        if (!(sigma > 0)) throw new IllegalArgumentException("sigma > 0");
        return (r) -> {
            double u = r.nextDouble();
            double x = sigma * Math.sqrt(-2.0 * Math.log(1.0 - u));
            if (r.nextBoolean()) x = -x;
            return x;
        };
    }

    // Generate n distinct keys based on bit-equality
    public static List<Double> generateDistinct(int n, DoubleGenerator gen, Random r) {
        if (n < 0) throw new IllegalArgumentException("n>=0");
        ArrayList<Double> out = new ArrayList<>(n);
        HashSet<Long> seen = new HashSet<>(Math.max(16, n * 2));
        while (out.size() < n) {
            double x = gen.next(r);
            long bits = Double.doubleToRawLongBits(x);
            if (seen.add(bits)) {
                out.add(x);
            }
        }
        return out;
    }

    // Name is exactly 'DistConfig' (capital C) <
    public static final class DistConfig {
        public final String name;
        public final String params;
        public final DoubleGenerator generator;

        public DistConfig(String name, String params, DoubleGenerator generator) {
            this.name = name;
            this.params = params;
            this.generator = generator;
        }
    }
}