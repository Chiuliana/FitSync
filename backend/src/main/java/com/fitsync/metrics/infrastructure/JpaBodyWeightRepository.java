package com.fitsync.metrics.infrastructure;

import com.fitsync.metrics.domain.BodyWeight;
import com.fitsync.metrics.domain.BodyWeightId;
import com.fitsync.metrics.domain.BodyWeightRepository;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.Kilograms;
import com.fitsync.metrics.domain.WeighInDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link BodyWeightRepository} port with JPA and PostgreSQL (FR-14). */
@Component
class JpaBodyWeightRepository implements BodyWeightRepository {

    private final BodyWeightJpaRepository jpa;

    JpaBodyWeightRepository(BodyWeightJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BodyWeight> findByOwnerAndDate(ClientId owner, WeighInDate date) {
        return jpa.findByOwnerIdAndWeighInDate(owner.value(), date.value()).map(JpaBodyWeightRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BodyWeight> findByOwnerBetween(ClientId owner, WeighInDate from, WeighInDate to) {
        return jpa.findByOwnerIdAndWeighInDateBetweenOrderByWeighInDateAsc(owner.value(), from.value(), to.value())
                .stream().map(JpaBodyWeightRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BodyWeight> findLatest(ClientId owner) {
        return jpa.findFirstByOwnerIdOrderByWeighInDateDesc(owner.value()).map(JpaBodyWeightRepository::toDomain);
    }

    /** Inserts or updates by id: a correction keeps the weigh-in's id. */
    @Override
    @Transactional
    public void save(BodyWeight weighIn) {
        jpa.save(new BodyWeightJpaEntity(weighIn.id().value(), weighIn.ownerId().value(), weighIn.date().value(),
                weighIn.weight().value(), weighIn.loggedAt()));
    }

    private static BodyWeight toDomain(BodyWeightJpaEntity row) {
        return BodyWeight.reconstitute(new BodyWeightId(row.getId()), new ClientId(row.getOwnerId()),
                new WeighInDate(row.getWeighInDate()), new Kilograms(row.getKg()), row.getLoggedAt());
    }
}
