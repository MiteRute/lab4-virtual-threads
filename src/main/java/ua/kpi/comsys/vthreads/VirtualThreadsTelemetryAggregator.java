package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class VirtualThreadsTelemetryAggregator implements NetworkTelemetryAggregator {

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        TelemetrySupport.validate(query);
        long startNanos = System.nanoTime();

        List<Callable<SensorPing>> tasks = TelemetrySupport.REPLICAS.stream()
                .map(replica -> (Callable<SensorPing>) () -> TelemetrySupport.queryReplica(query, replica))
                .toList();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            SensorPing fastest = executor.invokeAny(tasks);
            long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            return new TelemetryReport(TelemetrySupport.newTraceId(), query, fastest, latencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Virtual thread telemetry query interrupted", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("All replicas failed on virtual threads", e.getCause());
        }
    }
}