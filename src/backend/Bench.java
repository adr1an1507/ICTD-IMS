package backend;

import backend.auth.HashTable;
import backend.models.*;
import backend.storage.*;
import java.nio.file.*;
import java.util.*;
 
/** Timing test for ICTD IMS (T-26 and T-28). Run from an empty folder. Times are in milliseconds. */
public class Bench {
    static final int TRIALS = 10;
 
    static double median(List<Double> v) {
        List<Double> s = new ArrayList<>(v); Collections.sort(s);
        return s.get(s.size() / 2);
    }
    static String fmt(List<Double> v) {
        return String.format("median %.3f  (min %.3f, max %.3f)", median(v), Collections.min(v), Collections.max(v));
    }
 
    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name") + ", trials=" + TRIALS);
        // Warm up the JVM first
        for (int w = 0; w < 3; w++) hashRun(10000, false);
 
        System.out.println("\n== T-26: HashTable (time for ALL n operations, ms) ==");
        for (int n : new int[]{100, 1000, 10000, 100000}) {
            List<Double> ins = new ArrayList<>(), get = new ArrayList<>(), rem = new ArrayList<>();
            for (int t = 0; t < TRIALS; t++) {
                double[] r = hashRun(n, true);
                ins.add(r[0]); get.add(r[1]); rem.add(r[2]);
            }
            System.out.printf("n=%-7d insert: %s%n          lookup: %s%n          remove: %s%n          lookup per key: %.1f ns%n",
                n, fmt(ins), fmt(get), fmt(rem), median(get) * 1e6 / n);
        }
 
        System.out.println("\n== T-26: lookup time at load factors (300,000 lookups, ms) ==");
        for (int w = 0; w < 5; w++) loadRun(0.50);   // warm-up
        for (double lf : new double[]{0.25, 0.50, 0.75}) {
            List<Double> v = new ArrayList<>();
            for (int t = 0; t < TRIALS; t++) v.add(loadRun(lf));
            System.out.printf("load ~%.2f: %s%n", lf, fmt(v));
        }
 
        System.out.println("\n== T-28: log storage with n entries (ms) ==");
        for (int n : new int[]{100, 1000, 10000}) {
            Path dir = Paths.get("benchwork", "n" + n);
            Files.createDirectories(dir);
            Path file = dir.resolve("logs_incoming_equipment.txt");
            List<String> lines = new ArrayList<>();
            for (int i = 1; i <= n; i++)
                lines.add(i + "|Pending|2026-10-13|Registrar|User" + i + "|Laptop " + i + "|M" + i + "|SN" + i + "|charger|Ben");
            Files.write(file, lines);
            List<Double> load = new ArrayList<>(), sort = new ArrayList<>(), save = new ArrayList<>();
            for (int t = 0; t < TRIALS; t++) {
                long t0 = System.nanoTime();
                LogStorage s = new LogStorage(LogType.INCOMING_EQUIPMENT, dir.toString());
                load.add((System.nanoTime() - t0) / 1e6);
                t0 = System.nanoTime();
                s.getAll();
                sort.add((System.nanoTime() - t0) / 1e6);
                t0 = System.nanoTime();
                s.setStatus(n / 2, t % 2 == 0 ? "Done" : "Pending");   // one change = one full save
                save.add((System.nanoTime() - t0) / 1e6);
            }
            System.out.printf("n=%-6d load: %s%n         getAll+sort: %s%n         one save: %s%n", n, fmt(load), fmt(sort), fmt(save));
        }
    }
 
    // Build a table with 32,768 buckets filled to the load factor, then time 300,000 lookups (ms)
    static double loadRun(double lf) {
        HashTable<String> t = new HashTable<>();
        for (int i = 0; i < 24577; i++) t.put("seed" + i, "x");   // the 24,577th entry grows the table to 32,768 buckets
        int n = (int) (32768 * lf);
        for (int i = 24576; i >= n; i--) t.remove("seed" + i);   // keep keys 0..n-1
        String[] keys = new String[n];
        for (int i = 0; i < n; i++) keys[i] = "seed" + i;
        long t0 = System.nanoTime();
        long sum = 0;
        for (int k = 0; k < 300000; k++) if (t.get(keys[k % n]) != null) sum++;
        double ms = (System.nanoTime() - t0) / 1e6;
        if (sum < 0) System.out.println();
        return ms;
    }
 
    // returns {insert ms, lookup ms, remove ms} for n keys
    static double[] hashRun(int n, boolean time) {
        String[] keys = new String[n];
        for (int i = 0; i < n; i++) keys[i] = "user" + i;
        HashTable<Integer> h = new HashTable<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) h.put(keys[i], i);
        long t1 = System.nanoTime();
        long sum = 0;
        for (int i = 0; i < n; i++) sum += h.get(keys[i]);
        long t2 = System.nanoTime();
        for (int i = 0; i < n; i++) h.remove(keys[i]);
        long t3 = System.nanoTime();
        if (sum < 0) System.out.println();
        return new double[]{(t1 - t0) / 1e6, (t2 - t1) / 1e6, (t3 - t2) / 1e6};
    }
}
