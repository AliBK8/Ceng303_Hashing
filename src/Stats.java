
public class Stats {
    
    private Stats() {}                            
    //Constructor  
    public static final class ChainStats {     
        public final int maxChain;                  
        public final double meanChain;              
        public final double loadFactor;            

        public ChainStats(int maxChain, double meanChain, double loadFactor) { 
            this.maxChain = maxChain;               
            this.meanChain = meanChain;             
            this.loadFactor = loadFactor;           
        }
    }
    // calculate load factor
    public static double loadFactor(int size, int capacity) { 
        return (capacity == 0) ? 0.0 : ((double) size) / capacity;
    }
    // calculate mean chain length
    public static double meanChain(int size, int capacity) {  
        return loadFactor(size, capacity);
    }
    // calculate max chain length
    public static int maxChain(BitwiseHashTable table) {  
        int M = table.capacity();
        int max = 0;
        for(int i = 0; i < M; i++) {
            int len = table.bucketLength(i);
            if (len > max) max = len;
        }
        return max;
    }
    // compute all chain stats
    public static ChainStats compute(BitwiseHashTable table) { 
        int size = table.size();
        int M = table.capacity();
        int max = maxChain(table);
        double mean = meanChain(size, M);
        double lf = loadFactor(size, M);
        return new ChainStats(max, mean, lf);
    }
}
