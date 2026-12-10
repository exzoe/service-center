package ru.vsu.cs.web;

import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.RepairOrder;
import ru.vsu.cs.domain.RepairStatus;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

final class Pages {
    private Pages() {
    }

    static void write(HttpServletResponse response, String title, String body) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        String css;
        try (InputStream input = Pages.class.getResourceAsStream("/web/style.css")) {
            if (input == null) {
                throw new IOException("Файл стилей не найден");
            }
            css = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        response.getWriter().print("""
                <!doctype html>
                <html lang="ru">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>%s | Сервисный центр</title>
                    <style>%s</style>
                </head>
                <body>
                    <header>
                        <p class="site-name">Сервисный центр</p>
                        <nav aria-label="Основное меню">
                            <a href="/orders">Заявки</a>
                            <a href="/clients">Клиенты</a>
                        </nav>
                    </header>
                    <main><h1>%s</h1>%s</main>
                    <footer>Учёт клиентов и заявок на ремонт</footer>
                </body>
                </html>
                """.formatted(escape(title), css, escape(title), body));
    }

    static void serviceUnavailable(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        write(response, "Данные временно недоступны", """
                <p role="alert">Не удалось обратиться к базе данных. Попробуйте открыть страницу позже.</p>
                <a href="/orders">Вернуться к заявкам</a>
                """);
    }

    static String clients(List<Client> clients, String error, String name, String phone) {
        StringBuilder html = new StringBuilder(message(error));
        html.append("""
                <section>
                    <h2>Добавить клиента</h2>
                    <form method="post" action="/clients" class="fields">
                        <input type="hidden" name="action" value="create">
                        <label for="name">Имя</label>
                        <input id="name" name="name" autocomplete="name" required value="%s">
                        <label for="phone">Телефон</label>
                        <input id="phone" name="phone" type="tel" autocomplete="tel" required value="%s">
                        <button>Добавить клиента</button>
                    </form>
                </section>
                <section><h2>Список клиентов</h2>
                """.formatted(escape(name), escape(phone)));
        if (clients.isEmpty()) {
            html.append("<p>Клиентов пока нет. Добавьте первого клиента, чтобы создать заявку.</p>");
        } else {
            html.append("""
                    <div class="table-wrap" tabindex="0" role="region" aria-label="Клиенты">
                    <table><thead><tr><th scope="col">ID</th><th scope="col">Имя</th>
                    <th scope="col">Телефон</th></tr></thead><tbody>
                    """);
            for (Client client : clients) {
                html.append("""
                        <tr><td>%d</td><td>%s</td><td>%s</td></tr>
                        """.formatted(client.getId(), escape(client.getName()), escape(client.getPhone())));
            }
            html.append("</tbody></table></div>");
        }
        return html.append("</section>").toString();
    }

    static String orders(List<Client> clients, List<RepairOrder> orders,
                         RepairStatus filter, String error) {
        StringBuilder html = new StringBuilder(message(error));
        html.append("<section><h2>Создать заявку</h2>");
        if (clients.isEmpty()) {
            html.append("<p>Сначала <a href=\"/clients\">добавьте клиента</a>.</p>");
        } else {
            html.append("""
                    <form method="post" action="/orders" class="fields">
                        <input type="hidden" name="action" value="create">
                        <label for="client">Клиент</label>
                        <select id="client" name="clientId" required>
                    """);
            for (Client client : clients) {
                html.append("<option value=\"%d\">%d: %s (%s)</option>".formatted(
                        client.getId(), client.getId(), escape(client.getName()), escape(client.getPhone())));
            }
            html.append("""
                        </select>
                        <label for="device">Устройство</label>
                        <input id="device" name="device" required>
                        <label for="problem">Неисправность</label>
                        <textarea id="problem" name="problem" rows="3" required></textarea>
                        <button>Создать заявку</button>
                    </form>
                    """);
        }
        html.append("""
                </section>
                <section><h2>Список заявок</h2>
                    <form method="get" action="/orders" class="filter">
                        <label for="filter">Статус</label>
                        <select id="filter" name="filter"><option value="">Все статусы</option>
                """);
        html.append(statusOptions(List.of(RepairStatus.values()), filter));
        html.append("</select><button>Показать</button></form>");
        html.append("<p>Редактировать и удалять можно только заявки со статусом «Принята».</p>");
        if (orders.isEmpty()) {
            html.append(filter == null ? "<p>Заявок пока нет.</p>" : "<p>Заявок с таким статусом нет.</p>");
        } else {
            html.append("""
                    <div class="table-wrap" tabindex="0" role="region" aria-label="Заявки">
                    <table class="orders-table"><thead><tr><th scope="col">№</th><th scope="col">Клиент</th>
                    <th scope="col">Устройство и неисправность</th><th scope="col">Статус</th>
                    <th scope="col">Действия</th></tr></thead><tbody>
                    """);
            for (RepairOrder order : orders) {
                html.append("""
                        <tr><td>%d</td><td>%s</td><td><strong>%s</strong><p class="problem">%s</p></td>
                        <td>%s</td><td>%s</td></tr>
                        """.formatted(order.getId(), escape(order.getClient().getName()),
                        escape(order.getDevice()), escape(order.getProblemDescription()),
                        statusLabel(order.getStatus()), orderActions(order)));
            }
            html.append("</tbody></table></div>");
        }
        return html.append("</section>").toString();
    }

    private static String orderActions(RepairOrder order) {
        RepairStatus currentStatus = order.getStatus();
        List<RepairStatus> nextStatuses = currentStatus.nextStatuses();
        if (nextStatuses.isEmpty()) {
            return "Завершена";
        }
        long id = order.getId();
        StringBuilder html = new StringBuilder();
        if (currentStatus == RepairStatus.NEW) {
            html.append("""
                    <form method="post" action="/orders">
                        <input type="hidden" name="action" value="delete">
                        <input type="hidden" name="id" value="%d">
                        <button class="delete">Удалить заявку №%d</button>
                    </form>
                    """.formatted(id, id));
        }
        html.append("<details><summary>Заявка №" + id + "</summary>");
        html.append("""
                <form method="post" action="/orders" class="fields">
                    <input type="hidden" name="action" value="status">
                    <input type="hidden" name="id" value="%d">
                    <label for="status-%d">Новый статус</label>
                    <select id="status-%d" name="status" required>
                        <option value="">Выберите статус</option>%s</select>
                    <button>Изменить статус</button>
                </form>
                """.formatted(id, id, id, statusOptions(nextStatuses, null)));
        if (currentStatus == RepairStatus.NEW) {
            html.append("""
                    <form method="post" action="/orders" class="fields">
                        <input type="hidden" name="action" value="update">
                        <input type="hidden" name="id" value="%d">
                        <label for="device-%d">Устройство</label>
                        <input id="device-%d" name="device" required value="%s">
                        <label for="problem-%d">Неисправность</label>
                        <textarea id="problem-%d" name="problem" rows="3" required>%s</textarea>
                        <button>Сохранить описание</button>
                    </form>
                    """.formatted(id, id, id, escape(order.getDevice()), id, id,
                    escape(order.getProblemDescription())));
        }
        return html.append("</details>").toString();
    }

    private static String statusOptions(List<RepairStatus> statuses, RepairStatus selected) {
        StringBuilder html = new StringBuilder();
        for (RepairStatus status : statuses) {
            html.append("<option value=\"%s\"%s>%s</option>".formatted(
                    status.name(), status == selected ? " selected" : "", statusLabel(status)));
        }
        return html.toString();
    }

    private static String statusLabel(RepairStatus status) {
        return switch (status) {
            case NEW -> "Принята";
            case DIAGNOSTICS -> "Диагностика";
            case IN_REPAIR -> "В ремонте";
            case READY -> "Готова к выдаче";
            case CLOSED -> "Выдана";
            case CANCELLED -> "Отменена";
        };
    }

    private static String message(String error) {
        return error == null ? "" : "<p class=\"error\" role=\"alert\">" + escape(error) + "</p>";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
