import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;


public class Workloads {
    private Workloads() {}
    
    public enum OpType {INSERT, SEARCH, DELETE}

    public static final class Operation {
        public final OpType type;
        public final double key;
        public final boolean skip;

        public Operation(OpType type, double key, boolean skip) {
            this.type = type;
            this.key = key;
            this.skip = skip;
        }
    }

    public static final class WorkloadPlan {
        public final String workloadName;
        public final Operation[] ops;
        public final int attemptedOps;

        public WorkloadPlan(String workloadName, Operation[] ops) {
            this.workloadName = workloadName;
            this.ops = ops;
            this.attemptedOps = ops.length;
        }
    }

    private static final class PresentBag {
        private final ArrayList<Long> bits = new ArrayList<>();
        private final HashMap<Long, Integer> index = new HashMap<>();
        private final Random r;

        PresentBag(Random r) { this.r = r; }

        // Returns the number of keys currently present
        int size() { return bits.size(); }

        // Adds a key to the bag if not already present, returns true if added
        boolean add(double key) {
            long b = Double.doubleToRawLongBits(key);
            if (index.containsKey(b)) return false;
            index.put(b, bits.size());
            bits.add(b);
            return true;
        }

        // Remove a key from the bag, returns true if removed
        boolean remove(double key) {
            long b = Double.doubleToRawLongBits(key);
            Integer i = index.remove(b);
            if (i == null) return false;
            int lastIdx = bits.size() - 1;
            long last = bits.get(lastIdx);
            bits.set(i, last);
            bits.remove(lastIdx);
            if (i < bits.size()) index.put(last, i);
            return true;
        }

        // Returns a uniformly random key from keys
        double pickUniform() {
            int n = bits.size();
            int i = r.nextInt(n);
            return Double.longBitsToDouble(bits.get(i));
        }
    }

    // Creates a build-only workload that inserts all distinct keys
    public static WorkloadPlan buildOnly(List<Double> distinctKeys) {
        int n = distinctKeys.size();
        Operation[] ops = new Operation[n];
        for(int i = 0; i < n; i++) {
            ops[i] = new Operation(OpType.INSERT, distinctKeys.get(i),false);
        }
        return new WorkloadPlan("build", ops);
    }

    // Creates a mixed workload with 50% insert, 25% searche, 25% delete
    public static WorkloadPlan mixed(int n, List<Double> insertPool, long seed) {
        int ins = (int)Math.floor(0.50 * n);
        int srch = (int)Math.floor(0.25 * n);
        int del = n - ins - srch;

        ArrayList<OpType> types = new ArrayList<>(n);
        for(int i = 0; i < ins; i++) {
            types.add(OpType.INSERT);
        }
        for(int i = 0; i < srch; i++) {
            types.add(OpType.SEARCH);
        }
        for(int i = 0; i < del; i++) {
            types.add(OpType.DELETE);
        }

        Random r = new Random(seed);
        Collections.shuffle(types, r);

        Operation[] ops = new Operation[n];
        PresentBag bag = new PresentBag(r);

        int nextInsert = 0;

        for(int i = 0; i < n; i++) {
            OpType t = types.get(i);
            if(t == OpType.INSERT) {
                double key = insertPool.get(nextInsert++);
                bag.add(key);
                ops[i] = new Operation(OpType.INSERT, key, false);
            } else if(t == OpType.SEARCH) {
                if (bag.size() == 0) {
                    ops[i] = new Operation(OpType.SEARCH, 0.0, true);
                } else {
                    double key = bag.pickUniform();
                    ops[i] = new Operation(OpType.SEARCH,key,false);
                }
            } else {
                if (bag.size() == 0) {
                    ops[i] = new Operation(OpType.DELETE, 0.0, true);
                } else {
                    double key = bag.pickUniform();
                    bag.remove(key);
                    ops[i] = new Operation(OpType.DELETE, key, false);
                }
            }
        }
        return new WorkloadPlan("mixed", ops);
    }

    // Executes a workload on the our hash table implementation
    public static void executeStudent(StudentHashTable table, WorkloadPlan plan) {
        Operation[] ops = plan.ops;
        for (int i = 0; i < ops.length; i++) {
            Operation op = ops[i];
            if (op.skip) continue;
            switch(op.type) {
                case INSERT:
                    table.put(op.key, i);
                    break;
                case SEARCH:
                    table.get(op.key);
                    break;
                case DELETE:
                    table.remove(op.key);
                    break;
            }
        }
    }

    // Executes  workload on Java HashMap implementation
    public static void executeHashMap(HashMap<Double,Integer> map, WorkloadPlan plan) {
        Operation[] ops = plan.ops;
        for(int i = 0; i < ops.length; i++) {
            Operation op = ops[i];
            if (op.skip) continue;
            switch(op.type) {
                case INSERT:
                    map.put(op.key, i);
                    break;
                case SEARCH:
                    map.get(op.key);
                    break;
                case DELETE:
                    map.remove(op.key);
                    break;
            }
        }
    }

}