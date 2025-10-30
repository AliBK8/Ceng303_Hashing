// zincir istatikleri hesaplayici
public class Stats {
    
    private Stats() {}                            

    public static final class ChainStats {          
        public final int maxChain;                  
        public final double meanChain;              
        public final double loadFactor;            

        public ChainStats(int maxChain, double meanChain, double loadFactor) { // (7)
            this.maxChain = maxChain;               
            this.meanChain = meanChain;             
            this.loadFactor = loadFactor;           
        }
    }

    public static double loadFactor(int size, int capacity) {
        return (capacity == 0) ? 0.0 : ((double) size) / capacity;
    }

    public static double meanChain(int size, int capacity) {
        return loadFactor(size, capacity);
    }

    public static int maxChain(StudentHashTable table) {
        int M = table.capacity();
        int max = 0;
        for(int i = 0; i < M; i++) {
            int len = table.bucketLength(i);
            if (len > max) max = len;
        }
        return max;
    }

    public static ChainStats compute(StudentHashTable table) {
        int size = table.size();
        int M = table.capacity();
        int max = maxChain(table);
        double mean = meanChain(size, M);
        double lf = loadFactor(size, M);
        return new ChainStats(max, mean, lf);
    }
}
