package shop.service;

import shop.model.Customer;
import shop.model.Order;
import shop.model.Product;
import shop.repository.ProductRepository;
import shop.metrics.AppMetrics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import shop.config.ApplicationConfig;

public class OrderService {

    private final ProductRepository productRepository;
    private final ApplicationConfig config;

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    public OrderService(
            ProductRepository productRepository,
            ApplicationConfig config
    ) {
        this.productRepository = productRepository;
        this.config = config;
    }

    public Order createOrder(
            int orderId,
            Customer customer,
            int productId,
            int quantity
    ) {
        AppMetrics.OPERATIONS_TOTAL.increment();

        logger.info(
                "Order request received: orderId={}, productId={}, quantity={}",
                orderId,
                productId,
                quantity
        );

        Product product = productRepository.findById(productId);

        if (product == null) {
            AppMetrics.OPERATIONS_ERROR.increment();
            logger.error(
                    "Order processing failed: product with id={} was not found",
                    productId
            );

            throw new IllegalArgumentException("Товар не найден");
        }

        if (quantity <= 0) {
            AppMetrics.OPERATIONS_ERROR.increment();
            logger.warn(
                    "Invalid order quantity: productId={}, quantity={}",
                    productId,
                    quantity
            );
            
            throw new IllegalArgumentException("Кол-во запрашиваемого товара должно быть больше нуля.");
        }

        if (product.getStockQuantity() < quantity) {
            AppMetrics.OPERATIONS_ERROR.increment();
            logger.warn(
                    "Not enough stock: productId={}, requested={}, available={}",
                    productId,
                    quantity,
                    product.getStockQuantity()
            );

            throw new IllegalArgumentException("Недостаточное кол-во товара на складе.");
        }

        if (quantity > config.getMaxOrderQuantity()) {
            AppMetrics.OPERATIONS_ERROR.increment();

            logger.warn(
                    "Order quantity exceeds limit: requested={}, max={}",
                    quantity,
                    config.getMaxOrderQuantity()
            );

            throw new IllegalArgumentException(
                    "Максимальное количество товаров: " + config.getMaxOrderQuantity()
            );
        }

        double totalAmount = product.getPrice() * quantity;

        if (totalAmount < config.getMinOrderAmount()) {
            AppMetrics.OPERATIONS_ERROR.increment();

            logger.warn(
                    "Order amount is too low: amount={}, min={}",
                    totalAmount,
                    config.getMinOrderAmount()
            );

            throw new IllegalArgumentException(
                    "Минимальная сумма заказа: "
                            + config.getMinOrderAmount()
            );
        }
        
        product.setStockQuantity(product.getStockQuantity() - quantity);

        AppMetrics.OPERATIONS_SUCCESS.increment();
        AppMetrics.ORDERS_CREATED.increment();

        logger.info(
                "Order created successfully: orderId={}, productId={}, quantity={}",
                orderId,
                productId,
                quantity
        );

        return new Order(orderId, customer, product, quantity);
    }
}