package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements the framework-free {@link DomainEventDispatcher} port on top of Spring events.
 * <p>
 * Going through Spring's event bus (instead of calling handlers directly) lets us later deliver
 * cross-module events only after the database transaction commits, and use Spring Modulith's
 * event publication registry, without changing any module code. The events are delivered to
 * the observers by {@link DomainEventRouter}.
 */
@Component
class SpringDomainEventDispatcher implements DomainEventDispatcher {

    private final ApplicationEventPublisher publisher;

    SpringDomainEventDispatcher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void dispatch(DomainEvent event) {
        publisher.publishEvent(Objects.requireNonNull(event, "event must not be null"));
    }
}
