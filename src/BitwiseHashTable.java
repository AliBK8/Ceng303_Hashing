public class BitwiseHashTable {
    
    private static final class Node {
        final double key;
        int value;
        Node next;

        Node(double key, int value, Node next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private final Node[] buckets;
    private final int M;
    private int size = 0;
    // Constructor
    public BitwiseHashTable(int M) {
        if (M <= 0) throw new IllegalArgumentException("\"M bust be positive\"");
        this.M = M;
        this.buckets = new Node[M];
    }
    private long toRawBits(double x) {
        return Double.doubleToRawLongBits(x);
    }
    // mix64 function from MurmurHash3
    public long mix64(long z) {
        z ^= (z >>> 33);
        z *= 0xff51afd7ed558ccdL;
        z ^= (z >>> 33);
        z *= 0xc4ceb9fe1a85ec53L;
        z ^= (z >>> 33);
        return z;
    }
    // index function for M being a power of 2
    public  int indexPow2(double key, int M) {
        long bits = toRawBits(key);
        long mixed = mix64(bits);
        return (int) (mixed & (M - 1));
    }
    // general index function for any M
    public  int indexMod(double key, int M) {
        long bits = toRawBits(key);
        long mixed = mix64(bits);
        long nonneg = mixed & 0x7fffffffffffffffL;
        return (int) (nonneg % M);
    }

    private static boolean equalsByRawBits(double a, double b) {
        return Double.doubleToRawLongBits(a) == Double.doubleToRawLongBits(b);
    }
    // put key-value pair into the table
    public void put(double key, int value) {
        int index = indexPow2(key, M);
        Node head = buckets[index];

        for(Node current = head; current != null; current = current.next) {
            if (equalsByRawBits(current.key, key)) {
                current.value = value;
                return;
            }
        }

        buckets[index] = new Node(key, value, head);
        size++;
    }
    // get value associated with key, or null if not found
    public Integer get (double key) {
        int index = indexPow2(key, M);
        for (Node current = buckets[index]; current != null; current = current.next) {
            if (equalsByRawBits(current.key, key)) {
                return current.value;
            }
        }
        return null;
    }
     // remove key from table, return true if removed
    public boolean remove (double key) {
        int index = indexPow2(key, M);
        Node current = buckets[index];
        Node prev = null;

        while (current != null) {
            if (equalsByRawBits(current.key, key)) {
                if (prev == null) {
                    buckets[index] = current.next;
                } else {
                    prev.next = current.next;
                }
                size--;
                return true;
            }
            prev = current;
            current = current.next;
        }
        return false;
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return M;
    }

    public int bucketLength(int bucketIndex) {
        int len = 0;
        for (Node current = buckets[bucketIndex]; current != null; current = current.next) {
            len++;
        }
        return len;
    }
    
}
