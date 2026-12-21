package shop.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

public class AppMetrics {

    private static final PrometheusMeterRegistry REGISTRY =
            new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

    public static final Counter OPERATIONS_TOTAL =
            Counter.builder("application_operations")
                    .description("Total number of order operations")
                    .register(REGISTRY);

    public static final Counter OPERATIONS_SUCCESS =
            Counter.builder("application_operations_success")
                    .description("Number of successful order operations")
                    .register(REGISTRY);

    public static final Counter OPERATIONS_ERROR =
            Counter.builder("application_operations_error")
                    .description("Number of failed order operations")
                    .register(REGISTRY);

    public static final Counter ORDERS_CREATED =
            Counter.builder("shop_orders_created")
                    .description("Number of successfully created orders")
                    .register(REGISTRY);
                    
    public static final Counter ERRORS =
            Counter.builder("application_errors")
                    .description("Order rejections, invalid input and notification failures")
                    .register(REGISTRY);

    public static final Counter NOTIFICATION_ERRORS =
            Counter.builder("shop_notification_errors")
                    .description("Failed order notifications")
                    .register(REGISTRY);

    public static void recordRejectedOrder() {
        OPERATIONS_ERROR.increment();
        ERRORS.increment();
    }

    private AppMetrics() {
    }

    public static PrometheusMeterRegistry getRegistry() {
        return REGISTRY;
    }
}