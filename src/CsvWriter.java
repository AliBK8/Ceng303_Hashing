import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
// CSV writer class
public class CsvWriter {
    private final Path path;
    private boolean headerWritten;
    // Constructor
    public CsvWriter(String filePath) {
        this.path = Paths.get(filePath);
        this.headerWritten = Files.exists(this.path);
    }
    // ensure header is written
    public void ensureHeader() throws IOException {
        if (headerWritten) return;
        String header = "distribution, params, n, workload, impl, avg_time_ns, ops, throughput_ops_per_s, max_chain, mean_chain, load_factor\n";
        Files.write(path, header.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        headerWritten = true;
    }
    // append a row to the CSV
    public void appendRow(String csvRow) throws IOException {
        Files.write(path, (csvRow + "\n").getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
    // helper to quote strings for CSV
    public String quote(String s) {                                                          
        return "\"" + s + "\"";                                                                      
    }

    public double mean(long[] arr) {                                                      
        long sum = 0L;                                                                              
        for (long v : arr) sum += v;                                                                
        return (double) sum / arr.length;                                                            
    }
}

