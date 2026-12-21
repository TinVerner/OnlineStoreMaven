package shop.service;

import org.junit.jupiter.api.Test;
import shop.config.ApplicationConfig;
import shop.metrics.AppMetrics;
import shop.model.Customer;
import shop.model.Order;
import shop.model.Product;
import shop.repository.InMemoryProductRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NotificationReliabilityTest {
    @Test
    void notificationFailureKeepsOrderAndAllowsNextPurchase() {
        var repository = new InMemoryProductRepository();
        var product = new Product(1, "Laptop", 2500.0, 10);
        repository.save(product);
        var config = new ApplicationConfig("dev", "OnlineStore", 1000, 5);
        var customer = new Customer(1, "Anna");
        var demo = new OrderService(repository, config, new FailingNotificationService());
        double failed = AppMetrics.OPERATIONS_ERROR.count();
        double sentErrors = AppMetrics.NOTIFICATION_ERRORS.count();
        double errors = AppMetrics.ERRORS.count();
        double success = AppMetrics.OPERATIONS_SUCCESS.count();

        Order order = demo.createOrder(104, customer, 1, 2);

        assertEquals(Order.Status.CREATED, order.getStatus());
        assertEquals(5000.0, order.getTotalPrice());
        assertEquals(8, product.getStockQuantity());
        assertEquals(failed, AppMetrics.OPERATIONS_ERROR.count());
        assertEquals(sentErrors + 1, AppMetrics.NOTIFICATION_ERRORS.count());
        assertEquals(errors + 1, AppMetrics.ERRORS.count());
        assertEquals(success + 1, AppMetrics.OPERATIONS_SUCCESS.count());

        var normal = new OrderService(repository, config);
        Order next = normal.createOrder(105, customer, 1, 1);
        assertEquals(Order.Status.CREATED, next.getStatus());
        assertEquals(7, product.getStockQuantity());
        assertEquals(sentErrors + 1, AppMetrics.NOTIFICATION_ERRORS.count());
    }
}
