package ru.vsu.cs.repository.jdbc;

import ru.vsu.cs.config.ConnectionProvider;
import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.RepairOrder;
import ru.vsu.cs.domain.RepairStatus;
import ru.vsu.cs.repository.RepairOrderRepository;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class JdbcRepairOrderRepository implements RepairOrderRepository {
    private static final String CREATE_SQL = """
            INSERT INTO repair_orders
                (client_id, device, problem_description)
            VALUES (?, ?, ?)
            RETURNING id
            """;
    private static final String SELECT_SQL = """
            SELECT o.id, o.client_id, o.device,
                   o.problem_description, o.status,
                   c.name, c.phone
            FROM repair_orders o
            JOIN clients c ON o.client_id = c.id
            """;
    private static final String FIND_ALL_SQL = SELECT_SQL + "ORDER BY o.id";
    private static final String FIND_BY_ID_SQL = SELECT_SQL + "WHERE o.id = ?";
    private static final String UPDATE_STATUS_SQL =
            "UPDATE repair_orders SET status = ? WHERE id = ? AND status = ?";
    private static final String UPDATE_DETAILS_SQL = """
            UPDATE repair_orders
            SET device = ?, problem_description = ?
            WHERE id = ? AND status = 'NEW'
            """;
    private static final String DELETE_NEW_ORDER_SQL =
            "DELETE FROM repair_orders WHERE id = ? AND status = 'NEW'";

    private final ConnectionProvider connectionProvider;

    public JdbcRepairOrderRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public RepairOrder create(
            Client client, String device, String problemDescription) {

        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(CREATE_SQL)) {

            statement.setLong(1, client.getId());
            statement.setString(2, device);
            statement.setString(3, problemDescription);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new RepairOrder(
                            result.getLong("id"),
                            client,
                            device,
                            problemDescription
                    );
                }

                throw new IllegalStateException(
                        "База данных не вернула ID заявки");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось создать заявку в базе данных", e);
        }
    }

    @Override
    public List<RepairOrder> findAll() {
        List<RepairOrder> orders = new ArrayList<>();

        try (Connection connection = connectionProvider.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(FIND_ALL_SQL)) {

            while (result.next()) {
                orders.add(readOrder(result));
            }

            return orders;
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить заявки из базы данных", e);
        }
    }

    @Override
    public Optional<RepairOrder> findById(long id) {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_SQL)) {

            statement.setLong(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(readOrder(result));
                }

                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось найти заявку в базе данных", e);
        }
    }

    private RepairOrder readOrder(ResultSet result) throws SQLException {
        Client client = new Client(
                result.getLong("client_id"),
                result.getString("name"),
                result.getString("phone")
        );
        RepairOrder order = new RepairOrder(
                result.getLong("id"),
                client,
                result.getString("device"),
                result.getString("problem_description")
        );
        order.setStatus(RepairStatus.valueOf(result.getString("status")));
        return order;
    }

    @Override
    public boolean updateStatus(long id, RepairStatus expectedStatus, RepairStatus newStatus) {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_STATUS_SQL)) {

            statement.setString(1, newStatus.name());
            statement.setLong(2, id);
            statement.setString(3, expectedStatus.name());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось изменить статус заявки в базе данных", e);
        }
    }

    @Override
    public boolean updateNewOrderDetails(long id, String device, String problemDescription) {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_DETAILS_SQL)) {

            statement.setString(1, device);
            statement.setString(2, problemDescription);
            statement.setLong(3, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось обновить описание заявки в базе данных", e);
        }
    }

    @Override
    public boolean deleteNewOrder(long id) {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_NEW_ORDER_SQL)) {

            statement.setLong(1, id);

            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось удалить заявку из базы данных", e);
        }
    }
}
