package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventHandler;
import java.util.ArrayList;
import java.util.List;

/** Test observer that remembers every event it receives. */
class RecordingHandler<E extends DomainEvent> implements DomainEventHandler<E> {

    private final Class<E> eventType;
    final List<E> received = new ArrayList<>();

    RecordingHandler(Class<E> eventType) {
        this.eventType = eventType;
    }

    @Override
    public Class<E> eventType() {
        return eventType;
    }

    @Override
    public void handle(E event) {
        received.add(event);
    }
}
