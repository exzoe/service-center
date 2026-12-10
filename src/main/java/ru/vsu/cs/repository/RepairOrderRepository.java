package ru.vsu.cs.repository;

import ru.vsu.cs.domain.RepairOrder;
import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.RepairStatus;

import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository {
    RepairOrder create(Client client, String device, String problemDescription);

    boolean updateStatus(long id, RepairStatus expectedStatus, RepairStatus newStatus);

    boolean updateNewOrderDetails(long id, String device, String problemDescription);

    Optional<RepairOrder> findById(long id);

    List<RepairOrder> findAll();

    boolean deleteNewOrder(long id);
}
