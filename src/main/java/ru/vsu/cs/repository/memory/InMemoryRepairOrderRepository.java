package ru.vsu.cs.repository.memory;

import ru.vsu.cs.domain.RepairOrder;
import ru.vsu.cs.domain.RepairStatus;
import ru.vsu.cs.repository.RepairOrderRepository;
import ru.vsu.cs.domain.Client;
import ru.vsu.cs.id.IdProvider;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryRepairOrderRepository implements RepairOrderRepository {
    private final Map<Long, RepairOrder> orders = new HashMap<>();
    private final IdProvider idProvider = new IdProvider();

    @Override
    public synchronized RepairOrder create(
            Client client, String device, String problemDescription) {

        RepairOrder order = new RepairOrder(
                idProvider.nextId(), client, device, problemDescription);

        orders.put(order.getId(), order);
        return order;
    }

    @Override
    public synchronized boolean updateStatus(long id, RepairStatus expectedStatus, RepairStatus newStatus) {
        RepairOrder order = orders.get(id);
        if (order == null || order.getStatus() != expectedStatus) {
            return false;
        }
        order.setStatus(newStatus);
        return true;
    }

    @Override
    public synchronized boolean updateNewOrderDetails(long id, String device, String problemDescription) {
        RepairOrder order = orders.get(id);
        if (order == null || order.getStatus() != RepairStatus.NEW) {
            return false;
        }
        order.updateDetails(device, problemDescription);
        return true;
    }

    @Override
    public synchronized Optional<RepairOrder> findById(long id) {
        return Optional.ofNullable(orders.get(id));
    }

    @Override
    public synchronized List<RepairOrder> findAll() {
        return new ArrayList<>(orders.values());
    }

    @Override
    public synchronized boolean deleteNewOrder(long id) {
        RepairOrder order = orders.get(id);
        if (order == null || order.getStatus() != RepairStatus.NEW) {
            return false;
        }
        orders.remove(id);
        return true;
    }
}
