/*
  23050151010 - Kaan Yurtseven
  23050111078 - Ali Burak Karaat

 * HASHING STRATEGY :
 * We use Double.doubleToRawLongBits() to convert doubles to 64-bit long values, preserving
 * exact bit patterns for equality. The hash function applies a 64-bit avalanche mixer (MurmurHash3
 * finalizer) using XOR-shifts and prime multiplications to thoroughly scramble all input bits.
 * This ensures that even clustered or non-uniform double values produce well-distributed hash codes.
 * For power-of-2 table sizes, we use bit masking (hash & (M-1)); otherwise modulo with sign correction.
 *
 * Results:
 * Non-uniform distributions (Gaussian, Rayleigh) showed slightly longer max chain lengths
 * compared to Uniform, but mean chain lengths remained close to target load factor (0.75).
 * The avalanche mixing effectively mitigated clustering from biased distributions. Student 
 * implementation achieved competitive throughput vs HashMap, within 10-30% range depending on 
 * workload. Build-only operations showed better relative performance than mixed workloads due 
 * to HashMap's dynamic resizing overhead.
 *
 * DISTRIBUTION :
 * - Uniform: a=0, b=1e6 (range [0, 1000000])
 * - Gaussian: mu=0, sigma=1e5, clipped at ±5σ
 * - Rayleigh: sigma=1e5, with random sign for symmetry
 *
 * SEED :
 * Base seed = 1234. Per-trial seed = 1234 + trialIndex (0-4).
 * Same seeds used for both student and HashMap implementations within each trial.
 */
import java.io.*;
import java.util.*;

public class Main {

    public static void main(String[] args) throws Exception {
        // CSV writer setup
        CsvWriter csv = new CsvWriter("results_" + System.currentTimeMillis() + ".csv");

        csv.ensureHeader();

        // Setting up different distributions
        ArrayList<Distributions.DistConfig> dists = new ArrayList<>();
        dists.add(new Distributions.DistConfig(
                "Uniform", "a=0,b=1e6",
                Distributions.uniform(0.0, 1_000_000.0)
        ));
        dists.add(new Distributions.DistConfig(
                "Gaussian", "mu=0,sigma=1e5,clipZ=5",
                Distributions.gaussian(0.0, 100_000.0, 5.0)
        ));
        dists.add(new Distributions.DistConfig(
                "Rayleigh", "sigma=1e5,signRand=true",
                Distributions.rayleigh(100_000.0)
        ));

        // N values to test
        int[] Ns = new int[]{1000, 3162, 10_000, 31_623, 100_000, 316_228, 1_000_000};

        // Target load factor
        final double TARGET_LOAD_FACTOR = 0.75;

        // warmup
        {
            BitwiseHashTable warmup = new BitwiseHashTable(128);
            for (int i = 0; i < 1000; i++) {
                warmup.put(i, i);
            }
            for (int i = 0; i < 1000; i++) {
                warmup.get(i);
            }
        }

        // Main loop
        // distribution × n × workload × trial
        for (Distributions.DistConfig dist : dists) {
            for (int n : Ns) {

                // Build only scenario
                runScenario(csv, dist, n, "build", TARGET_LOAD_FACTOR);

                // Mixed workload scenario
                runScenario(csv, dist, n, "mixed", TARGET_LOAD_FACTOR);
            }
        }
    }

    // runs a single scenario 5 times and writing to the csv
    private static void runScenario(CsvWriter csv,
            Distributions.DistConfig dist,
            int n,
            String workloadName,
            double TARGET_LOAD_FACTOR) throws IOException {

        // total times for 5 trials each
        long[] timesStudent = new long[5];
        long[] timesHashMap = new long[5];

        // attemptedOps: number of attempted operations (build = n inserts; mixed = n total ops)
        int attemptedOps = n;

        // Trial loop (5 trials)
        for (int trial = 0; trial < 5; trial++) {
            long seed = Util.trialSeed(trial);
            Random rand = new Random(seed);

            // Generate distinct keys for insertion/build (DISTINCT keys)
            // build-only requires n inserts; mixed requires at least floor(0.5*n) inserts,
            // but we generate n keys which is sufficient.
            List<Double> distinctKeys = Distributions.generateDistinct(n, dist.generator, rand);

            // Generate the workload plan FIRST (outside of measurement)
            Workloads.WorkloadPlan plan;
            if ("build".equals(workloadName)) {
                plan = Workloads.buildOnly(distinctKeys);
            } else { // "mixed"                                                                  
                plan = Workloads.mixed(n, distinctKeys, seed);
            }

            // Choose M for Student table to meet target load factor (no rehashing)
            int Mtarget = (int) Math.ceil(n / TARGET_LOAD_FACTOR);
            int M = Util.nextPow2AtLeast(Mtarget);
            BitwiseHashTable student = new BitwiseHashTable(M);

            // Student measurement — NO I/O between start and stop
            Util.StopWatch sWatch = new Util.StopWatch();
            sWatch.start();
            Workloads.executeStudent(student, plan);
            sWatch.stop();
            timesStudent[trial] = sWatch.elapsedNs();

            // 3e) Hashmap measurement
            HashMap<Double, Integer> map = new HashMap<>();
            Util.StopWatch sWatch2 = new Util.StopWatch();
            sWatch2.start();
            Workloads.executeHashMap(map, plan);
            sWatch2.stop();
            timesHashMap[trial] = sWatch2.elapsedNs();

            // Note: Chain statistics for Student are only requested after build-only scenario
            // and are computed outside the timing measurements.
        }

        //Compute mean times over 5 trials
        double avgStudent = csv.mean(timesStudent);
        double avgHashMap = csv.mean(timesHashMap);

        //Throughput (ops/s)
        double thrStudent = attemptedOps / (avgStudent * 1e-9);
        double thrHashMap = attemptedOps / (avgHashMap * 1e-9);

        // fill chain statistics for student in build scenario, otherwise use -1
        if ("build".equals(workloadName)) {
            // To obtain chain statistics for build: rebuild a single table, run the plan,
            // and then compute stats (this is done outside timing).
            // chain statistics are not included in timing; they are for reporting only.
            long seed = Util.trialSeed(0); // choose 0 so we can reproduce a plan similar to a trial
            Random rand = new Random(seed);
            List<Double> distinctKeys = Distributions.generateDistinct(n, dist.generator, rand);
            Workloads.WorkloadPlan plan = Workloads.buildOnly(distinctKeys);
            int Mtarget = (int) Math.ceil(n / TARGET_LOAD_FACTOR);
            int M = Util.nextPow2AtLeast(Mtarget);
            BitwiseHashTable student = new BitwiseHashTable(M);
            Workloads.executeStudent(student, plan); // no timing here                                     
            Stats.ChainStats cs = Stats.compute(student);
            System.out.println("Build report  dist=" + dist.name + "  n=" + n + "  M=" + M
                    + "  size=" + student.size() + "  lf=" + cs.loadFactor
                    + "  mean=" + cs.meanChain + "  max=" + cs.maxChain);

            String rowStudent = String.join(",",
                    dist.name, csv.quote(dist.params), String.valueOf(n), "build", "student",
                    String.valueOf((long) avgStudent), String.valueOf(attemptedOps),
                    String.valueOf(thrStudent),
                    String.valueOf(cs.maxChain),
                    String.valueOf(cs.meanChain),
                    String.valueOf(cs.loadFactor)
            );
            csv.appendRow(rowStudent);

            String rowHash = String.join(",",
                    dist.name, csv.quote(dist.params), String.valueOf(n), "build", "hashmap",
                    String.valueOf((long) avgHashMap), String.valueOf(attemptedOps),
                    String.valueOf(thrHashMap),
                    "-1", "-1", "-1"
            );
            csv.appendRow(rowHash);

        } else { // mixed                                                                         
            String rowStudent = String.join(",",
                    dist.name, csv.quote(dist.params), String.valueOf(n), "mixed", "student",
                    String.valueOf((long) avgStudent), String.valueOf(attemptedOps),
                    String.valueOf(thrStudent),
                    "-1", "-1", "-1" // chain stats not requested for mixed workload
            );
            csv.appendRow(rowStudent);

            String rowHash = String.join(",",
                    dist.name, csv.quote(dist.params), String.valueOf(n), "mixed", "hashmap",
                    String.valueOf((long) avgHashMap), String.valueOf(attemptedOps),
                    String.valueOf(thrHashMap),
                    "-1", "-1", "-1"
            );
            csv.appendRow(rowHash);
        }
    }

}
