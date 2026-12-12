package ua.expensetracker.web;

import java.io.File;
import java.util.Map;
import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.apache.catalina.valves.ErrorReportValve;
import org.apache.tomcat.util.http.Rfc6265CookieProcessor;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Category;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.config.ApplicationContext;

/** Налаштовує та запускає вбудований сервер Tomcat для застосунку. */
public final class WebServer {
    /** Забороняє створювати екземпляри класу запуску сервера. */
    private WebServer() { }

    /** Запускає сервер із тимчасовим сховищем у пам’яті. */
    public static Tomcat start(int port) throws Exception {
        return start(port, ApplicationContext.inMemory());
    }

    /** Запускає сервер із маршрутами з контексту застосунку. */
    public static Tomcat start(int port, ApplicationContext application) throws Exception {
        return start(port, application.routes(), application.postRoutes());
    }

    /** Створює контекст зі сховищ і запускає сервер на заданому порту. */
    public static Tomcat start(int port, Repository<User> users, Repository<Wallet> wallets,
                               Repository<Category> categories, Repository<Expense> expenses) throws Exception {
        ApplicationContext application = ApplicationContext.withRepositories(users, wallets, categories, expenses);
        return start(port, application.routes(), application.postRoutes());
    }

    /** Налаштовує Tomcat, фільтр безпеки та диспетчер перед запуском. */
    private static Tomcat start(int port, Map<String, WebController> routes,
                                Map<String, WebController> postRoutes) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        var connector = tomcat.getConnector();
        if ("true".equalsIgnoreCase(System.getenv("EXPENSE_HTTPS"))) connector.setSecure(true);
        Context context = tomcat.addContext("", new File(".").getAbsolutePath());
        context.setSessionTimeout(30);
        context.setUseHttpOnly(true);
        Rfc6265CookieProcessor cookies = new Rfc6265CookieProcessor();
        cookies.setSameSiteCookies("Lax");
        context.setCookieProcessor(cookies);
        ErrorReportValve errorValve = new ErrorReportValve();
        errorValve.setShowReport(false);
        errorValve.setShowServerInfo(false);
        tomcat.getHost().getPipeline().addValve(errorValve);
        DispatcherServlet dispatcher = new DispatcherServlet(routes, postRoutes);
        Wrapper servlet = Tomcat.addServlet(context, "dispatcher", dispatcher);
        servlet.setLoadOnStartup(1);
        context.addServletMapping("/*", "dispatcher");
        FilterDef filter = new FilterDef();
        filter.setFilterName("authFilter");
        filter.setFilter(new AuthFilter());
        context.addFilterDef(filter);
        FilterMap filterMap = new FilterMap();
        filterMap.setFilterName("authFilter");
        filterMap.addURLPattern("/*");
        context.addFilterMap(filterMap);
        tomcat.start();
        return tomcat;
    }
}
