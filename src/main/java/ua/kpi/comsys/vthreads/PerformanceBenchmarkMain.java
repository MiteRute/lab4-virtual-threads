package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class PerformanceBenchmarkMain {

    private static final int WARMUP_REQUESTS = 1_000;
    private static final int BENCHMARK_REQUESTS = 10_000;
    private static final SensorQuery SAMPLE_QUERY = new SensorQuery("DEV-IOT01", "TEMPERATURE");

    public static void main(String[] args) throws Exception {
        System.out.println("IoT Telemetry Benchmark (Java " + Runtime.version() + ")");
        System.out.println("Warm-up: " + WARMUP_REQUESTS + ", Requests: " + BENCHMARK_REQUESTS);
        System.out.println();

        try (ThreadPoolTelemetryAggregator threadPool = new ThreadPoolTelemetryAggregator(10);
             CompletableFutureTelemetryAggregator completableFuture = new CompletableFutureTelemetryAggregator(10)) {

            VirtualThreadsTelemetryAggregator virtualThreads = new VirtualThreadsTelemetryAggregator();

            runBenchmark("ThreadPoolExecutor (10 threads)", threadPool);
            runBenchmark("CompletableFuture (10 threads)", completableFuture);
            runBenchmark("Virtual Threads", virtualThreads);
        }
    }

    private static void runBenchmark(String name, NetworkTelemetryAggregator aggregator) throws Exception {
        executeBatch(aggregator, WARMUP_REQUESTS);

        System.gc();
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        threadBean.resetPeakThreadCount();

        long totalStartNanos = System.nanoTime();
        long[] latenciesMs = executeBatch(aggregator, BENCHMARK_REQUESTS);
        long totalDurationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - totalStartNanos);

        Arrays.sort(latenciesMs);
        long p50 = percentile(latenciesMs, 50);
        long p95 = percentile(latenciesMs, 95);
        long p99 = percentile(latenciesMs, 99);
        double throughput = (BENCHMARK_REQUESTS * 1000.0) / Math.max(1, totalDurationMs);
        int peakThreads = threadBean.getPeakThreadCount();
        long heapUsedMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);

        System.out.println("--- " + name + " ---");
        System.out.println("Total time: " + totalDurationMs + " ms");
        System.out.println("Throughput: " + String.format("%.2f", throughput) + " ops/sec");
        System.out.println("Latency (ms): p50=" + p50 + ", p95=" + p95 + ", p99=" + p99);
        System.out.println("Peak threads: " + peakThreads);
        System.out.println("Heap usage: " + heapUsedMb + " MB");
        System.out.println();
    }

    private static long[] executeBatch(NetworkTelemetryAggregator aggregator, int count) throws Exception {
        long[] latencies = new long[count];
        try (ExecutorService clientDriver = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Long>> futures = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                futures.add(clientDriver.submit(() -> {
                    long start = System.nanoTime();
                    TelemetryReport report = aggregator.fetchFastestMetric(SAMPLE_QUERY);
                    if (report == null || report.fastestPing() == null) {
                        throw new IllegalStateException("Empty telemetry report");
                    }
                    return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                }));
            }
            for (int i = 0; i < count; i++) {
                latencies[i] = futures.get(i).get();
            }
        }
        return latencies;
    }

    private static long percentile(long[] sortedLatencies, int percentile) {
        int index = (int) Math.ceil((percentile / 100.0) * sortedLatencies.length) - 1;
        return sortedLatencies[Math.max(0, Math.min(index, sortedLatencies.length - 1))];
    }
}