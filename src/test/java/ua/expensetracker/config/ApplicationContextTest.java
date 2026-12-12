package ua.expensetracker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/** Перевіряє складання графа залежностей застосунку в оперативній пам’яті. */
class ApplicationContextTest {
    /** Перевіряє кількість зареєстрованих маршрутів GET і POST. */
    @Test
    void constructsInMemoryObjectGraphAndExposesRoutes() {
        ApplicationContext context = ApplicationContext.inMemory();
        assertEquals(7, context.routes().size());
        assertEquals(4, context.postRoutes().size());
    }

}
