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
            String action = request.getParameter("action");
            if (action == null) {
                throw new IllegalArgumentException();
            }
            switch (action) {
                case "create" -> orderService.createOrder(
                        Long.parseLong(request.getParameter("clientId")),
                        request.getParameter("device"), request.getParameter("problem"));
                case "update" -> orderService.updateOrder(
                        Long.parseLong(request.getParameter("id")),
                        request.getParameter("device"), request.getParameter("problem"));
                case "status" -> {
                    String status = request.getParameter("status");
                    if (status == null) {
                        throw new IllegalArgumentException();
                    }
                    orderService.changeOrderStatus(Long.parseLong(request.getParameter("id")),
                            RepairStatus.valueOf(status));
                }
                case "delete" -> orderService.deleteOrder(Long.parseLong(request.getParameter("id")));
                default -> throw new IllegalArgumentException();
            }
            response.sendRedirect("/orders");
        } catch (AppException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, e.getMessage());
        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, "Проверьте номер клиента, заявки и выбранный статус.");
        } catch (IllegalStateException e) {
            log("Не удалось изменить заявку", e);
            Pages.serviceUnavailable(response);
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
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                error = "Выберите статус из списка.";
            }
        }
        try {
            List<RepairOrder> orders = filter == null
                    ? orderService.findAllOrders() : orderService.findOrdersByStatus(filter);
            Pages.write(response, "Заявки", Pages.orders(
                    clientService.findAllClients(), orders, filter, error));
        } catch (IllegalStateException e) {
            log("Не удалось получить заявки", e);
            Pages.serviceUnavailable(response);
        }
    }
}
