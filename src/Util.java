public final class Util {

    private Util() {}

    public static final long BASE_SEED = 1234L;

    public static long trialSeed(int trialIndex) {
        return BASE_SEED + trialIndex;
    }

    public static final class StopWatch {
        private long startNs;
        private long elapsedNs;
        private boolean running;

        public void start() {
            if (running) return;
            running = true;
            startNs = System.nanoTime();
        }

        public void stop() {
            if(!running) return;
            long end = System.nanoTime();
            elapsedNs += (end - startNs);
            running = false;
        }

        public long elapsedNs() {
            return elapsedNs;
        }
    }

    public static int nextPow2AtLeast(int x) {           
        if (x <= 1) return 1;                            
        int v = 1;                                       
        while (v < x) v <<= 1;                           
        return v;                                        
    }
}
