package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolTelemetryAggregator implements NetworkTelemetryAggregator, AutoCloseable {

    private final ExecutorService executor;

    public ThreadPoolTelemetryAggregator(int poolSize) {
        this.executor = new ThreadPoolExecutor(
                poolSize,
                poolSize,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>()
        );
    }



    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        TelemetrySupport.validate(query);
        long startNanos = System.nanoTime();

        List<Callable<SensorPing>> tasks = TelemetrySupport.REPLICAS.stream()
                .map(replica -> (Callable<SensorPing>) () -> TelemetrySupport.queryReplica(query, replica))
                .toList();

        try {
            SensorPing fastest = executor.invokeAny(tasks);
            long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            return new TelemetryReport(TelemetrySupport.newTraceId(), query, fastest, latencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Telemetry query interrupted", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("All replicas failed", e.getCause());
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}