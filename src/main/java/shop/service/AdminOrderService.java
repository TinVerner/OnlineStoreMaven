package shop.service;

import shop.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdminOrderService {

    private static final Logger logger =
            LoggerFactory.getLogger(AdminOrderService.class);

    private final String adminToken;

    public AdminOrderService(String adminToken) {

        if (adminToken == null || adminToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Administrative token is missing"
            );
        }

        this.adminToken = adminToken;
    }

    public void changeOrderStatus(
            Order order,
            Order.Status status,
            String providedToken
    ) {

        if (!adminToken.equals(providedToken)) {

            logger.warn("Administrative access denied");

            throw new SecurityException(
                    "Access denied"
            );
        }

        order.setStatus(status);

        logger.info(
                "Order status changed: orderId={}, status={}",
                order.getId(),
                status
        );
    }
}