package ru.vsu.cs.web;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.service.ClientService;

import java.io.IOException;

public class ClientServlet extends HttpServlet {
    private final ClientService clientService;

    public ClientServlet(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        showPage(request, response, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        if (!"create".equals(request.getParameter("action"))) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, "Проверьте действие.");
            return;
        }

        try {
            clientService.createClient(request.getParameter("name"), request.getParameter("phone"));
            response.sendRedirect("/clients");
        } catch (AppException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, e.getMessage());
        } catch (IllegalStateException e) {
            log("Не удалось изменить данные клиента", e);
            Pages.serviceUnavailable(response);
        }
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response, String error)
            throws IOException {
        try {
            Pages.write(response, "Клиенты", Pages.clients(clientService.findAllClients(), error,
                    request.getParameter("name"), request.getParameter("phone")));
        } catch (IllegalStateException e) {
            log("Не удалось получить клиентов", e);
            Pages.serviceUnavailable(response);
        }
    }
}
