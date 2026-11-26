package ua.expensetracker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ApplicationContextTest {
    @Test
    void constructsInMemoryObjectGraphAndExposesRoutes() {
        ApplicationContext context = ApplicationContext.inMemory();
        assertEquals(5, context.routes().size());
        assertEquals(3, context.publicRoutes().size());
    }

    @Test
    void declaresDependenciesBeforeServicesAndControllers() {
        var order = ApplicationContext.initializationOrder();
        org.junit.jupiter.api.Assertions.assertTrue(order.indexOf("userRepository") < order.indexOf("userService"));
        org.junit.jupiter.api.Assertions.assertTrue(order.indexOf("expenseService") < order.indexOf("controllers"));
    }
}
