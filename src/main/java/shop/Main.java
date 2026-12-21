package shop;

import shop.metrics.MetricsServer;
import shop.model.Customer;
import shop.model.Product;
import shop.repository.InMemoryProductRepository;
import shop.repository.ProductRepository;
import shop.service.OrderService;
import shop.service.FailingNotificationService;

import java.util.Scanner;

import shop.config.ApplicationConfig;
import shop.model.Order;
import shop.service.AdminOrderService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import shop.metrics.AppMetrics;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        
        ApplicationConfig config = ApplicationConfig.load();

        System.out.println("Окружение: " + config.getEnvironment());
        System.out.println("Минимальная сумма: " + config.getMinOrderAmount());
        System.out.println("Максимальное количество: " + config.getMaxOrderQuantity());

        if (args.length > 0 && "--check-config".equals(args[0])) {
            System.out.println("Configuration check passed.");
            return;
        }

        if (args.length > 0 && "--check-admin".equals(args[0])) {
            runAdminCheck(config);
            return;
        }

        if (args.length > 0 && "--smoke-test".equals(args[0])) {
            DeploymentDemo.run(config);
            return;
        }

        MetricsServer.start();

        ProductRepository productRepository =
                new InMemoryProductRepository();

        Product laptop = new Product(
                1,
                "Ноутбук",
                2500.0,
                100
        );

        productRepository.save(laptop);

        Customer customer = new Customer(
                1,
                "Анна"
        );

        OrderService orderService =
                new OrderService(productRepository, config);

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println();
            System.out.println("1 - успешный заказ");
            System.out.println("2 - ошибка: товар не найден");
            System.out.println("3 - ошибка: недостаточно товара");
            System.out.println("4 - оформить заказ с выбором количества");
            System.out.println("5 - заказ со сбоем уведомления");
            System.out.println("0 - выход");

            System.out.println("Остаток ноутбуков: " + laptop.getStockQuantity());
            String command = scanner.nextLine();

            if ("0".equals(command)) {
                break;
            }

            try {
                if ("1".equals(command)) {
                    orderService.createOrder(
                            100,
                            customer,
                            1,
                            1
                    );

                    System.out.println("Заказ успешно оформлен.");
                }

                if ("2".equals(command)) {
                    orderService.createOrder(
                            101,
                            customer,
                            999,
                            1
                    );
                }

                if ("3".equals(command)) {
                    orderService.createOrder(
                            102,
                            customer,
                            1,
                            1000
                    );
                }
                if ("4".equals(command)) {
                    System.out.println("Введите количество товаров:");

                    int quantity = Integer.parseInt(scanner.nextLine().trim());

                    orderService.createOrder(
                            103,
                            customer,
                            1,
                            quantity
                    );

                    System.out.println(
                            "Заказ оформлен. Сумма: " + laptop.getPrice() * quantity
                    );
                }

                if ("5".equals(command)) {
                    OrderService demo = new OrderService(
                            productRepository, config, new FailingNotificationService()
                    );
                    Order order = demo.createOrder(104, customer, 1, 2);
                    System.out.println("Заказ оформлен. Статус: " + order.getStatus()
                            + ", сумма: " + order.getTotalPrice());
                }
            } catch (NumberFormatException e) {
                AppMetrics.ERRORS.increment();

                logger.warn("Invalid quantity input: expected an integer");
                System.out.println(
                         "Введите количество целым числом, например 2."
                );

            } catch (IllegalArgumentException e) {
                System.out.println(
                        "Ошибка оформления заказа: " + e.getMessage()
                );
            }
        }
    }

    private static void runAdminCheck(ApplicationConfig config) {

        String adminToken = System.getenv("SHOP_ADMIN_TOKEN");

        AdminOrderService adminService =
                new AdminOrderService(adminToken);

        ProductRepository repository =
                new InMemoryProductRepository();

        Product product =
                new Product(1, "Ноутбук", 2500.0, 100);

        repository.save(product);

        Customer customer = new Customer(1, "Анна");

        OrderService orderService =
                new OrderService(repository, config);

        Order order = orderService.createOrder(
                1, customer, 1, 2
        );

        System.out.println(
                "Initial order status: " + order.getStatus()
        );

        try {
            adminService.changeOrderStatus(
                    order,
                    Order.Status.CONFIRMED,
                    ""
            );

            throw new IllegalStateException(
                    "Invalid token was accepted"
            );

        } catch (SecurityException e) {
            System.out.println("Invalid token correctly rejected.");
        }

        if (order.getStatus() != Order.Status.CREATED) {
            throw new IllegalStateException(
                    "Order status was unexpectedly changed"
            );
        }

        adminService.changeOrderStatus(
                order,
                Order.Status.CONFIRMED,
                adminToken
        );

        if (order.getStatus() != Order.Status.CONFIRMED) {
            throw new IllegalStateException(
                    "Order status was not changed"
            );
        }

        System.out.println(
                "Final order status: " + order.getStatus()
        );

        System.out.println("Administrative operation passed.");
    }
}