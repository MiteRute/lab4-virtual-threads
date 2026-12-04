package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CompletableFutureTelemetryAggregator implements NetworkTelemetryAggregator, AutoCloseable {

    private final ExecutorService executor;

    public CompletableFutureTelemetryAggregator(int poolSize) {
        this.executor = Executors.newFixedThreadPool(poolSize);
    }

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        TelemetrySupport.validate(query);
        long startNanos = System.nanoTime();

        List<CompletableFuture<SensorPing>> futures = TelemetrySupport.REPLICAS.stream()
                .map(replica -> CompletableFuture.supplyAsync(() -> {
                    try {
                        return TelemetrySupport.queryReplica(query, replica);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new CompletionException(e);
                    }
                }, executor))
                .toList();

        try {
            CompletableFuture<Object> fastestFuture = CompletableFuture.anyOf(
                    futures.toArray(CompletableFuture[]::new)
            );
            SensorPing fastest = (SensorPing) fastestFuture.join();

            for (CompletableFuture<SensorPing> future : futures) {
                if (!future.isDone()) {
                    future.cancel(true);
                }
            }

            long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            return new TelemetryReport(TelemetrySupport.newTraceId(), query, fastest, latencyMs);
        } catch (CompletionException e) {
            throw new RuntimeException("Failed to fetch telemetry via CompletableFuture", e.getCause());
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}