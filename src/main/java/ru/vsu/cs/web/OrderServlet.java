package ru.vsu.cs.web;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.domain.RepairOrder;
import ru.vsu.cs.domain.RepairStatus;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.service.RepairOrderService;

import java.io.IOException;
import java.util.List;

public class OrderServlet extends HttpServlet {
    private final ClientService clientService;
    private final RepairOrderService orderService;

    public OrderServlet(ClientService clientService, RepairOrderService orderService) {
        this.clientService = clientService;
        this.orderService = orderService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        showPage(request, response, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        try {
            switch (request.getServletPath()) {
                case "/orders" -> orderService.createOrder(
                        Long.parseLong(request.getParameter("clientId")),
                        request.getParameter("device"), request.getParameter("problem"));
                case "/orders/update" -> orderService.updateOrder(
                        Long.parseLong(request.getParameter("id")),
                        request.getParameter("device"), request.getParameter("problem"));
                case "/orders/status" -> orderService.changeOrderStatus(
                        Long.parseLong(request.getParameter("id")),
                        RepairStatus.valueOf(request.getParameter("status")));
                case "/orders/delete" -> orderService.deleteOrder(Long.parseLong(request.getParameter("id")));
                default -> {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
            }
            response.sendRedirect("/orders");
        } catch (AppException e) {
            showPage(request, response, e.getMessage());
        } catch (IllegalArgumentException e) {
            showPage(request, response, "Проверьте номер клиента, заявки и выбранный статус.");
        }
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response, String error)
            throws IOException {
        RepairStatus filter = null;
        String value = request.getParameter("filter");
        if (value != null && !value.isBlank()) {
            try {
                filter = RepairStatus.valueOf(value);
            } catch (IllegalArgumentException e) {
                error = "Выберите статус из списка.";
            }
        }
        List<RepairOrder> orders;
        if (filter == null) {
            orders = orderService.findAllOrders();
        } else {
            orders = orderService.findOrdersByStatus(filter);
        }
        Pages.write(response, "Заявки", Pages.orders(clientService.findAllClients(), orders, filter, error));
    }
}
