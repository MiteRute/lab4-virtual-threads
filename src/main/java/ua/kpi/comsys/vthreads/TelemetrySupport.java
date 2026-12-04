package ua.kpi.comsys.vthreads;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

public final class TelemetrySupport {

    public static final List<String> REPLICAS = List.of("Replica-A", "Replica-B", "Replica-C");

    private static final Pattern DEVICE_ID_PATTERN = Pattern.compile("^DEV-[A-Z0-9]{4,8}$");
    private static final Set<String> ALLOWED_METRICS = Set.of(
            "TEMPERATURE", "HUMIDITY", "PRESSURE", "VOLTAGE"
    );

    private TelemetrySupport() {}

    public static void validate(SensorQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("SensorQuery must not be null");
        }
        if (query.deviceId() == null || !DEVICE_ID_PATTERN.matcher(query.deviceId()).matches()) {
            throw new IllegalArgumentException(
                    "Invalid deviceId: " + query.deviceId() + ". Expected pattern: DEV-[A-Z0-9]{4,8}"
            );
        }
        if (query.metricType() == null || !ALLOWED_METRICS.contains(query.metricType())) {
            throw new IllegalArgumentException(
                    "Invalid metricType: " + query.metricType() + ". Allowed: " + ALLOWED_METRICS
            );
        }
    }

    public static SensorPing queryReplica(SensorQuery query, String replicaNode) throws InterruptedException {
        long delayMs = ThreadLocalRandom.current().nextLong(100, 601);
        Thread.sleep(delayMs);

        double value = generateMetricValue(query.metricType());
        return new SensorPing(query.deviceId(), replicaNode, value, Instant.now());
    }

    public static double generateMetricValue(String metricType) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return switch (metricType) {
            case "TEMPERATURE" -> random.nextDouble(-40.0, 85.0);
            case "HUMIDITY" -> random.nextDouble(0.0, 100.0);
            case "PRESSURE" -> random.nextDouble(900.0, 1100.0);
            case "VOLTAGE" -> random.nextDouble(3.0, 24.0);
            default -> throw new IllegalArgumentException("Unsupported metricType: " + metricType);
        };
    }

    public static String newTraceId() {
        return "TRACE-IOT-" + UUID.randomUUID();
    }
}