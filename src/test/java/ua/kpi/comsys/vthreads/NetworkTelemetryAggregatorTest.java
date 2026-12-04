package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class NetworkTelemetryAggregatorTest {

    @Test
    void testValidQueriesAcrossAllImplementations() {
        SensorQuery query = new SensorQuery("DEV-SENSOR99", "HUMIDITY");

        try (ThreadPoolTelemetryAggregator tp = new ThreadPoolTelemetryAggregator(10);
             CompletableFutureTelemetryAggregator cf = new CompletableFutureTelemetryAggregator(10)) {

            VirtualThreadsTelemetryAggregator vt = new VirtualThreadsTelemetryAggregator();

            for (NetworkTelemetryAggregator aggregator : new NetworkTelemetryAggregator[]{tp, cf, vt}) {
                TelemetryReport report = aggregator.fetchFastestMetric(query);
                assertNotNull(report);
                assertTrue(report.traceId().startsWith("TRACE-IOT-"));
                assertEquals(query, report.query());
                assertNotNull(report.fastestPing());
                assertTrue(report.fastestPing().metricValue() >= 0.0 && report.fastestPing().metricValue() <= 100.0);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            "INVALID-01, TEMPERATURE",
            "DEV-12, TEMPERATURE",
            "DEV-123456789, TEMPERATURE",
            "DEV-iot01, TEMPERATURE",
            "DEV-IOT01, UNKNOWN_METRIC"
    })
    void testInvalidQueriesThrowIllegalArgumentException(String deviceId, String metricType) {
        VirtualThreadsTelemetryAggregator aggregator = new VirtualThreadsTelemetryAggregator();
        SensorQuery invalidQuery = new SensorQuery(deviceId, metricType);

        assertThrows(IllegalArgumentException.class, () -> aggregator.fetchFastestMetric(invalidQuery));
    }
}