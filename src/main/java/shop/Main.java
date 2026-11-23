package shop;

import shop.metrics.MetricsServer;
import shop.model.Customer;
import shop.model.Product;
import shop.repository.InMemoryProductRepository;
import shop.repository.ProductRepository;
import shop.service.OrderService;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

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
                new OrderService(productRepository);

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println();
            System.out.println("1 - успешный заказ");
            System.out.println("2 - ошибка: товар не найден");
            System.out.println("3 - ошибка: недостаточно товара");
            System.out.println("0 - выход");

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

            } catch (IllegalArgumentException e) {
                System.out.println(
                        "Ошибка оформления заказа: " + e.getMessage()
                );
            }
        }
    }
}