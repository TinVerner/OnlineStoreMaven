package shop.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationConfig {
    private static final Logger logger =
        LoggerFactory.getLogger(ApplicationConfig.class);

    private final String environment;
    private final String appName;
    private final double minOrderAmount;
    private final int maxOrderQuantity;

    public ApplicationConfig(
            String environment,
            String appName,
            double minOrderAmount,
            int maxOrderQuantity
    ) {
        if (!"dev".equals(environment)
                && !"test".equals(environment)) {
            throw new IllegalArgumentException(
                    "Неизвестное окружение: " + environment
            );
        }

        if (appName == null || appName.isBlank()) {
            throw new IllegalArgumentException(
                    "Название приложения не задано"
            );
        }

        if (!Double.isFinite(minOrderAmount)
                || minOrderAmount <= 0) {
            throw new IllegalArgumentException(
                    "Минимальная сумма должна быть больше нуля"
            );
        }

        if (maxOrderQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Максимальное количество должно быть больше нуля"
            );
        }

        this.environment = environment;
        this.appName = appName;
        this.minOrderAmount = minOrderAmount;
        this.maxOrderQuantity = maxOrderQuantity;
    }

    public static ApplicationConfig load() {

        String configPath = System.getProperty("app.config");

        if (configPath == null || configPath.isBlank()) {
            configPath = System.getenv("APP_CONFIG");
        }

        if (configPath == null || configPath.isBlank()) {
            configPath = "config/dev.properties";
        }

        return load(Path.of(configPath));
    }

    public static ApplicationConfig load(Path path) {

        logger.info("Loading configuration from: {}", path);

        Properties properties = new Properties();

        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        } catch (IOException e) {
            logger.error("Cannot load configuration: {} ({})",
            path,
            e.getClass().getSimpleName());

            throw new IllegalArgumentException(
                    "Не удалось загрузить конфигурацию: " + path,
                    e
            );
        }

        try {
            ApplicationConfig config = new ApplicationConfig(
                    required(properties, "app.environment"),
                    required(properties, "app.name"),
                    readDouble(properties, "order.min.amount"),
                    readInt(properties, "order.max.quantity")
            );

            logger.info(
                    "Configuration loaded successfully. Environment: {}",
                    config.getEnvironment()
            );

            return config;

        } catch (IllegalArgumentException e) {
            logger.error("Configuration rejected: {}", e.getMessage());
            throw e;
        }
    }

    private static double readDouble(
        Properties properties,
        String key
    ) {
        String value = required(properties, key);

        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Параметр " + key + " должен быть числом",
                    e
            );
        }
    }

    private static int readInt(
            Properties properties,
            String key
    ) {
        String value = required(properties, key);

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Параметр " + key + " должен быть целым числом",
                    e
            );
        }
    }

    private static String required(
            Properties properties,
            String key
    ) {
        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательный параметр: " + key
            );
        }

        return value.trim();
    }

    public String getEnvironment() {
        return environment;
    }

    public String getAppName() {
        return appName;
    }

    public double getMinOrderAmount() {
        return minOrderAmount;
    }

    public int getMaxOrderQuantity() {
        return maxOrderQuantity;
    }
}