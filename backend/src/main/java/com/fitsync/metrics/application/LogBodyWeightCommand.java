package com.fitsync.metrics.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Use case FR-14: a client logs their weight for one of their days. {@code clientId} comes from the access token
 * (NFR-02); {@code date} is the client's local day.
 */
public record LogBodyWeightCommand(UUID clientId, LocalDate date, BigDecimal kg)
        implements Command<Result<BodyWeightView>> {
}
