
package university.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

public final class EnrollmentMetrics {

    private static final PrometheusMeterRegistry REGISTRY =
            new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

    private static final Counter TOTAL =
            Counter.builder("university_enrollments")
                    .description("Total enrollment attempts")
                    .register(REGISTRY);

    private static final Counter SUCCESS =
            Counter.builder("university_enrollments_success")
                    .description("Successful enrollments")
                    .register(REGISTRY);

    private static final Counter ERROR =
            Counter.builder("university_enrollments_error")
                    .description("Failed enrollments")
                    .register(REGISTRY);

    private static final Counter DUPLICATE =
            Counter.builder("university_enrollments_duplicate")
                    .description("Duplicate enrollment attempts")
                    .register(REGISTRY);

    private EnrollmentMetrics() {
    }

    public static void recordAttempt() {
        TOTAL.increment();
    }

    public static void recordSuccess() {
        SUCCESS.increment();
    }

    public static void recordError() {
        ERROR.increment();
    }

    public static void recordDuplicate() {
        DUPLICATE.increment();
    }

    public static PrometheusMeterRegistry registry() {
        return REGISTRY;
    }
}
