package ua.expensetracker.web;

import java.io.File;
import java.util.Map;
import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import ua.expensetracker.model.User;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.service.UserService;
import ua.expensetracker.util.PasswordHasher;

public final class WebServer {
    private WebServer() { }

    public static Tomcat start(int port) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        tomcat.getConnector();
        Context context = tomcat.addContext("", new File(".").getAbsolutePath());
        UserService users = new UserService(new InMemoryRepository<User>(), new PasswordHasher());
        DispatcherServlet dispatcher = new DispatcherServlet(
                Map.of("/login", new LoginController(users), "/register", new RegistrationController(users),
                        "/dashboard", new ExpenseController(),
                        "/reports", new ReportController(), "/logout", new LogoutController()),
                Map.of("/login", new LoginController(users), "/register", new RegistrationController(users)));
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
