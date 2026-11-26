package ua.expensetracker.web;

import java.io.File;
import java.util.Map;
import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Category;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.service.UserService;
import ua.expensetracker.service.RegistrationService;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.util.PasswordHasher;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.config.ApplicationContext;

public final class WebServer {
    private WebServer() { }

    public static Tomcat start(int port) throws Exception {
        return start(port, ApplicationContext.inMemory());
    }

    public static Tomcat start(int port, ApplicationContext application) throws Exception {
        return start(port, application.routes(), application.publicRoutes());
    }

    public static Tomcat start(int port, Repository<User> users, Repository<Wallet> wallets,
                               Repository<Category> categories, Repository<Expense> expenses) throws Exception {
        UserService userService = new UserService(users, new PasswordHasher());
        ExpenseService expenseService = new ExpenseService(expenses, wallets, categories);
        LoginController loginController = new LoginController(userService);
        RegistrationController registrationController = new RegistrationController(
                new RegistrationService(userService, wallets, categories));
        ExpenseController expenseController = new ExpenseController(expenseService);
        ReportController reportController = new ReportController(expenseService, new ExpenseAnalytics());
        return start(port, Map.of("/login", loginController, "/register", registrationController,
                        "/dashboard", expenseController, "/reports", reportController, "/logout", new LogoutController()),
                Map.of("/login", loginController, "/register", registrationController, "/dashboard", expenseController));
    }

    private static Tomcat start(int port, Map<String, WebController> routes,
                                Map<String, WebController> publicRoutes) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        tomcat.getConnector();
        Context context = tomcat.addContext("", new File(".").getAbsolutePath());
        DispatcherServlet dispatcher = new DispatcherServlet(routes, publicRoutes);
        Wrapper servlet = Tomcat.addServlet(context, "dispatcher", dispatcher);
        servlet.setLoadOnStartup(1);
        context.addServletMapping("/*", "dispatcher");
        FilterDef filter = new FilterDef();
        filter.setFilterName("authFilter");
        filter.setFilter(new AuthFilter());
        context.addFilterDef(filter);
        FilterMap filterMap = new FilterMap();
        filterMap.setFilterName("authFilter");
        filterMap.addURLPattern("/dashboard");
        filterMap.addURLPattern("/reports");
        context.addFilterMap(filterMap);
        tomcat.start();
        return tomcat;
    }
}
