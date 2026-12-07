package shop.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    private String validConfig() {
        return """
                app.environment=dev
                app.name=OnlineStore
                order.min.amount=1000
                order.max.quantity=5
                """;
    }

    private Path createConfig(String content)
            throws IOException {

        Path path = tempDir.resolve("app.properties");

        Files.writeString(path, content);

        return path;
    }

    @Test
    void loadValidConfiguration() throws IOException {

        Path path = createConfig(validConfig());

        ApplicationConfig config =
                ApplicationConfig.load(path);

        assertEquals("dev", config.getEnvironment());
        assertEquals("OnlineStore", config.getAppName());
        assertEquals(1000.0, config.getMinOrderAmount());
        assertEquals(5, config.getMaxOrderQuantity());
    }

    @Test
    void rejectInvalidNumber() throws IOException {

        Path path = createConfig(
                validConfig().replace(
                        "order.max.quantity=5",
                        "order.max.quantity=abc"
                )
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(path)
        );

        assertTrue(
                exception.getMessage()
                        .contains("order.max.quantity")
        );
    }

    @Test
    void rejectMissingParameter() throws IOException {

        Path path = createConfig(
                validConfig().replace(
                        "order.max.quantity=5",
                        ""
                )
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(path)
        );

        assertTrue(
                exception.getMessage()
                        .contains("Отсутствует обязательный параметр")
        );
    }

    @Test
    void rejectNegativeQuantity() throws IOException {

        Path path = createConfig(
                validConfig().replace(
                        "order.max.quantity=5",
                        "order.max.quantity=-5"
                )
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(path)
        );

        assertEquals(
                "Максимальное количество должно быть больше нуля",
                exception.getMessage()
        );
    }

    @Test
    void rejectInvalidMinimumAmount() throws IOException {

        Path path = createConfig(
                validConfig().replace(
                        "order.min.amount=1000",
                        "order.min.amount=-1000"
                )
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(path)
        );

        assertEquals(
                "Минимальная сумма должна быть больше нуля",
                exception.getMessage()
        );
    }

    @Test
    void rejectUnknownEnvironment() throws IOException {

        Path path = createConfig(
                validConfig().replace(
                        "app.environment=dev",
                        "app.environment=production"
                )
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(path)
        );

        assertEquals(
                "Неизвестное окружение: production",
                exception.getMessage()
        );
    }

    @Test
    void rejectMissingFile() {

        Path path = tempDir.resolve("missing.properties");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(path)
        );

        assertTrue(
                exception.getMessage()
                        .contains("Не удалось загрузить конфигурацию")
        );
    }
}