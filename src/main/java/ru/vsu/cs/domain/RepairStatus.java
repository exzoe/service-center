package ru.vsu.cs.domain;

import java.util.List;

public enum RepairStatus {
    NEW,
    DIAGNOSTICS,
    IN_REPAIR,
    READY,
    CLOSED,
    CANCELLED;

    public List<RepairStatus> nextStatuses() {
        return switch (this) {
            case NEW -> List.of(DIAGNOSTICS, CANCELLED);
            case DIAGNOSTICS -> List.of(IN_REPAIR, CANCELLED);
            case IN_REPAIR -> List.of(READY);
            case READY -> List.of(CLOSED);
            case CLOSED, CANCELLED -> List.of();
        };
    }
}
