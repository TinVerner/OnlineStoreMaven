package shop.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import shop.config.ApplicationConfig;
import shop.model.Customer;
import shop.model.Order;
import shop.model.Product;
import shop.repository.InMemoryProductRepository;
import shop.repository.ProductRepository;

import static org.junit.jupiter.api.Assertions.*;

class OrderReliabilityTest {

    private final ProductRepository repository =
            new InMemoryProductRepository();

    private final Customer customer =
            new Customer(1, "Анна");

    private final Product product =
            new Product(1, "Ноутбук", 2500.0, 10);

    private final OrderService service = new OrderService(
            repository,
            new ApplicationConfig("dev", "OnlineStore", 1000, 5)
    );

    @BeforeEach
    void prepareStock() {
        repository.save(product);
    }

    private void assertRejected(
            Product item,
            int quantity,
            String reason
    ) {
        int before = item.getStockQuantity();

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> service.createOrder(
                        1, customer, item.getId(), quantity
                )
        );

        assertEquals(reason, error.getMessage());

        assertEquals(
                before,
                repository.findById(item.getId()).getStockQuantity()
        );
    }

    @Test
    void emptyOrderIsRejected() {
        assertRejected(
                product,
                0,
                "Кол-во запрашиваемого товара должно быть больше нуля."
        );
    }

    @Test
    void negativeQuantityIsRejected() {
        assertRejected(
                product,
                -1,
                "Кол-во запрашиваемого товара должно быть больше нуля."
        );
    }

    @Test
    void sixItemsExceedLimitEvenWithEnoughStock() {
        assertRejected(
                product,
                6,
                "Максимальное количество товаров: 5"
        );
    }

    @Test
    void orderBelowMinimumIsRejected() {
        Product cheap =
                new Product(2, "Кабель", 999.0, 10);

        repository.save(cheap);

        assertRejected(
                cheap,
                1,
                "Минимальная сумма заказа: 1000.0"
        );
    }

    @Test
    void orderIsRejectedWhenOnlyOneItemRemains() {
        Product last =
                new Product(3, "Монитор", 2500.0, 1);

        repository.save(last);

        assertRejected(
                last,
                2,
                "Недостаточное кол-во товара на складе."
        );
    }

    @Test
    void unknownProductDoesNotChangeOtherStock() {
        int before = product.getStockQuantity();

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> service.createOrder(1, customer, 999, 1)
        );

        assertEquals("Товар не найден", error.getMessage());

        assertNull(repository.findById(999));

        assertEquals(
                before,
                repository.findById(1).getStockQuantity()
        );
    }

    @Test
    void oneItemAtMinimumAmountIsAccepted() {
        Product exact =
                new Product(4, "Мышь", 1000.0, 10);

        repository.save(exact);

        Order order = service.createOrder(
                1, customer, 4, 1
        );

        assertEquals(1000.0, order.getTotalPrice());
        assertEquals(9, exact.getStockQuantity());
    }

    @Test
    void exactlyFiveItemsAreAccepted() {
        Order order = service.createOrder(
                1, customer, 1, 5
        );

        assertEquals(5, order.getQuantity());
        assertEquals(12500.0, order.getTotalPrice());
        assertEquals(5, product.getStockQuantity());
    }

    @Test
    void validOrderStillWorksAfterRejection() {
        assertRejected(
                product,
                6,
                "Максимальное количество товаров: 5"
        );

        Order order = service.createOrder(
                2, customer, 1, 2
        );

        assertEquals(5000.0, order.getTotalPrice());
        assertEquals(8, product.getStockQuantity());
    }
}