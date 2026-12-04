package com.fitsync.identity.application;

import com.fitsync.sharedkernel.PersonalData;
import java.time.Clock;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * GDPR right of access (FR-30, NFR-03): everything FitSync keeps about the user, gathered from every module through
 * the {@link PersonalData} port, as one JSON document.
 */
public final class ExportMyDataHandler {

    private final List<PersonalData> modules;
    private final Clock clock;

    public ExportMyDataHandler(List<PersonalData> modules, Clock clock) {
        this.modules = modules.stream().sorted(Comparator.comparing(PersonalData::module)).toList();
        this.clock = clock;
    }

    public Map<String, Object> handle(UUID userId) {
        var export = new LinkedHashMap<String, Object>();
        export.put("exportedAt", clock.instant().toString());
        export.put("userId", userId.toString());
        for (var module : modules) {
            export.put(module.module(), module.export(userId));
        }
        return export;
    }
}
