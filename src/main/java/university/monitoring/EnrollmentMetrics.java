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

    private static final Counter OPERATIONS =
            Counter.builder("university_operations_total")
                    .description("Total university operations")
                    .register(REGISTRY);

    private static final Counter OPERATIONS_SUCCESS =
            Counter.builder("university_operations_success")
                    .description("Successful university operations")
                    .register(REGISTRY);

    private static final Counter OPERATIONS_FAILURE =
            Counter.builder("university_operations_failure")
                    .description("Unsuccessful university operations")
                    .register(REGISTRY);

    private static final Counter ERRORS =
            Counter.builder("university_errors_total")
                    .description("University operation errors")
                    .register(REGISTRY);

    private static final Counter GROUP_OVERFLOW =
            Counter.builder("university_group_overflow_total")
                    .description("Rejected operations because a group is full")
                    .register(REGISTRY);

    private static final Counter DISCIPLINE_LIMIT =
            Counter.builder("university_discipline_limit_total")
                    .description("Rejected enrollments because the discipline limit was exceeded")
                    .register(REGISTRY);

    private static final Counter CONFIG_ERRORS =
            Counter.builder("university_config_errors_total")
                    .description("Configuration loading errors")
                    .register(REGISTRY);

    private EnrollmentMetrics() {
    }

    public static void recordAttempt() {
        TOTAL.increment();
        OPERATIONS.increment();
    }

    public static void recordSuccess() {
        SUCCESS.increment();
        OPERATIONS_SUCCESS.increment();
    }

    public static void recordError() {
        ERROR.increment();
        OPERATIONS_FAILURE.increment();
        ERRORS.increment();
    }

    public static void recordFailure() {
        ERRORS.increment();
    }

    public static void recordDuplicate() {
        DUPLICATE.increment();
    }

    public static void recordOperation() {
        OPERATIONS.increment();
    }

    public static void recordOperationSuccess() {
        OPERATIONS_SUCCESS.increment();
    }

    public static void recordOperationFailure() {
        OPERATIONS_FAILURE.increment();
    }

    public static void recordGroupOverflow() {
        GROUP_OVERFLOW.increment();
    }

    public static void recordDisciplineLimit() {
        DISCIPLINE_LIMIT.increment();
    }

    public static void recordConfigError() {
        CONFIG_ERRORS.increment();
        ERRORS.increment();
    }

    public static PrometheusMeterRegistry registry() {
        return REGISTRY;
    }

    public static String scrape() {
        return REGISTRY.scrape();
    }
}
