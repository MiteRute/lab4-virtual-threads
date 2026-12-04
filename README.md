# Лабораторна робота №4: Високопродуктивні сервіси на віртуальних потоках

## Варіант
Розрахунок: `22 mod 3 = 1` = **Симулятор телеметрії та опитувач IoT-пристроїв**.

## Опис проєкту
Реалізовано сервіс `NetworkTelemetryAggregator` у пакеті `ua.kpi.comsys.vthreads` для паралельного опитування 3 реплік (`Replica-A`, `Replica-B`, `Replica-C`) та отримання найшвидшого `SensorPing` зі скасуванням решти запитів:
- `ThreadPoolTelemetryAggregator` - класична модель на базі фіксованого пулу `ThreadPoolExecutor` (10 потоків).
- `CompletableFutureTelemetryAggregator` - асинхронна реалізація з використанням `CompletableFuture.anyOf()`.
- `VirtualThreadsTelemetryAggregator` - реалізація на віртуальних потоках (`Executors.newVirtualThreadPerTaskExecutor()`).
- `PerformanceBenchmarkMain` - бенчмарк на 10 000 запитів (1 000 warm-up) із заміром часу, throughput, p50/p95/p99 latency, пікової кількості потоків та heap.

## Результати бенчмарку (10 000 запитів)
- `ThreadPoolExecutor (10 threads)` - 676 591 ms | 14.78 ops/sec | p50=338840 ms, p95=643278 ms, p99=669872 ms | Peak threads: 38 | Heap: 32 MB
- `CompletableFuture (10 threads)` - 930 920 ms | 10.74 ops/sec | p50=447567 ms, p95=878705 ms, p99=919846 ms | Peak threads: 48 | Heap: 53 MB
- `Virtual Threads` - 722 ms | 13850.42 ops/sec | p50=210 ms, p95=425 ms, p99=503 ms | Peak threads: 49 | Heap: 68 MB

## Запуск тестів та бенчмарку
./gradlew test
./gradlew run
