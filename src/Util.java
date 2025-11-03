// Utility class with common functions
public final class Util {

    private Util() {}

    public static final long BASE_SEED = 1234L;

    public static long trialSeed(int trialIndex) {
        return BASE_SEED + trialIndex;
    }
// simple stopwatch class
    public static final class StopWatch {  
        private long startNs;
        private long elapsedNs;
        private boolean running;
        // start the stopwatch
        public void start() {   
            if (running) return;
            running = true;
            startNs = System.nanoTime();
        }
        // stop the stopwatch
        public void stop() {
            if(!running) return;
            long end = System.nanoTime();
            elapsedNs += (end - startNs);
            running = false;
        }
        // get elapsed time in nanoseconds
        public long elapsedNs() {
            return elapsedNs;
        }
    }
    // compute the next power of 2 at least x
    public static int nextPow2AtLeast(int x) {           
        if (x <= 1) return 1;                            
        int v = 1;                                       
        while (v < x) v <<= 1;                           
        return v;                                        
    }
}
