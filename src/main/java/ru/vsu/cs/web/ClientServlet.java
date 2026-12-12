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
        showPage(response, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        try {
            clientService.createClient(request.getParameter("name"), request.getParameter("phone"));
            response.sendRedirect("/clients");
        } catch (AppException e) {
            showPage(response, e.getMessage());
        }
    }

    private void showPage(HttpServletResponse response, String error) throws IOException {
        Pages.write(response, "Клиенты", Pages.clients(clientService.findAllClients(), error));
    }
}
