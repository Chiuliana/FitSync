package com.fitsync.coaching.application;

import java.util.UUID;

public record GetPlanTemplateQuery(UUID coachId, UUID templateId) {
}
