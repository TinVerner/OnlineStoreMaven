package shop;

import shop.config.ApplicationConfig;
import shop.model.Customer;
import shop.model.Order;
import shop.model.Product;
import shop.repository.InMemoryProductRepository;
import shop.repository.ProductRepository;
import shop.service.OrderService;

public class DeploymentDemo {

    public static void run(ApplicationConfig config) {

        System.out.println("Deployment verification started");
        System.out.println("OnlineStore application version: 1.1");
        System.out.println("Environment: " + config.getEnvironment());

        if ("dev".equals(config.getEnvironment())) {
                throw new IllegalStateException(
                        "Final rollback experiment"
                );
        }

        boolean testEnvironment =
                "test".equals(config.getEnvironment());

        checkOrder(config, 2500.0, 2, null);

        checkOrder(
                config,
                2500.0,
                1,
                testEnvironment ? "Минимальная сумма заказа:" : null
        );

        checkOrder(
                config,
                2500.0,
                3,
                testEnvironment ? "Максимальное количество товаров:" : null
        );

        checkOrder(
                config,
                2500.0,
                6,
                "Максимальное количество товаров:"
        );

        checkOrder(
                config,
                100.0,
                1,
                "Минимальная сумма заказа:"
        );

        System.out.println("SMOKE TEST PASSED");
    }

    private static void checkOrder(
            ApplicationConfig config,
            double price,
            int quantity,
            String expectedError
    ) {

        ProductRepository repository =
                new InMemoryProductRepository();

        Product product = new Product(
                1,
                "Test product",
                price,
                100
        );

        repository.save(product);

        Customer customer = new Customer(1, "Test customer");

        OrderService orderService =
                new OrderService(repository, config);

        Order order;

        try {
            order = orderService.createOrder(
                    1,
                    customer,
                    1,
                    quantity
            );

        } catch (IllegalArgumentException e) {

            if (expectedError == null
                    || !e.getMessage().startsWith(expectedError)) {

                throw new IllegalStateException(
                        "Unexpected order rejection",
                        e
                );
            }

            if (product.getStockQuantity() != 100) {
                throw new IllegalStateException(
                        "Stock changed after rejected order"
                );
            }

            System.out.println(
                    "PASS: Order rejected. " + e.getMessage()
            );

            return;
        }

        if (expectedError != null) {
            throw new IllegalStateException(
                    "Order was accepted unexpectedly"
            );
        }

        double expectedTotal = price * quantity;

        if (Double.compare(order.getTotalPrice(), expectedTotal) != 0) {
            throw new IllegalStateException(
                    "Incorrect order total"
            );
        }

        if (product.getStockQuantity() != 100 - quantity) {
            throw new IllegalStateException(
                    "Incorrect stock quantity"
            );
        }

        System.out.println(
                "PASS: Order created. Quantity: "
                        + quantity
                        + ", total: "
                        + order.getTotalPrice()
        );
    }
}