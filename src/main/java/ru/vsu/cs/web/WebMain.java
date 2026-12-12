package ru.vsu.cs.web;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import ru.vsu.cs.factory.ServiceFactory;

public class WebMain {
    public static void main(String[] args) throws Exception {
        Tomcat tomcat = createServer(ServiceFactory.create());
        tomcat.start();
        System.out.println("Сервисный центр: http://localhost:8080");
        tomcat.getServer().await();
    }

    static Tomcat createServer(ServiceFactory.Services services) {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(8080);
        tomcat.getConnector();

        Context context = tomcat.addContext("", null);
        Tomcat.addServlet(context, "clients", new ClientServlet(services.clientService()));
        Tomcat.addServlet(context, "orders", new OrderServlet(
                services.clientService(), services.repairOrderService()));
        context.addServletMapping("/clients", "clients");
        context.addServletMapping("/orders", "orders");
        context.addServletMapping("/orders/update", "orders");
        context.addServletMapping("/orders/status", "orders");
        context.addServletMapping("/orders/delete", "orders");
        context.addServletMapping("", "orders");
        return tomcat;
    }
}
